package com.dailybriefing.core.google;

import com.dailybriefing.core.fetch.FetchException;
import com.dailybriefing.core.fetch.Fetcher;
import com.dailybriefing.core.model.Item;
import com.dailybriefing.core.model.Kind;
import com.dailybriefing.core.model.Label;
import com.dailybriefing.core.model.Source;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.model.ListMessagesResponse;
import com.google.api.services.gmail.model.Message;
import com.google.api.services.gmail.model.MessagePartHeader;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Fetches the emails that reached your Gmail inbox inside the time window. It reads only the
 * subject, sender and received time, never the message body. Everything here is tagged
 * WORK and GOOGLE, and an email's start and end are both the moment it arrived.
 */
public final class GmailFetcher implements Fetcher {

    /** Keeps a busy day from flooding the timeline or making many requests. */
    private static final long MAX_MESSAGES = 25;

    private final Gmail service;

    public GmailFetcher(Gmail service) {
        this.service = service;
    }

    @Override
    public List<Item> fetch(Instant from, Instant to) throws FetchException {
        try {
            // Gmail search accepts times as seconds since 1970.
            String query = "in:inbox after:" + from.getEpochSecond() + " before:" + to.getEpochSecond();
            ListMessagesResponse list = service.users().messages().list("me")
                    .setQ(query)
                    .setMaxResults(MAX_MESSAGES)
                    .execute();

            List<Item> items = new ArrayList<>();
            if (list.getMessages() == null) {
                return items;
            }
            for (Message reference : list.getMessages()) {
                Message message = service.users().messages().get("me", reference.getId())
                        .setFormat("metadata")
                        .setMetadataHeaders(List.of("Subject", "From"))
                        .execute();
                items.add(toItem(message));
            }
            return items;
        } catch (IOException e) {
            throw new FetchException("Could not read Gmail: " + e.getMessage(), e);
        }
    }

    private Item toItem(Message message) {
        String subject = header(message, "Subject");
        if (subject.isBlank()) {
            subject = "(no subject)";
        }
        String sender = senderName(header(message, "From"));
        Instant received = Instant.ofEpochMilli(message.getInternalDate());
        return new Item(
                message.getId(),
                "Email from " + sender + ": " + subject,
                received,
                received,
                Source.GOOGLE,
                Label.WORK,
                Kind.EMAIL);
    }

    private String header(Message message, String name) {
        if (message.getPayload() == null || message.getPayload().getHeaders() == null) {
            return "";
        }
        for (MessagePartHeader header : message.getPayload().getHeaders()) {
            if (name.equalsIgnoreCase(header.getName())) {
                return header.getValue() == null ? "" : header.getValue();
            }
        }
        return "";
    }

    /** Turns "Jane Smith <jane@example.com>" into "Jane Smith". */
    private String senderName(String from) {
        int angle = from.indexOf('<');
        String name = angle > 0 ? from.substring(0, angle) : from;
        name = name.replace("\"", "").trim();
        return name.isEmpty() ? "unknown sender" : name;
    }
}