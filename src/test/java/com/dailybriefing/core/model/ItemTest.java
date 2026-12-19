package com.dailybriefing.core.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ItemTest {

    private static final Instant NINE = Instant.parse("2026-12-21T14:00:00Z");
    private static final Instant TEN = Instant.parse("2026-12-21T15:00:00Z");

    private Item item(Source source, Label label, Instant start, Instant end) {
        return new Item("1", "thing", start, end, source, label, Kind.EVENT);
    }

    @Test
    void microsoftIsBlueEvenForWork() {
        assertEquals(TagColor.BLUE, item(Source.MICROSOFT, Label.WORK, NINE, TEN).tagColor());
    }

    @Test
    void googleIsOrangeEvenForSchool() {
        assertEquals(TagColor.ORANGE, item(Source.GOOGLE, Label.SCHOOL, NINE, TEN).tagColor());
    }

    @Test
    void localTasksFollowTheirLabel() {
        assertEquals(TagColor.BLUE, item(Source.LOCAL, Label.SCHOOL, NINE, TEN).tagColor());
        assertEquals(TagColor.ORANGE, item(Source.LOCAL, Label.WORK, NINE, TEN).tagColor());
    }

    @Test
    void endBeforeStartIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> item(Source.GOOGLE, Label.WORK, TEN, NINE));
    }

    @Test
    void emailCanHaveSameStartAndEnd() {
        item(Source.MICROSOFT, Label.SCHOOL, NINE, NINE);
    }
}
