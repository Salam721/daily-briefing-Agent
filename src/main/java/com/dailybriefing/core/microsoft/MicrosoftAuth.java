package com.dailybriefing.core.microsoft;

import com.microsoft.aad.msal4j.IAccount;
import com.microsoft.aad.msal4j.IAuthenticationResult;
import com.microsoft.aad.msal4j.InteractiveRequestParameters;
import com.microsoft.aad.msal4j.ITokenCacheAccessAspect;
import com.microsoft.aad.msal4j.ITokenCacheAccessContext;
import com.microsoft.aad.msal4j.PublicClientApplication;
import com.microsoft.aad.msal4j.SilentParameters;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Set;

/**
 * Logs in to your school Microsoft account. The first run opens a browser so you can
 * approve access. The login is then saved in the token folder, so later runs sign in
 * silently until Microsoft asks for a fresh login.
 */
public final class MicrosoftAuth {

    // Read-only. offline_access (the refresh token) is added by the library itself.
    private static final Set<String> SCOPES = Set.of("Calendars.Read", "Mail.Read", "User.Read");

    private final PublicClientApplication app;

    public MicrosoftAuth(String clientId, String tenantId, Path tokenDir) throws IOException {
        Files.createDirectories(tokenDir);
        Path cacheFile = tokenDir.resolve("msal_cache.json");
        this.app = PublicClientApplication.builder(clientId)
                .authority("https://login.microsoftonline.com/" + tenantId + "/")
                .setTokenCacheAccessAspect(new FileTokenCache(cacheFile))
                .build();
    }

    /** Returns a valid access token, signing in through the browser only if there is no saved login. */
    public String accessToken() throws IOException {
        try {
            Collection<IAccount> accounts = app.getAccounts().join();
            if (!accounts.isEmpty()) {
                try {
                    SilentParameters silent = SilentParameters.builder(SCOPES, accounts.iterator().next()).build();
                    return app.acquireTokenSilently(silent).join().accessToken();
                } catch (RuntimeException e) {
                    // Saved login expired or was rejected: fall through to a fresh browser login.
                }
            }
            InteractiveRequestParameters interactive = InteractiveRequestParameters
                    .builder(new URI("http://localhost"))
                    .scopes(SCOPES)
                    .build();
            IAuthenticationResult result = app.acquireToken(interactive).join();
            return result.accessToken();
        } catch (RuntimeException e) {
            throw new IOException("Microsoft sign-in failed: " + e.getMessage(), e);
        } catch (java.net.URISyntaxException e) {
            throw new IOException(e);
        }
    }

    /** Keeps the login on disk between runs. */
    private static final class FileTokenCache implements ITokenCacheAccessAspect {
        private final Path file;

        FileTokenCache(Path file) {
            this.file = file;
        }

        @Override
        public void beforeCacheAccess(ITokenCacheAccessContext context) {
            try {
                if (Files.exists(file)) {
                    context.tokenCache().deserialize(Files.readString(file));
                }
            } catch (IOException e) {
                // No readable cache: the app simply asks you to sign in again.
            }
        }

        @Override
        public void afterCacheAccess(ITokenCacheAccessContext context) {
            if (context.hasCacheChanged()) {
                try {
                    Files.writeString(file, context.tokenCache().serialize());
                } catch (IOException e) {
                    // Could not save: the login just will not survive the next run.
                }
            }
        }
    }
}