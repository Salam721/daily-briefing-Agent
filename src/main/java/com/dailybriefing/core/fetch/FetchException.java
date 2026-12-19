package com.dailybriefing.core.fetch;

/** Thrown when a fetcher cannot get its items (login expired, network down, and so on). */
public class FetchException extends Exception {
    public FetchException(String message) {
        super(message);
    }

    public FetchException(String message, Throwable cause) {
        super(message, cause);
    }
}
