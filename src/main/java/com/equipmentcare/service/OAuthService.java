package com.equipmentcare.service;

import com.equipmentcare.database.UserDAO;
import com.equipmentcare.model.Models.Role;
import com.equipmentcare.model.Models.User;
import com.sun.net.httpserver.HttpServer;

import java.awt.Desktop;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Standards-compliant direct-browser Desktop OAuth 2.0 / OpenID Connect service for Google (PKCE) and GitHub (PKCE + CSRF state).
 * Credentials are read strictly from system properties, environment variables, or local untracked oauth.properties — never hardcoded.
 */
public class OAuthService {

    public enum Provider {
        GOOGLE("Google"),
        GITHUB("GitHub");

        private final String displayName;

        /**
         * Creates a provider value with its user-facing name.
         *
         * @param displayName label shown to users
         */
        Provider(final String displayName) {
            this.displayName = displayName;
        }

        /**
         * Returns the provider name shown in messages and the user interface.
         *
         * @return the provider's display name
         */
        public String getDisplayName() {
            return displayName;
        }
    }

    /**
     * Verified identity information returned by an external OAuth provider.
     *
     * @param provider provider that issued the identity
     * @param providerId stable identifier assigned by the provider
     * @param email email address returned by the provider, or blank when unavailable
     * @param emailVerified whether the provider verified the email address
     * @param name display name returned by the provider, if available
     */
    public record OAuthIdentity(Provider provider, String providerId, String email, boolean emailVerified, String name) {
    }

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final AtomicBoolean AUTH_IN_PROGRESS = new AtomicBoolean(false);
    private static final AtomicReference<CompletableFuture<Map<String, String>>> ACTIVE_CALLBACK = new AtomicReference<>();

    private final UserDAO userDAO;
    private volatile HttpClient httpClient;

    /** Creates the service with a standard user DAO and a lazily initialized HTTP client. */
    public OAuthService() {
        this(new UserDAO(), null);
    }

    /**
     * Creates the service with injected persistence and HTTP collaborators.
     *
     * @param userDAO data access object used to resolve and persist users
     * @param httpClient HTTP client to use, or {@code null} to create one on demand
     */
    public OAuthService(final UserDAO userDAO, final HttpClient httpClient) {
        this.userDAO = userDAO;
        this.httpClient = httpClient;
    }

    /**
     * Reports whether an interactive OAuth flow is currently active.
     *
     * @return {@code true} while an OAuth flow is in progress
     */
    public static boolean isAuthInProgress() {
        return AUTH_IN_PROGRESS.get();
    }

    /**
     * Cancels the callback wait for the active OAuth flow, if one is pending.
     */
    public static void cancelActiveAuth() {
        CompletableFuture<Map<String, String>> pending = ACTIVE_CALLBACK.getAndSet(null);
        if (pending != null && !pending.isDone()) {
            pending.cancel(true);
        }
    }

    private HttpClient getHttpClient() {
        if (httpClient == null) {
            synchronized (this) {
                if (httpClient == null) {
                    httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12)).build();
                }
            }
        }
        return httpClient;
    }

    /**
     * Reports whether a Google client ID is available in the supported configuration sources.
     *
     * @return {@code true} when a Google client ID is configured
     */
    public boolean isGoogleConfigured() {
        return !readConfig("EQUIPMENTCARE_GOOGLE_CLIENT_ID", "equipmentcare.google.clientId").isBlank();
    }

    /**
     * Reports whether both required GitHub OAuth credentials are configured.
     *
     * @return {@code true} when the GitHub client ID and secret are configured
     */
    public boolean isGithubConfigured() {
        return !readConfig("EQUIPMENTCARE_GITHUB_CLIENT_ID", "equipmentcare.github.clientId").isBlank()
                && !readConfig("EQUIPMENTCARE_GITHUB_CLIENT_SECRET", "equipmentcare.github.clientSecret").isBlank();
    }

    /**
     * Returns setup instructions for configuring Google OAuth.
     *
     * @return a configuration hint describing the required Google credentials
     */
    public String getGoogleConfigurationHint() {
        return "Google OAuth 2.0 (Desktop PKCE) Setup Requirements:\n\n"
                + "1. Create a 'Desktop app' OAuth Client ID in Google Cloud Console.\n"
                + "2. Configure credentials via EITHER:\n"
                + "   • Local file: copy oauth.properties.example to oauth.properties (or ~/.equipmentcare/oauth.properties) and set:\n"
                + "     equipmentcare.google.clientId=<your-client-id>\n"
                + "   • Or environment variable: EQUIPMENTCARE_GOOGLE_CLIENT_ID\n"
                + "     (plus EQUIPMENTCARE_GOOGLE_CLIENT_SECRET if your client enforces a secret)\n"
                + "3. Restart EquipmentCare and click Continue with Google on the sign-in screen.";
    }

    /**
     * Returns setup instructions for configuring GitHub OAuth.
     *
     * @return a configuration hint describing the required GitHub credentials
     */
    public String getGithubConfigurationHint() {
        return "GitHub OAuth 2.0 Setup Requirements:\n\n"
                + "1. Create a GitHub OAuth App (GitHub Settings -> Developer settings -> OAuth Apps).\n"
                + "2. Set Authorization callback URL to: http://127.0.0.1/callback\n"
                + "3. Configure credentials via EITHER:\n"
                + "   • Local file: copy oauth.properties.example to oauth.properties (or ~/.equipmentcare/oauth.properties) and set:\n"
                + "     equipmentcare.github.clientId=<your-client-id>\n"
                + "     equipmentcare.github.clientSecret=<your-client-secret>\n"
                + "   • Or environment variables: EQUIPMENTCARE_GITHUB_CLIENT_ID and EQUIPMENTCARE_GITHUB_CLIENT_SECRET\n"
                + "4. Restart EquipmentCare and click Continue with GitHub on the sign-in screen.";
    }

    /**
     * Performs an interactive direct-browser loopback OAuth 2.0 login and either authenticates
     * an existing linked account, safely links an eligible verified Student account with matching
     * verified email, or provisions a new Role.STUDENT account when the user is new.
     * Never grants Admin/Technician roles automatically and never links unverified or staff emails silently.
     */
    /**
     * Completes an interactive OAuth login and resolves the returned identity to an EquipmentCare user.
     *
     * @param provider external identity provider to authenticate with
     * @return the authenticated or newly provisioned EquipmentCare user
     * @throws Exception if configuration, browser authentication, identity verification, or persistence fails
     */
    public User authenticateWithProvider(final Provider provider) throws Exception {
        OAuthIdentity identity = executeInteractiveOAuth(provider);
        return completeAuthenticatedIdentity(identity);
    }

    /**
     * Resolves or safely provisions an authenticated EquipmentCare user from a verified OAuth identity.
     *
     * @param identity verified identity data returned by an OAuth provider
     * @return the matched, linked, or newly created student account
     * @throws SecurityException if the identity is missing or cannot be safely linked
     * @throws IllegalArgumentException if a matching account is disabled
     * @throws SQLException if account lookup or persistence fails
     */
    public User completeAuthenticatedIdentity(final OAuthIdentity identity) throws SQLException {
        if (identity == null || identity.provider() == null
                || identity.providerId() == null || identity.providerId().isBlank()) {
            throw new SecurityException("Missing verified external provider identity.");
        }
        Provider provider = identity.provider();
        User matched = switch (provider) {
            case GOOGLE -> userDAO.findByGoogleSubject(identity.providerId());
            case GITHUB -> userDAO.findByGithubId(identity.providerId());
        };
        if (matched != null) {
            if (!matched.isActive()) {
                throw new IllegalArgumentException("This account is disabled. Please contact an administrator.");
            }
            AuthService.setAuthenticatedSession(matched);
            return matched;
        }

        String normalizedEmail = identity.email() == null ? "" : identity.email().trim().toLowerCase(Locale.ROOT);
        if (!normalizedEmail.isBlank()) {
            User existingByEmail = userDAO.findByEmail(normalizedEmail);
            if (existingByEmail != null) {
                if (!existingByEmail.isActive()) {
                    throw new IllegalArgumentException("This account is disabled. Please contact an administrator.");
                }
                if (existingByEmail.getRole() != Role.STUDENT) {
                    throw new SecurityException("This email belongs to an existing " + existingByEmail.getRole().getDisplayName()
                            + " account. Sign in with your password and connect " + provider.getDisplayName()
                            + " in Profile Settings for security.");
                }
                if (!identity.emailVerified() || !existingByEmail.isEmailVerified()) {
                    throw new SecurityException("An unverified or unlinked account already uses '" + normalizedEmail
                            + "'. Sign in with your password and link " + provider.getDisplayName()
                            + " in Profile Settings to prevent duplicate accounts.");
                }
                String existingProviderId = provider == Provider.GOOGLE
                        ? existingByEmail.getGoogleSubject()
                        : existingByEmail.getGithubId();
                if (existingProviderId != null && !existingProviderId.isBlank()
                        && !existingProviderId.equals(identity.providerId())) {
                    throw new SecurityException("This account is already linked to a different "
                            + provider.getDisplayName() + " identity.");
                }

                if (provider == Provider.GOOGLE) {
                    existingByEmail.setGoogleSubject(identity.providerId());
                } else {
                    existingByEmail.setGithubId(identity.providerId());
                }
                userDAO.update(existingByEmail);
                AuthService.setAuthenticatedSession(existingByEmail);
                return existingByEmail;
            }
        }

        // Provision a brand-new standard STUDENT account (never Admin or Technician)
        String baseName = !normalizedEmail.isBlank()
                ? normalizedEmail.substring(0, normalizedEmail.indexOf('@'))
                : (identity.name() != null && !identity.name().isBlank() ? identity.name() : provider.name().toLowerCase() + "_user");
        String uniqueUsername = generateUniqueUsername(baseName, provider);

        String displayName = (identity.name() != null && !identity.name().isBlank())
                ? identity.name().trim()
                : (!normalizedEmail.isBlank() ? normalizedEmail.substring(0, normalizedEmail.indexOf('@'))
                        : provider.getDisplayName() + " User");

        byte[] randomSecretBytes = new byte[32];
        RANDOM.nextBytes(randomSecretBytes);
        String randomInternalSecret = Base64.getUrlEncoder().withoutPadding().encodeToString(randomSecretBytes);

        User newUser = new User();
        newUser.setFullName(displayName);
        newUser.setUsername(uniqueUsername);
        newUser.setEmail(normalizedEmail);
        newUser.setEmailVerified(identity.emailVerified() && !normalizedEmail.isBlank());
        newUser.setPasswordHash(AuthService.hashPassword(randomInternalSecret));
        newUser.setRole(Role.STUDENT);
        newUser.setStatus(User.STATUS_ACTIVE);
        if (provider == Provider.GOOGLE) {
            newUser.setGoogleSubject(identity.providerId());
        } else {
            newUser.setGithubId(identity.providerId());
        }

        User created = userDAO.insert(newUser);
        AuthService.setAuthenticatedSession(created);
        return created;
    }

    private String generateUniqueUsername(final String rawBase, final Provider provider) throws SQLException {
        String sanitized = rawBase == null ? "" : rawBase.toLowerCase().replaceAll("[^a-z0-9_]", "");
        if (sanitized.length() < 3) {
            sanitized = provider.name().toLowerCase() + "_" + sanitized;
        }
        if (sanitized.length() > 22) {
            sanitized = sanitized.substring(0, 22);
        }
        String candidate = sanitized;
        int suffix = 1;
        while (userDAO.existsByUsername(candidate, null)) {
            candidate = sanitized + "_" + suffix;
            suffix++;
        }
        return candidate;
    }

    /**
     * Allows an already-authenticated user to securely verify and link their Google or GitHub identity.
     *
     * @param provider provider identity to link
     * @return the refreshed authenticated user
     * @throws Exception if authentication, ownership validation, or persistence fails
     */
    public User linkProviderToCurrentUser(final Provider provider) throws Exception {
        User current = AccessControlService.requireAuthenticated();
        OAuthIdentity identity = executeInteractiveOAuth(provider);

        User existingOwner = switch (provider) {
            case GOOGLE -> userDAO.findByGoogleSubject(identity.providerId());
            case GITHUB -> userDAO.findByGithubId(identity.providerId());
        };
        if (existingOwner != null && existingOwner.getId() != current.getId()) {
            throw new SecurityException("That " + provider.getDisplayName()
                    + " account is already linked to another EquipmentCare user.");
        }

        User fresh = userDAO.findById(current.getId());
        if (fresh == null) {
            throw new IllegalArgumentException("Current user record no longer exists.");
        }
        if (provider == Provider.GOOGLE) {
            fresh.setGoogleSubject(identity.providerId());
        } else {
            fresh.setGithubId(identity.providerId());
        }
        if (fresh.getEmail().isBlank() && identity.email() != null && !identity.email().isBlank() && identity.emailVerified()) {
            if (!userDAO.existsByEmail(identity.email(), fresh.getId())) {
                fresh.setEmail(identity.email());
                fresh.setEmailVerified(true);
            }
        }
        userDAO.update(fresh);
        AuthService.refreshCurrentUser();
        return AuthService.getCurrentUser();
    }

    /**
     * Unlinks the selected external identity from the current user's account.
     *
     * @param provider provider identity to unlink
     * @throws SQLException if the account update or session refresh fails
     * @throws SecurityException if no active user is authenticated
     */
    public void unlinkProviderFromCurrentUser(final Provider provider) throws SQLException {
        User current = AccessControlService.requireAuthenticated();
        User fresh = userDAO.findById(current.getId());
        if (fresh == null) {
            return;
        }
        if (provider == Provider.GOOGLE) {
            fresh.setGoogleSubject("");
        } else {
            fresh.setGithubId("");
        }
        userDAO.update(fresh);
        AuthService.refreshCurrentUser();
    }

    private OAuthIdentity executeInteractiveOAuth(final Provider provider) throws Exception {
        if (provider == Provider.GOOGLE && !isGoogleConfigured()) {
            throw new IllegalStateException(getGoogleConfigurationHint());
        }
        if (provider == Provider.GITHUB && !isGithubConfigured()) {
            throw new IllegalStateException(getGithubConfigurationHint());
        }

        if (!AUTH_IN_PROGRESS.compareAndSet(false, true)) {
            throw new IllegalStateException(
                    "An authentication flow is already open in your browser. Complete or cancel it before starting another.");
        }

        HttpServer server = null;
        try {
            String state = randomUrlSafe(24);
            String codeVerifier = randomUrlSafe(48);
            String codeChallenge = sha256Base64Url(codeVerifier);

            CompletableFuture<Map<String, String>> callbackFuture = new CompletableFuture<>();
            ACTIVE_CALLBACK.set(callbackFuture);

            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            int port = server.getAddress().getPort();
            String redirectUri = "http://127.0.0.1:" + port + "/callback";

            server.createContext("/callback", exchange -> {
                Map<String, String> queryParams = parseQuery(exchange.getRequestURI().getRawQuery());
                boolean hasError = queryParams.containsKey("error");
                String title = hasError ? "Authentication Cancelled" : "EquipmentCare Verified";
                String subtitle = hasError
                        ? "Authorization was declined or cancelled. You may close this browser tab and return to EquipmentCare."
                        : "Your " + provider.getDisplayName() + " sign-in response was received. You may close this browser tab and return to EquipmentCare.";
                String html = "<!DOCTYPE html><html><body style='margin:0;min-height:100vh;display:flex;align-items:center;"
                        + "justify-content:center;font-family:Segoe UI,Inter,sans-serif;background:#070B14;color:#F2F5FC;'>"
                        + "<div style='max-width:440px;padding:30px 32px;background:#10182A;border:1px solid #1C2942;"
                        + "border-radius:10px;border-left:3px solid " + (hasError ? "#E56B77" : "#357CF6") + ";'>"
                        + "<h2 style='margin:0 0 10px 0;font-size:20px;color:#F2F5FC;'>" + title + "</h2>"
                        + "<p style='margin:0;font-size:14px;line-height:1.5;color:#A5B5CE;'>" + subtitle + "</p>"
                        + "</div></body></html>";
                byte[] payload = html.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, payload.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(payload);
                }
                callbackFuture.complete(queryParams);
            });
            server.start();

            String authUrl = buildAuthorizeUrl(provider, redirectUri, state, codeChallenge);
            openSystemBrowser(authUrl);

            Map<String, String> params;
            try {
                params = callbackFuture.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException e) {
                throw new IllegalStateException(
                        provider.getDisplayName() + " sign-in timed out in the browser. Click Continue with "
                                + provider.getDisplayName() + " to try again.");
            } catch (java.util.concurrent.CancellationException e) {
                throw new IllegalStateException(provider.getDisplayName() + " authentication was cancelled.");
            }

            if (params.containsKey("error")) {
                String err = params.get("error");
                if ("access_denied".equalsIgnoreCase(err)) {
                    throw new SecurityException("Sign-in with " + provider.getDisplayName() + " was cancelled.");
                }
                throw new SecurityException(provider.getDisplayName() + " authentication failed: " + err);
            }

            String returnedState = params.get("state");
            if (returnedState == null || !MessageDigest.isEqual(
                    state.getBytes(StandardCharsets.UTF_8), returnedState.getBytes(StandardCharsets.UTF_8))) {
                throw new SecurityException("OAuth CSRF state validation failed. Authentication rejected.");
            }
            String code = params.get("code");
            if (code == null || code.isBlank()) {
                throw new SecurityException("Missing authorization code from " + provider.getDisplayName() + ".");
            }

            return provider == Provider.GOOGLE
                    ? completeGoogleFlow(code, codeVerifier, redirectUri)
                    : completeGithubFlow(code, codeVerifier, redirectUri);
        } finally {
            ACTIVE_CALLBACK.set(null);
            AUTH_IN_PROGRESS.set(false);
            if (server != null) {
                server.stop(0);
            }
        }
    }

    private String buildAuthorizeUrl(
            final Provider provider, final String redirectUri, final String state, final String codeChallenge) {
        if (provider == Provider.GOOGLE) {
            String clientId = readConfig("EQUIPMENTCARE_GOOGLE_CLIENT_ID", "equipmentcare.google.clientId");
            return "https://accounts.google.com/o/oauth2/v2/auth"
                    + "?client_id=" + urlEncode(clientId)
                    + "&redirect_uri=" + urlEncode(redirectUri)
                    + "&response_type=code"
                    + "&scope=" + urlEncode("openid email profile")
                    + "&prompt=" + urlEncode("select_account")
                    + "&state=" + urlEncode(state)
                    + "&code_challenge=" + urlEncode(codeChallenge)
                    + "&code_challenge_method=S256";
        }
        String clientId = readConfig("EQUIPMENTCARE_GITHUB_CLIENT_ID", "equipmentcare.github.clientId");
        return "https://github.com/login/oauth/authorize"
                + "?client_id=" + urlEncode(clientId)
                + "&redirect_uri=" + urlEncode(redirectUri)
                + "&scope=" + urlEncode("read:user user:email")
                + "&state=" + urlEncode(state)
                + "&code_challenge=" + urlEncode(codeChallenge)
                + "&code_challenge_method=S256";
    }

    private OAuthIdentity completeGoogleFlow(
            final String code, final String codeVerifier, final String redirectUri) throws Exception {
        String clientId = readConfig("EQUIPMENTCARE_GOOGLE_CLIENT_ID", "equipmentcare.google.clientId");
        String clientSecret = readConfig("EQUIPMENTCARE_GOOGLE_CLIENT_SECRET", "equipmentcare.google.clientSecret");

        StringBuilder form = new StringBuilder();
        form.append("code=").append(urlEncode(code));
        form.append("&client_id=").append(urlEncode(clientId));
        if (!clientSecret.isBlank()) {
            form.append("&client_secret=").append(urlEncode(clientSecret));
        }
        form.append("&redirect_uri=").append(urlEncode(redirectUri));
        form.append("&grant_type=authorization_code");
        form.append("&code_verifier=").append(urlEncode(codeVerifier));

        HttpRequest tokenReq = HttpRequest.newBuilder(URI.create("https://oauth2.googleapis.com/token"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form.toString()))
                .build();
        HttpResponse<String> tokenRes = getHttpClient().send(tokenReq, HttpResponse.BodyHandlers.ofString());
        if (tokenRes.statusCode() != 200) {
            throw new SecurityException("Google token exchange failed (HTTP " + tokenRes.statusCode() + ").");
        }
        String accessToken = extractJsonString(tokenRes.body(), "access_token");
        if (accessToken.isBlank()) {
            throw new SecurityException("Google access token missing in response.");
        }

        HttpRequest userReq = HttpRequest.newBuilder(URI.create("https://openidconnect.googleapis.com/v1/userinfo"))
                .header("Authorization", "Bearer " + accessToken)
                .GET()
                .build();
        HttpResponse<String> userRes = getHttpClient().send(userReq, HttpResponse.BodyHandlers.ofString());
        if (userRes.statusCode() != 200) {
            throw new SecurityException("Google identity verification failed (HTTP " + userRes.statusCode() + ").");
        }

        String sub = extractJsonString(userRes.body(), "sub");
        String email = extractJsonString(userRes.body(), "email");
        boolean verified = extractJsonBoolean(userRes.body(), "email_verified");
        String name = extractJsonString(userRes.body(), "name");
        if (sub.isBlank()) {
            throw new SecurityException("Verified Google subject identifier was not returned.");
        }
        return new OAuthIdentity(Provider.GOOGLE, sub, email, verified, name);
    }

    private OAuthIdentity completeGithubFlow(
            final String code, final String codeVerifier, final String redirectUri) throws Exception {
        String clientId = readConfig("EQUIPMENTCARE_GITHUB_CLIENT_ID", "equipmentcare.github.clientId");
        String clientSecret = readConfig("EQUIPMENTCARE_GITHUB_CLIENT_SECRET", "equipmentcare.github.clientSecret");

        String form = "client_id=" + urlEncode(clientId)
                + "&client_secret=" + urlEncode(clientSecret)
                + "&code=" + urlEncode(code)
                + "&redirect_uri=" + urlEncode(redirectUri)
                + "&code_verifier=" + urlEncode(codeVerifier);

        HttpRequest tokenReq = HttpRequest.newBuilder(URI.create("https://github.com/login/oauth/access_token"))
                .header("Accept", "application/json")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        HttpResponse<String> tokenRes = getHttpClient().send(tokenReq, HttpResponse.BodyHandlers.ofString());
        if (tokenRes.statusCode() != 200) {
            throw new SecurityException("GitHub token exchange failed (HTTP " + tokenRes.statusCode() + ").");
        }
        String accessToken = extractJsonString(tokenRes.body(), "access_token");
        if (accessToken.isBlank()) {
            throw new SecurityException("GitHub access token missing in response.");
        }

        HttpRequest userReq = HttpRequest.newBuilder(URI.create("https://api.github.com/user"))
                .header("Authorization", "Bearer " + accessToken)
                .header("Accept", "application/vnd.github+json")
                .GET()
                .build();
        HttpResponse<String> userRes = getHttpClient().send(userReq, HttpResponse.BodyHandlers.ofString());
        if (userRes.statusCode() != 200) {
            throw new SecurityException("GitHub identity verification failed (HTTP " + userRes.statusCode() + ").");
        }

        String id = extractJsonNumberOrString(userRes.body(), "id");
        String name = extractJsonString(userRes.body(), "name");
        String email = extractJsonString(userRes.body(), "email");
        boolean verified = false;

        HttpRequest emailReq = HttpRequest.newBuilder(URI.create("https://api.github.com/user/emails"))
                .header("Authorization", "Bearer " + accessToken)
                .header("Accept", "application/vnd.github+json")
                .GET()
                .build();
        HttpResponse<String> emailRes = getHttpClient().send(emailReq, HttpResponse.BodyHandlers.ofString());
        if (emailRes.statusCode() == 200) {
            Matcher m = Pattern.compile("\\{[^}]*\"email\"\\s*:\\s*\"([^\"]+)\"[^}]*\"primary\"\\s*:\\s*true[^}]*\"verified\"\\s*:\\s*true[^}]*\\}")
                    .matcher(emailRes.body());
            if (m.find()) {
                email = m.group(1);
                verified = true;
            }
        }
        if (id.isBlank()) {
            throw new SecurityException("GitHub user ID was not returned.");
        }
        return new OAuthIdentity(Provider.GITHUB, id, email, verified, name);
    }

    private void openSystemBrowser(final String url) throws IOException {
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            throw new UnsupportedOperationException(
                    "Unable to launch the default web browser automatically in this environment.");
        }
        try {
            Desktop.getDesktop().browse(URI.create(url));
        } catch (IOException | RuntimeException e) {
            throw new IOException("Could not open your default web browser. Check OS default browser settings.", e);
        }
    }

    private static Map<String, String> parseQuery(final String rawQuery) {
        Map<String, String> map = new HashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) {
            return map;
        }
        for (String pair : rawQuery.split("&")) {
            String[] kv = pair.split("=", 2);
            String k = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String v = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            map.put(k, v);
        }
        return map;
    }

    private static String extractJsonString(final String json, final String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : "";
    }

    private static String extractJsonNumberOrString(final String json, final String key) {
        String s = extractJsonString(json, key);
        if (!s.isBlank()) {
            return s;
        }
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(\\d+)").matcher(json);
        return m.find() ? m.group(1) : "";
    }

    private static boolean extractJsonBoolean(final String json, final String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(true|false)").matcher(json);
        return m.find() && Boolean.parseBoolean(m.group(1));
    }

    private static String randomUrlSafe(final int bytesLen) {
        byte[] buf = new byte[bytesLen];
        RANDOM.nextBytes(buf);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(buf);
    }

    private static String sha256Base64Url(final String input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest(input.getBytes(StandardCharsets.US_ASCII));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
    }

    private static String urlEncode(final String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8);
    }

    private String readConfig(final String envName, final String propName) {
        String prop = System.getProperty(propName);
        if (prop != null && !prop.isBlank()) {
            return prop.trim();
        }
        String env = System.getenv(envName);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        for (Path candidate : new Path[]{
                Path.of("oauth.properties"),
                Path.of(System.getProperty("user.home"), ".equipmentcare", "oauth.properties")
        }) {
            if (Files.isRegularFile(candidate)) {
                try (InputStream in = Files.newInputStream(candidate)) {
                    Properties props = new Properties();
                    props.load(in);
                    String val = props.getProperty(propName);
                    if (val != null && !val.isBlank()) {
                        return val.trim();
                    }
                } catch (IOException ignored) {
                }
            }
        }
        return "";
    }
}
