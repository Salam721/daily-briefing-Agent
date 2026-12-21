package com.dailybriefing.core.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Reads settings from config.properties (the git-ignored copy of config.example). */
public final class AppConfig {

    private final Properties props;

    private AppConfig(Properties props) {
        this.props = props;
    }

    public static AppConfig load(Path path) throws IOException {
        if (!Files.exists(path)) {
            throw new IOException("Missing " + path + ". Copy config.example to config.properties and fill it in.");
        }
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(path)) {
            props.load(reader);
        }
        return new AppConfig(props);
    }

    /** A setting that must be present and non-blank. */
    public String require(String key) {
        String value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Setting '" + key + "' is empty in config.properties");
        }
        return value.trim();
    }

    /** A setting with a fallback when it is missing or blank. */
    public String get(String key, String fallback) {
        String value = props.getProperty(key);
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }
}