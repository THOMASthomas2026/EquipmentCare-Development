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

    public record ResetRequestOutcome(boolean emailProviderConfigured, boolean deliveryAttempted,
                                      boolean deliverySucceeded, String uiMessage) {
    }

    public PasswordResetService() {
        this(new UserDAO(), new AuthTokenDAO(), new EmailService());
    }

    public PasswordResetService(UserDAO userDAO, AuthTokenDAO tokenDAO, EmailService emailService) {
        this.userDAO = userDAO;
        this.tokenDAO = tokenDAO;
        this.emailService = emailService;
    }

    /**
     * Initiates password recovery without revealing whether a given email exists in the database.
     */
    public ResetRequestOutcome requestPasswordReset(String email) throws SQLException {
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
     */
    public String issueTokenForUser(int userId, LocalDateTime expiresAt) throws SQLException {
        tokenDAO.invalidatePendingResetTokensForUser(userId);
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokenDAO.insertResetToken(userId, hashToken(rawToken), expiresAt);
        return rawToken;
    }

    public boolean isTokenValid(String rawToken) throws SQLException {
        if (rawToken == null || rawToken.isBlank()) {
            return false;
        }
        AuthTokenDAO.ResetTokenRecord rec = tokenDAO.findResetTokenByHash(hashToken(rawToken.trim()));
        return rec != null && !rec.used() && rec.expiresAt().isAfter(LocalDateTime.now());
    }

    public void resetPasswordWithToken(String rawToken, String newPassword, String confirmPassword)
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

    public static String hashToken(String rawToken) {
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

        public record EmailConfig(String host, int port, String username, String password, String fromAddress) {
            public boolean isValid() {
                return notBlank(host) && port > 0 && notBlank(username) && notBlank(password) && notBlank(fromAddress);
            }
        }

        public record DeliveryResult(boolean configured, boolean sent, String message) {
            public static DeliveryResult notConfigured() {
                return new DeliveryResult(false, false,
                        "Email recovery provider is not configured. Set EQUIPMENTCARE_SMTP_HOST, "
                                + "EQUIPMENTCARE_SMTP_PORT, EQUIPMENTCARE_SMTP_USER, EQUIPMENTCARE_SMTP_PASS, "
                                + "and EQUIPMENTCARE_SMTP_FROM to enable email delivery.");
            }
        }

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

        public boolean isConfigured() {
            return loadConfig().isValid();
        }

        public DeliveryResult sendPasswordResetEmail(String toEmail, String rawResetToken, int expiryMinutes) {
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

        private void sendViaStartTlsSmtp(EmailConfig cfg, String toEmail, String rawToken, int expiryMinutes)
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

        private void sendCommand(BufferedWriter writer, String command) throws IOException {
            writer.write(command + "\r\n");
            writer.flush();
        }

        private void expectCode(BufferedReader reader, String prefix) throws IOException {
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

        private String readSetting(String envName, String propName) {
            String prop = System.getProperty(propName);
            if (notBlank(prop)) {
                return prop.trim();
            }
            String env = System.getenv(envName);
            return notBlank(env) ? env.trim() : "";
        }

        private static boolean notBlank(String value) {
            return value != null && !value.isBlank();
        }
    }
}
