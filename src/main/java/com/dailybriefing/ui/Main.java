package com.dailybriefing.ui;

import com.dailybriefing.core.config.AppConfig;
import com.dailybriefing.core.fetch.FetchException;
import com.dailybriefing.core.fetch.Fetcher;
import com.dailybriefing.core.google.GoogleAuth;
import com.dailybriefing.core.google.GoogleCalendarFetcher;
import com.dailybriefing.core.model.Item;
import com.dailybriefing.core.model.TagColor;
import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.calendar.Calendar;

import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

/**
 * Command line entry point. For now it only shows today's Google Calendar events,
 * oldest first, each with a colored tag. The ui package only calls into core, never
 * the other way around, so a voice interface can be added later without touching the logic.
 */
public class Main {

    private static final String RESET = "\u001B[0m";
    private static final String ORANGE = "\u001B[38;5;208m";
    private static final String BLUE = "\u001B[34m";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a");

    public static void main(String[] args) throws Exception {
        AppConfig config = AppConfig.load(Path.of("config.properties"));
        ZoneId zone = ZoneId.of(config.get("timezone", "America/New_York"));

        NetHttpTransport transport = GoogleNetHttpTransport.newTrustedTransport();
        Credential credential = GoogleAuth.authorize(
                transport,
                Path.of(config.require("google.client.secret.path")),
                Path.of(config.get("google.token.dir", "tokens/google")));

        Calendar calendar = new Calendar.Builder(transport, GsonFactory.getDefaultInstance(), credential)
                .setApplicationName("Daily briefing")
                .build();

        Fetcher google = new GoogleCalendarFetcher(calendar, zone);

        // "Today" is midnight to midnight in your own time zone.
        ZonedDateTime startOfDay = ZonedDateTime.now(zone).toLocalDate().atStartOfDay(zone);
        Instant from = startOfDay.toInstant();
        Instant to = startOfDay.plusDays(1).toInstant();

        try {
            List<Item> items = google.fetch(from, to);
            items.sort(Comparator.comparing(Item::start));
            if (items.isEmpty()) {
                System.out.println("Nothing on your Google calendar today.");
            }
            for (Item item : items) {
                System.out.println(format(item, zone));
            }
        } catch (FetchException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }

    private static String format(Item item, ZoneId zone) {
        String color = item.tagColor() == TagColor.BLUE ? BLUE : ORANGE;
        String tag = color + "[" + item.source() + "]" + RESET;
        String start = TIME.format(item.start().atZone(zone));
        String end = TIME.format(item.end().atZone(zone));
        return tag + " " + start + " - " + end + "  " + item.title();
    }
}