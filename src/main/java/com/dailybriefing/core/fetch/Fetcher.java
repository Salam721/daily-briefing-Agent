package com.dailybriefing.core.fetch;

import com.dailybriefing.core.model.Item;

import java.time.Instant;
import java.util.List;

/**
 * The contract every source follows. The Google fetcher, the Microsoft Graph
 * fetcher and the task database fetcher all implement this, so the rest of
 * the app treats them the same way.
 */
public interface Fetcher {

    /**
     * Returns the items that overlap the window from (inclusive) to (exclusive),
     * in the common Item format. The caller decides what "today" means and
     * passes in the window, which keeps time zone logic out of the fetchers.
     */
    List<Item> fetch(Instant from, Instant to) throws FetchException;
}
