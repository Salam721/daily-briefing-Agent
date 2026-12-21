package com.dailybriefing.core.google;

import com.dailybriefing.core.fetch.FetchException;
import com.dailybriefing.core.fetch.Fetcher;
import com.dailybriefing.core.model.Item;
import com.dailybriefing.core.model.Kind;
import com.dailybriefing.core.model.Label;
import com.dailybriefing.core.model.Source;
import com.google.api.client.util.DateTime;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;
import com.google.api.services.calendar.model.Events;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** Fetches events from your primary Google calendar. Everything here is tagged WORK and GOOGLE. */
public final class GoogleCalendarFetcher implements Fetcher {

    private final Calendar service;
    private final ZoneId zone;

    public GoogleCalendarFetcher(Calendar service, ZoneId zone) {
        this.service = service;
        this.zone = zone;
    }

    @Override
    public List<Item> fetch(Instant from, Instant to) throws FetchException {
        try {
            List<Item> items = new ArrayList<>();
            String pageToken = null;
            do {
                Events page = service.events().list("primary")
                        .setTimeMin(new DateTime(from.toEpochMilli()))
                        .setTimeMax(new DateTime(to.toEpochMilli()))
                        .setSingleEvents(true)       // expand repeating events into single ones
                        .setOrderBy("startTime")
                        .setPageToken(pageToken)
                        .execute();

                if (page.getItems() != null) {
                    for (Event event : page.getItems()) {
                        if ("cancelled".equals(event.getStatus())) {
                            continue;
                        }
                        items.add(toItem(event));
                    }
                }
                pageToken = page.getNextPageToken();
            } while (pageToken != null);
            return items;
        } catch (IOException e) {
            throw new FetchException("Could not read Google Calendar: " + e.getMessage(), e);
        }
    }

    private Item toItem(Event event) {
        String title = (event.getSummary() == null || event.getSummary().isBlank())
                ? "(no title)" : event.getSummary();
        return new Item(
                event.getId(),
                title,
                toInstant(event.getStart()),
                toInstant(event.getEnd()),
                Source.GOOGLE,
                Label.WORK,
                Kind.EVENT);
    }

    /** Timed events carry a date-time. All-day events carry only a date, which we place at midnight local time. */
    private Instant toInstant(EventDateTime when) {
        DateTime dateTime = when.getDateTime();
        if (dateTime != null) {
            return Instant.ofEpochMilli(dateTime.getValue());
        }
        return LocalDate.parse(when.getDate().toStringRfc3339()).atStartOfDay(zone).toInstant();
    }
}