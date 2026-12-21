package com.dailybriefing.core.microsoft;

import com.dailybriefing.core.fetch.FetchException;
import com.dailybriefing.core.fetch.Fetcher;
import com.dailybriefing.core.model.Item;
import com.dailybriefing.core.model.Kind;
import com.dailybriefing.core.model.Label;
import com.dailybriefing.core.model.Source;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/**
 * Fetches events from your school Outlook calendar through Microsoft Graph.
 * Everything here is tagged SCHOOL and MICROSOFT.
 */
public final class MicrosoftCalendarFetcher implements Fetcher {

    private static final String START = "https://graph.microsoft.com/v1.0/me/calendarView";

    private final MicrosoftAuth auth;
    private final ZoneId zone;
    private final HttpClient http = HttpClient.newHttpClient();

    public MicrosoftCalendarFetcher(MicrosoftAuth auth, ZoneId zone) {
        this.auth = auth;
        this.zone = zone;
    }

    @Override
    public List<Item> fetch(Instant from, Instant to) throws FetchException {
        try {
            String token = auth.accessToken();
            List<Item> items = new ArrayList<>();
            String url = START
                    + "?startDateTime=" + URLEncoder.encode(from.toString(), StandardCharsets.UTF_8)
                    + "&endDateTime=" + URLEncoder.encode(to.toString(), StandardCharsets.UTF_8)
                    + "&$top=100";

            while (url != null) {
                HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                        .header("Authorization", "Bearer " + token)
                        .header("Prefer", "outlook.timezone=\"UTC\"")   // ask for times in UTC
                        .GET()
                        .build();
                HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) {
                    String body = response.body();
                    String shortBody = body.length() > 300 ? body.substring(0, 300) : body;
                    throw new FetchException("Microsoft Graph returned " + response.statusCode() + ": " + shortBody);
                }

                JsonObject page = JsonParser.parseString(response.body()).getAsJsonObject();
                for (JsonElement element : page.getAsJsonArray("value")) {
                    JsonObject event = element.getAsJsonObject();
                    if (event.has("isCancelled") && event.get("isCancelled").getAsBoolean()) {
                        continue;
                    }
                    items.add(toItem(event));
                }
                url = page.has("@odata.nextLink") ? page.get("@odata.nextLink").getAsString() : null;
            }
            return items;
        } catch (IOException e) {
            throw new FetchException("Could not read Outlook calendar: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FetchException("Interrupted while reading Outlook calendar", e);
        }
    }

    private Item toItem(JsonObject event) {
        boolean allDay = event.has("isAllDay") && event.get("isAllDay").getAsBoolean();
        String title = event.has("subject") && !event.get("subject").isJsonNull()
                && !event.get("subject").getAsString().isBlank()
                ? event.get("subject").getAsString() : "(no title)";
        return new Item(
                event.get("id").getAsString(),
                title,
                toInstant(event.getAsJsonObject("start"), allDay),
                toInstant(event.getAsJsonObject("end"), allDay),
                Source.MICROSOFT,
                Label.SCHOOL,
                Kind.EVENT);
    }

    /**
     * Graph gives times like 2026-12-21T14:00:00.0000000 in UTC (we asked for UTC).
     * All-day events are just dates, so we place them at midnight in your own time zone.
     */
    private Instant toInstant(JsonObject when, boolean allDay) {
        LocalDateTime local = LocalDateTime.parse(when.get("dateTime").getAsString());
        if (allDay) {
            return local.toLocalDate().atStartOfDay(zone).toInstant();
        }
        return local.toInstant(ZoneOffset.UTC);
    }
}