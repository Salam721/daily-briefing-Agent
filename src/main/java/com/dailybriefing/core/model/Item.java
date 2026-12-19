package com.dailybriefing.core.model;

import java.time.Instant;
import java.util.Objects;

/**
 * One thing on your timeline: a calendar event, an email, or a task.
 * Every fetcher returns items in this one format.
 *
 * For an email, start and end are both the time it was received.
 * For a task, start is when to begin and end is when it must be done.
 */
public record Item(
        String id,
        String title,
        Instant start,
        Instant end,
        Source source,
        Label label,
        Kind kind) {

    public Item {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(kind, "kind");
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("end must not be before start");
        }
    }

    /**
     * Blue for anything from Microsoft, orange for anything from Google.
     * Our own tasks have no provider, so they follow their label:
     * school is blue, work is orange.
     */
    public TagColor tagColor() {
        return switch (source) {
            case MICROSOFT -> TagColor.BLUE;
            case GOOGLE -> TagColor.ORANGE;
            case LOCAL -> label == Label.SCHOOL ? TagColor.BLUE : TagColor.ORANGE;
        };
    }
}
