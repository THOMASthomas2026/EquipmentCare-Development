package com.equipmentcare.service;

import com.equipmentcare.database.AuthTokenDAO;
import com.equipmentcare.database.UserDAO;
import com.equipmentcare.model.User;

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
}
