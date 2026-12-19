package com.dailybriefing.ui;

/**
 * Command line entry point. The ui package only calls into core, never the
 * other way around, so a voice interface can be added later without touching
 * the logic.
 */
public class Main {
    public static void main(String[] args) {
        System.out.println("daily-briefing skeleton is running. Nothing to fetch yet.");
    }
}
