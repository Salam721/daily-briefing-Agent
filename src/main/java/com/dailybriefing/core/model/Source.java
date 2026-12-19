package com.dailybriefing.core.model;

/** Where an item came from. */
public enum Source {
    GOOGLE,     // Google Calendar, Gmail
    MICROSOFT,  // Outlook mail and calendar through Microsoft Graph
    LOCAL       // our own task database
}
