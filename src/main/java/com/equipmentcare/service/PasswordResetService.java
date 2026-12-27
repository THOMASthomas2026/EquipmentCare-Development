package com.equipmentcare.service;

import com.equipmentcare.database.AuthTokenDAO;
import com.equipmentcare.database.UserDAO;
import com.equipmentcare.model.Models.User;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Handles password recovery requests, hashed time-limited single-use reset tokens, and verification.
 */
public class PasswordResetService {

    public static final int TOKEN_TTL_MINUTES = 15;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserDAO userDAO;
    private final AuthTokenDAO tokenDAO;
    private final EmailService emailService;

    /**
     * Summarizes whether password recovery email delivery was configured and attempted.
     *
     * @param emailProviderConfigured whether the email provider has valid configuration
     * @param deliveryAttempted whether a delivery attempt was made
     * @param deliverySucceeded whether delivery succeeded or no active matching account needed delivery
     * @param uiMessage user-facing recovery status message
     */
    public record ResetRequestOutcome(boolean emailProviderConfigured, boolean deliveryAttempted,
                                      boolean deliverySucceeded, String uiMessage) {
    }

    /** Creates the service with standard user, token, and email collaborators. */
    public PasswordResetService() {
        this(new UserDAO(), new AuthTokenDAO(), new EmailService());
    }

    /**
     * Creates the service with injected persistence and email collaborators.
     *
     * @param userDAO data access object used to find accounts
     * @param tokenDAO data access object used to issue and consume reset tokens
     * @param emailService service used to deliver reset instructions
     */
    public PasswordResetService(
            final UserDAO userDAO, final AuthTokenDAO tokenDAO, final EmailService emailService) {
        this.userDAO = userDAO;
        this.tokenDAO = tokenDAO;
        this.emailService = emailService;
    }

    /**
     * Initiates password recovery without revealing whether a given email exists in the database.
     *
     * @param email address requesting password recovery
     * @return delivery configuration and user-facing outcome
     * @throws IllegalArgumentException if the email address is invalid
     * @throws SQLException if account lookup or token persistence fails
     */
    public ResetRequestOutcome requestPasswordReset(final String email) throws SQLException {
        if (email == null || email.isBlank() || !AuthService.isValidEmail(email)) {
            throw new IllegalArgumentException("Please enter a valid registered email address.");
        }

        if (!emailService.isConfigured()) {
            return new ResetRequestOutcome(
                    false,
                    false,
                    false,
                    "Email recovery requires an SMTP mail provider configuration. "
                            + "Set EQUIPMENTCARE_SMTP_HOST, EQUIPMENTCARE_SMTP_PORT, EQUIPMENTCARE_SMTP_USER, "
                            + "EQUIPMENTCARE_SMTP_PASS, and EQUIPMENTCARE_SMTP_FROM to send reset tokens. No email was sent."
            );
        }

        String normalizedEmail = email.trim().toLowerCase();
        User user = userDAO.findByEmail(normalizedEmail);
        if (user != null && user.isActive()) {
            String rawToken = issueTokenForUser(user.getId(), LocalDateTime.now().plusMinutes(TOKEN_TTL_MINUTES));
            EmailService.DeliveryResult result = emailService.sendPasswordResetEmail(
                    normalizedEmail, rawToken, TOKEN_TTL_MINUTES);
            if (!result.sent()) {
                return new ResetRequestOutcome(true, true, false,
                        "Unable to send recovery email at this time: " + result.message());
            }
        }

        return new ResetRequestOutcome(
                true,
                true,
                true,
                "If an active account is registered with that email address, "
                        + "a single-use reset token has been sent (valid for " + TOKEN_TTL_MINUTES + " minutes)."
        );
    }

    /**
     * Creates a hashed, expiring reset token in SQLite (used by email recovery and automated tests).
     *
     * @param userId account identifier for the token
     * @param expiresAt token expiration time
     * @return the raw token that may be delivered to the user
     * @throws SQLException if pending tokens cannot be invalidated or the new token cannot be stored
     */
    public String issueTokenForUser(final int userId, final LocalDateTime expiresAt) throws SQLException {
        tokenDAO.invalidatePendingResetTokensForUser(userId);
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokenDAO.insertResetToken(userId, hashToken(rawToken), expiresAt);
        return rawToken;
    }

    /**
     * Checks whether a raw reset token exists, is unused, and has not expired.
     *
     * @param rawToken raw token supplied by the user
     * @return {@code true} if the token may be used
     * @throws SQLException if token lookup fails
     */
    public boolean isTokenValid(final String rawToken) throws SQLException {
        if (rawToken == null || rawToken.isBlank()) {
            return false;
        }
        AuthTokenDAO.ResetTokenRecord rec = tokenDAO.findResetTokenByHash(hashToken(rawToken.trim()));
        return rec != null && !rec.used() && rec.expiresAt().isAfter(LocalDateTime.now());
    }

    /**
     * Changes an account password and consumes the corresponding single-use reset token.
     *
     * @param rawToken raw token supplied by the user
     * @param newPassword requested password
     * @param confirmPassword confirmation of the requested password
     * @throws IllegalArgumentException if the token is invalid or the password does not meet the
     *         strength and confirmation requirements
     * @throws SQLException if token lookup or password update fails
     */
    public void resetPasswordWithToken(
            final String rawToken, final String newPassword, final String confirmPassword)
            throws SQLException {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("Please enter your password reset token.");
        }
        AuthService.validateStrongPassword(newPassword);
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("New password and confirmation do not match.");
        }

        AuthTokenDAO.ResetTokenRecord rec = tokenDAO.findResetTokenByHash(hashToken(rawToken.trim()));
        if (rec == null) {
            throw new IllegalArgumentException("Invalid or unrecognized reset token.");
        }
        if (rec.used()) {
            throw new IllegalArgumentException("This reset token has already been used.");
        }
        if (!rec.expiresAt().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("This reset token has expired. Please request a new one.");
        }

        String newHash = AuthService.hashPassword(newPassword);
        boolean consumed = tokenDAO.consumeResetTokenAndResetPassword(rec.id(), rec.userId(), newHash);
        if (!consumed) {
            throw new IllegalArgumentException("This reset token could not be verified or was already used.");
        }
    }

    /**
     * Returns the hexadecimal SHA-256 digest used to store a reset token.
     *
     * @param rawToken raw token to hash
     * @return lowercase hexadecimal digest
     * @throws NullPointerException if {@code rawToken} is null
     * @throws IllegalStateException if SHA-256 is unavailable
     */
    public static String hashToken(final String rawToken) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable.", e);
        }
    }

    /**
     * Environment-configured SMTP email delivery service for password recovery.
     * Never hardcodes SMTP credentials or pretends emails were sent when unconfigured.
     */
    public static class EmailService {

        /**
         * SMTP connection and sender settings loaded from application configuration.
         *
         * @param host SMTP server host
         * @param port SMTP server port
         * @param username SMTP authentication username
         * @param password SMTP authentication password
         * @param fromAddress sender email address
         */
        public record EmailConfig(String host, int port, String username, String password, String fromAddress) {
            /**
             * Checks whether all required SMTP settings are present and the port is positive.
             *
             * @return {@code true} when this configuration can be used for delivery
             */
            public boolean isValid() {
                return notBlank(host) && port > 0 && notBlank(username) && notBlank(password) && notBlank(fromAddress);
            }
        }

        /**
         * Describes whether a password recovery message was configured and delivered.
         *
         * @param configured whether SMTP settings were valid
         * @param sent whether delivery succeeded
         * @param message user-facing delivery status
         */
        public record DeliveryResult(boolean configured, boolean sent, String message) {
            /**
             * Creates the result used when email delivery is not configured.
             *
             * @return an unconfigured, unsent delivery result with setup guidance
             */
            public static DeliveryResult notConfigured() {
                return new DeliveryResult(false, false,
                        "Email recovery provider is not configured. Set EQUIPMENTCARE_SMTP_HOST, "
                                + "EQUIPMENTCARE_SMTP_PORT, EQUIPMENTCARE_SMTP_USER, EQUIPMENTCARE_SMTP_PASS, "
                                + "and EQUIPMENTCARE_SMTP_FROM to enable email delivery.");
            }
        }

        /**
         * Loads SMTP settings from system properties and environment variables.
         *
         * @return the resulting configuration, which may be invalid when settings are missing
         */
        public EmailConfig loadConfig() {
            String host = readSetting("EQUIPMENTCARE_SMTP_HOST", "equipmentcare.smtp.host");
            String portRaw = readSetting("EQUIPMENTCARE_SMTP_PORT", "equipmentcare.smtp.port");
            String user = readSetting("EQUIPMENTCARE_SMTP_USER", "equipmentcare.smtp.user");
            String pass = readSetting("EQUIPMENTCARE_SMTP_PASS", "equipmentcare.smtp.pass");
            String from = readSetting("EQUIPMENTCARE_SMTP_FROM", "equipmentcare.smtp.from");

            int port = 587;
            if (notBlank(portRaw)) {
                try {
                    port = Integer.parseInt(portRaw.trim());
                } catch (NumberFormatException ignored) {
                    port = -1;
                }
            }
            return new EmailConfig(host, port, user, pass, from);
        }

        /**
         * Reports whether the currently loaded SMTP configuration is usable.
         *
         * @return {@code true} when all required SMTP settings are present
         */
        public boolean isConfigured() {
            return loadConfig().isValid();
        }

        /**
         * Sends password recovery instructions using the configured SMTP provider.
         *
         * @param toEmail recipient email address
         * @param rawResetToken raw reset token to include in the message
         * @param expiryMinutes token validity duration shown in the message
         * @return the configuration and delivery result; delivery errors are reported in the result
         */
        public DeliveryResult sendPasswordResetEmail(
                final String toEmail, final String rawResetToken, final int expiryMinutes) {
            EmailConfig cfg = loadConfig();
            if (!cfg.isValid()) {
                return DeliveryResult.notConfigured();
            }
            try {
                sendViaStartTlsSmtp(cfg, toEmail, rawResetToken, expiryMinutes);
                return new DeliveryResult(true, true, "Password reset instructions sent.");
            } catch (IOException e) {
                return new DeliveryResult(true, false,
                        "Unable to deliver recovery email through configured SMTP server: " + e.getMessage());
            }
        }

        private void sendViaStartTlsSmtp(
                final EmailConfig cfg, final String toEmail, final String rawToken, final int expiryMinutes)
                throws IOException {
            try (Socket plain = new Socket()) {
                plain.connect(new InetSocketAddress(cfg.host(), cfg.port()), 10_000);
                plain.setSoTimeout(10_000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(plain.getInputStream(), StandardCharsets.US_ASCII));
                BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(plain.getOutputStream(), StandardCharsets.US_ASCII));

                expectCode(reader, "220");
                sendCommand(writer, "EHLO equipmentcare.local");
                expectCode(reader, "250");

                sendCommand(writer, "STARTTLS");
                expectCode(reader, "220");

                SSLSocketFactory sslFactory = (SSLSocketFactory) SSLSocketFactory.getDefault();
                try (SSLSocket tls = (SSLSocket) sslFactory.createSocket(plain, cfg.host(), cfg.port(), true)) {
                    tls.startHandshake();
                    BufferedReader tlsReader = new BufferedReader(new InputStreamReader(tls.getInputStream(), StandardCharsets.UTF_8));
                    BufferedWriter tlsWriter = new BufferedWriter(new OutputStreamWriter(tls.getOutputStream(), StandardCharsets.UTF_8));

                    sendCommand(tlsWriter, "EHLO equipmentcare.local");
                    expectCode(tlsReader, "250");

                    sendCommand(tlsWriter, "AUTH LOGIN");
                    expectCode(tlsReader, "334");
                    sendCommand(tlsWriter, Base64.getEncoder().encodeToString(cfg.username().getBytes(StandardCharsets.UTF_8)));
                    expectCode(tlsReader, "334");
                    sendCommand(tlsWriter, Base64.getEncoder().encodeToString(cfg.password().getBytes(StandardCharsets.UTF_8)));
                    expectCode(tlsReader, "235");

                    sendCommand(tlsWriter, "MAIL FROM:<" + cfg.fromAddress() + ">");
                    expectCode(tlsReader, "250");
                    sendCommand(tlsWriter, "RCPT TO:<" + toEmail + ">");
                    expectCode(tlsReader, "250");
                    sendCommand(tlsWriter, "DATA");
                    expectCode(tlsReader, "354");

                    String body = "From: EquipmentCare <" + cfg.fromAddress() + ">\r\n"
                            + "To: <" + toEmail + ">\r\n"
                            + "Subject: EquipmentCare Password Recovery\r\n"
                            + "Content-Type: text/plain; charset=UTF-8\r\n\r\n"
                            + "A password reset was requested for your EquipmentCare account.\r\n\r\n"
                            + "Your single-use reset token (expires in " + expiryMinutes + " minutes):\r\n"
                            + rawToken + "\r\n\r\n"
                            + "If you did not request this, you can safely ignore this message.\r\n.\r\n";
                    tlsWriter.write(body);
                    tlsWriter.flush();
                    expectCode(tlsReader, "250");

                    sendCommand(tlsWriter, "QUIT");
                }
            }
        }

        private void sendCommand(final BufferedWriter writer, final String command) throws IOException {
            writer.write(command + "\r\n");
            writer.flush();
        }

        private void expectCode(final BufferedReader reader, final String prefix) throws IOException {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.length() >= 4 && line.charAt(3) == '-') {
                    continue;
                }
                if (!line.startsWith(prefix)) {
                    throw new IOException("SMTP error response: " + line);
                }
                return;
            }
            throw new IOException("Unexpected end of SMTP stream.");
        }

        private String readSetting(final String envName, final String propName) {
            String prop = System.getProperty(propName);
            if (notBlank(prop)) {
                return prop.trim();
            }
            String env = System.getenv(envName);
            return notBlank(env) ? env.trim() : "";
        }

        private static boolean notBlank(final String value) {
            return value != null && !value.isBlank();
        }
    }
}
