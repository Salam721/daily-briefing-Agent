package com.dailybriefing.core.google;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Logs in to your Google account. The first run opens a browser so you can
 * approve access. The login is then saved in the token folder, so later runs
 * start without asking again.
 */
public final class GoogleAuth {

    // Read-only access. Gmail is requested now so you only have to approve once;
    // the Gmail fetcher comes in a later sub-step.
    private static final List<String> SCOPES = List.of(
            "https://www.googleapis.com/auth/calendar.readonly",
            "https://www.googleapis.com/auth/gmail.readonly");

    private static final String USER_ID = "work";

    private GoogleAuth() {
    }

    public static Credential authorize(NetHttpTransport transport, Path clientSecretFile, Path tokenDir)
            throws IOException {
        GsonFactory json = GsonFactory.getDefaultInstance();

        GoogleClientSecrets secrets;
        try (Reader reader = Files.newBufferedReader(clientSecretFile)) {
            secrets = GoogleClientSecrets.load(json, reader);
        }

        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                transport, json, secrets, SCOPES)
                .setDataStoreFactory(new FileDataStoreFactory(tokenDir.toFile()))
                .setAccessType("offline")
                .build();

        LocalServerReceiver receiver = new LocalServerReceiver.Builder().build();
        return new AuthorizationCodeInstalledApp(flow, receiver).authorize(USER_ID);
    }
}