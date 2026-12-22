package com.dailybriefing.ui;

import com.dailybriefing.core.config.AppConfig;
import com.dailybriefing.core.fetch.FetchException;
import com.dailybriefing.core.fetch.Fetcher;
import com.dailybriefing.core.google.GmailFetcher;
import com.dailybriefing.core.google.GoogleAuth;
import com.dailybriefing.core.google.GoogleCalendarFetcher;
import com.dailybriefing.core.microsoft.MicrosoftAuth;
import com.dailybriefing.core.microsoft.MicrosoftCalendarFetcher;
import com.dailybriefing.core.model.Item;
import com.dailybriefing.core.model.Kind;
import com.dailybriefing.core.model.TagColor;
import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.gmail.Gmail;

import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Command line entry point. Shows today's Google and Outlook calendar events, plus Gmail
 * arrivals, in one timeline, earliest first, each with a colored tag. The ui package only
 * calls into core, never the other way around, so a voice interface can be added later
 * without touching the logic.
 */
public class Main {

    private static final String RESET = "\u001B[0m";
    private static final String ORANGE = "\u001B[38;5;208m";
    private static final String BLUE = "\u001B[34m";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a");

    public static void main(String[] args) throws Exception {
        AppConfig config = AppConfig.load(Path.of("config.properties"));
        ZoneId zone = ZoneId.of(config.get("timezone", "America/New_York"));

        // Name -> fetcher. A source that is not set up yet is skipped.
        Map<String, Fetcher> fetchers = new LinkedHashMap<>();

        NetHttpTransport transport = GoogleNetHttpTransport.newTrustedTransport();
        Credential credential = GoogleAuth.authorize(
                transport,
                Path.of(config.require("google.client.secret.path")),
                Path.of(config.get("google.token.dir", "tokens/google")));
        Calendar calendar = new Calendar.Builder(transport, GsonFactory.getDefaultInstance(), credential)
                .setApplicationName("Daily briefing")
                .build();
        fetchers.put("Google Calendar", new GoogleCalendarFetcher(calendar, zone));

        Gmail gmail = new Gmail.Builder(transport, GsonFactory.getDefaultInstance(), credential)
                .setApplicationName("Daily briefing")
                .build();
        fetchers.put("Gmail", new GmailFetcher(gmail));

        String microsoftClientId = config.get("microsoft.client.id", "");
        if (microsoftClientId.isEmpty()) {
            System.out.println("(Outlook skipped: microsoft.client.id is empty in config.properties)");
        } else {
            MicrosoftAuth microsoftAuth = new MicrosoftAuth(
                    microsoftClientId,
                    config.require("microsoft.tenant.id"),
                    Path.of(config.get("microsoft.token.dir", "tokens/microsoft")));
            fetchers.put("Outlook Calendar", new MicrosoftCalendarFetcher(microsoftAuth, zone));
        }

        // "Today" is midnight to midnight in your own time zone.
        ZonedDateTime startOfDay = ZonedDateTime.now(zone).toLocalDate().atStartOfDay(zone);
        Instant from = startOfDay.toInstant();
        Instant to = startOfDay.plusDays(1).toInstant();

        List<Item> items = new ArrayList<>();
        for (Map.Entry<String, Fetcher> entry : fetchers.entrySet()) {
            try {
                items.addAll(entry.getValue().fetch(from, to));
            } catch (FetchException e) {
                // One broken source should not hide the others.
                System.err.println("Could not load " + entry.getKey() + ": " + e.getMessage());
            }
        }

        items.sort(Comparator.comparing(Item::start));
        if (items.isEmpty()) {
            System.out.println("Nothing on your calendars or in your inbox today.");
        }
        for (Item item : items) {
            System.out.println(format(item, zone));
        }
    }

    private static String format(Item item, ZoneId zone) {
        String color = item.tagColor() == TagColor.BLUE ? BLUE : ORANGE;
        String tag = color + "[" + item.source() + "]" + RESET;
        String start = TIME.format(item.start().atZone(zone));
        if (item.kind() == Kind.EMAIL) {
            // An email has one moment, when it arrived, so show a single time.
            return tag + " " + start + "  " + item.title();
        }
        String end = TIME.format(item.end().atZone(zone));
        return tag + " " + start + " - " + end + "  " + item.title();
    }
}