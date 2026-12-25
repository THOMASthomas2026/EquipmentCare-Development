package com.equipmentcare.service;

import com.equipmentcare.database.AuthTokenDAO;
import com.equipmentcare.database.Database;
import com.equipmentcare.database.UserDAO;
import com.equipmentcare.model.Models.Role;
import com.equipmentcare.model.Models.User;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * Database-backed authentication, salted PBKDF2 hashing, revocable Remember-Me
 * tokens,
 * and session management service.
 */
public final class AuthService {

    public static final String DEMO_ADMIN_USERNAME = "admin";
    public static final String DEMO_ADMIN_PASSWORD = "admin123";
    public static final String DEMO_TECH_USERNAME = "tech";
    public static final String DEMO_TECH_PASSWORD = "tech123";
    public static final String DEMO_STUDENT_USERNAME = "student";
    public static final String DEMO_STUDENT_PASSWORD = "student123";

    public static final String DEMO_USERNAME = DEMO_ADMIN_USERNAME;
    public static final String DEMO_PASSWORD = DEMO_ADMIN_PASSWORD;

    private static final int LEGACY_PBKDF2_ITERATIONS = 5000;
    private static final int PBKDF2_ITERATIONS = 65536;
    private static final int KEY_LENGTH_BITS = 256;
    private static final String HASH_PREFIX = "pbkdf2$";
    private static final int REMEMBER_DAYS = 14;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final SecureRandom RANDOM = new SecureRandom();

    private static volatile User authenticatedUser;

    private AuthService() {
    }

    public static boolean login(String usernameOrEmail, String password) throws SQLException {
        return login(usernameOrEmail, password, false);
    }

    /**
     * Authenticates a user by username or email against the SQLite {@code users}
     * table.
     * Optionally creates a revocable, expiring Remember-Me token without storing
     * plaintext passwords.
     */
    public static boolean login(String usernameOrEmail, String password, boolean rememberMe) throws SQLException {
        if (usernameOrEmail == null || usernameOrEmail.isBlank()) {
            throw new IllegalArgumentException("Please enter your username or email.");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Please enter your password.");
        }

        UserDAO userDAO = new UserDAO();
        User user = userDAO.findByUsernameOrEmail(usernameOrEmail.trim());
        if (user == null || !verifyPassword(password, user.getPasswordHash())) {
            return false;
        }
        if (!user.isActive()) {
            throw new IllegalArgumentException(
                    "This account is disabled. Please contact an administrator.");
        }

        authenticatedUser = user;
        if (rememberMe) {
            issueRememberMeSession(user.getId());
        } else {
            clearLocalRememberMeFileAndRevoke();
        }
        return true;
    }

    /**
     * Attempts to restore an authenticated session from a non-expired, non-revoked
     * Remember-Me token.
     */
    public static boolean tryAutoLoginFromRememberMe() {
        Path tokenFile = getRememberTokenFilePath();
        if (!Files.isRegularFile(tokenFile)) {
            return false;
        }
        try {
            String content = Files.readString(tokenFile, StandardCharsets.UTF_8).trim();
            if (!content.contains(":")) {
                Files.deleteIfExists(tokenFile);
                return false;
            }
            String[] parts = content.split(":", 2);
            String selector = parts[0];
            String validator = parts[1];

            AuthTokenDAO tokenDAO = new AuthTokenDAO();
            AuthTokenDAO.RememberTokenRecord record = tokenDAO.findRememberTokenBySelector(selector);
            if (record == null || record.revoked() || !record.expiresAt().isAfter(LocalDateTime.now())) {
                Files.deleteIfExists(tokenFile);
                return false;
            }

            byte[] expectedHash = HexFormat.of().parseHex(record.validatorHash());
            byte[] actualHash = sha256Bytes(validator);
            if (!MessageDigest.isEqual(expectedHash, actualHash)) {
                tokenDAO.revokeRememberTokenBySelector(selector);
                Files.deleteIfExists(tokenFile);
                return false;
            }

            User user = new UserDAO().findById(record.userId());
            if (user == null || !user.isActive()) {
                tokenDAO.revokeRememberTokenBySelector(selector);
                Files.deleteIfExists(tokenFile);
                return false;
            }

            authenticatedUser = user;
            return true;
        } catch (Exception e) {
            try {
                Files.deleteIfExists(tokenFile);
            } catch (IOException ignored) {
            }
            return false;
        }
    }

    /**
     * Clears the current authenticated session and revokes any active Remember-Me
     * token.
     */
    public static void logout() {
        authenticatedUser = null;
        clearLocalRememberMeFileAndRevoke();
    }

    public static void refreshCurrentUser() throws SQLException {
        User current = authenticatedUser;
        if (current != null) {
            User reloaded = new UserDAO().findById(current.getId());
            if (reloaded != null && reloaded.isActive()) {
                authenticatedUser = reloaded;
            } else {
                authenticatedUser = null;
            }
        }
    }

    static void setAuthenticatedSession(User user) {
        authenticatedUser = user;
    }

    public static boolean isAuthenticated() {
        return authenticatedUser != null;
    }

    public static User getCurrentUser() {
        return authenticatedUser;
    }

    public static String getCurrentUsername() {
        return authenticatedUser != null ? authenticatedUser.getUsername() : null;
    }

    public static Role getCurrentRole() {
        return authenticatedUser != null ? authenticatedUser.getRole() : null;
    }

    public static void requireAuthenticated() {
        if (!isAuthenticated()) {
            throw new SecurityException("Authentication required before accessing this screen.");
        }
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static void validateStrongPassword(String password) {
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters long.");
        }
        boolean hasUpper = password.chars().anyMatch(Character::isUpperCase);
        boolean hasLower = password.chars().anyMatch(Character::isLowerCase);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasUpper || !hasLower || !hasDigit) {
            throw new IllegalArgumentException(
                    "Password must include at least one uppercase letter, one lowercase letter, and one number.");
        }
    }

    public static String hashPassword(String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] hash = pbkdf2(rawPassword.toCharArray(), salt, PBKDF2_ITERATIONS);
        return HASH_PREFIX + PBKDF2_ITERATIONS + "$"
                + Base64.getEncoder().encodeToString(salt)
                + "$"
                + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean verifyPassword(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null || storedHash.isBlank()) {
            return false;
        }
        try {
            if (storedHash.startsWith(HASH_PREFIX)) {
                String[] parts = storedHash.split("\\$");
                if (parts.length != 4) {
                    return false;
                }
                int iterations = Integer.parseInt(parts[1]);
                byte[] salt = Base64.getDecoder().decode(parts[2]);
                byte[] expected = Base64.getDecoder().decode(parts[3]);
                byte[] actual = pbkdf2(rawPassword.toCharArray(), salt, iterations);
                return MessageDigest.isEqual(expected, actual);
            }
            if (storedHash.contains(":")) {
                String[] parts = storedHash.split(":", 2);
                byte[] salt = Base64.getDecoder().decode(parts[0]);
                byte[] expected = Base64.getDecoder().decode(parts[1]);
                byte[] actual = pbkdf2(rawPassword.toCharArray(), salt, LEGACY_PBKDF2_ITERATIONS);
                return MessageDigest.isEqual(expected, actual);
            }
            return false;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static void issueRememberMeSession(int userId) throws SQLException {
        clearLocalRememberMeFileAndRevoke();

        byte[] selBytes = new byte[12];
        byte[] valBytes = new byte[32];
        RANDOM.nextBytes(selBytes);
        RANDOM.nextBytes(valBytes);
        String selector = HexFormat.of().formatHex(selBytes);
        String validator = Base64.getUrlEncoder().withoutPadding().encodeToString(valBytes);
        String validatorHash = HexFormat.of().formatHex(sha256Bytes(validator));

        new AuthTokenDAO().insertRememberToken(userId, selector, validatorHash,
                LocalDateTime.now().plusDays(REMEMBER_DAYS));

        Path tokenFile = getRememberTokenFilePath();
        try {
            if (tokenFile.getParent() != null) {
                Files.createDirectories(tokenFile.getParent());
            }
            Files.writeString(tokenFile, selector + ":" + validator, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // Non-fatal if local session file cannot be persisted
        }
    }

    private static void clearLocalRememberMeFileAndRevoke() {
        Path tokenFile = getRememberTokenFilePath();
        try {
            if (Files.isRegularFile(tokenFile)) {
                String content = Files.readString(tokenFile, StandardCharsets.UTF_8).trim();
                if (content.contains(":")) {
                    String selector = content.split(":", 2)[0];
                    new AuthTokenDAO().revokeRememberTokenBySelector(selector);
                }
                Files.deleteIfExists(tokenFile);
            }
        } catch (Exception ignored) {
        }
    }

    public static Path getRememberTokenFilePath() {
        Path parent = Database.getDatabasePath().toAbsolutePath().getParent();
        Path base = parent != null ? parent : Path.of(System.getProperty("user.home"), ".equipmentcare");
        return base.resolve("remember-session.dat").normalize();
    }

    private static byte[] sha256Bytes(String raw) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable.", e);
        }
    }

    private static byte[] pbkdf2(char[] password, byte[] salt, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Password hashing algorithm unavailable.", e);
        }
    }
}
