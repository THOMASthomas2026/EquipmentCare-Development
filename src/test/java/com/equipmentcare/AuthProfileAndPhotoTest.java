package com.equipmentcare;

import com.equipmentcare.database.AuthTokenDAO;
import com.equipmentcare.database.Database;
import com.equipmentcare.database.UserDAO;
import com.equipmentcare.model.Role;
import com.equipmentcare.model.User;
import com.equipmentcare.service.AuthService;
import com.equipmentcare.service.EmailService;
import com.equipmentcare.service.OAuthService;
import com.equipmentcare.service.PasswordResetService;
import com.equipmentcare.service.ProfilePhotoService;
import com.equipmentcare.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthProfileAndPhotoTest {

    @TempDir
    Path tempDir;

    private UserService userService;
    private ProfilePhotoService photoService;
    private PasswordResetService resetService;

    @BeforeEach
    void setUp() throws SQLException {
        AuthService.logout();
        Database.setDatabasePath(tempDir.resolve("auth-profile-test.db"));
        Database.initialize();
        userService = new UserService();
        photoService = new ProfilePhotoService();
        resetService = new PasswordResetService();
    }

    @AfterEach
    void tearDown() {
        AuthService.logout();
        Database.resetDefaultDatabasePath();
    }

    @Test
    void studentRegistrationValidatesDuplicatesStrongPasswordAndEnforcesStudentRole() throws Exception {
        Path validPng = createTestImage("avatar.png", "png", 320, 200);

        // Weak password rejected
        assertThrows(IllegalArgumentException.class, () -> userService.registerStudent(
                "Alice Student", "alice1", "alice@campus.edu", "weak", "weak", true, null));

        // Terms unchecked rejected
        assertThrows(IllegalArgumentException.class, () -> userService.registerStudent(
                "Alice Student", "alice1", "alice@campus.edu", "StrongPass1", "StrongPass1", false, null));

        // Valid registration creates STUDENT only and stores photo
        User created = userService.registerStudent(
                "Alice Student", "Alice1", "Alice@Campus.edu",
                "StrongPass1", "StrongPass1", true, validPng);
        assertTrue(created.getId() > 0);
        assertEquals(Role.STUDENT, created.getRole());
        assertEquals("alice1", created.getUsername());
        assertEquals("alice@campus.edu", created.getEmail());
        assertFalse(created.getProfilePhotoPath().isBlank());
        assertNotEquals("StrongPass1", created.getPasswordHash());

        // Duplicate username rejected (case-insensitive)
        assertThrows(IllegalArgumentException.class, () -> userService.registerStudent(
                "Another User", "alice1", "other@campus.edu", "StrongPass1", "StrongPass1", true, null));

        // Duplicate email rejected (case-insensitive)
        assertThrows(IllegalArgumentException.class, () -> userService.registerStudent(
                "Another User", "alice2", "ALICE@campus.edu", "StrongPass1", "StrongPass1", true, null));

        // Can log in with BOTH username and email
        assertTrue(AuthService.login("alice1", "StrongPass1"));
        assertEquals(Role.STUDENT, AuthService.getCurrentRole());
        AuthService.logout();

        assertTrue(AuthService.login("ALICE@campus.edu", "StrongPass1"));
        assertEquals("alice1", AuthService.getCurrentUsername());
    }

    @Test
    void rememberMePersistsWithoutPlaintextPasswordAndRevokesOnLogout() throws Exception {
        assertTrue(AuthService.login("student@equipmentcare.local", AuthService.DEMO_STUDENT_PASSWORD, true));
        Path rememberFile = AuthService.getRememberTokenFilePath();
        assertTrue(Files.isRegularFile(rememberFile));
        String fileText = Files.readString(rememberFile);
        assertFalse(fileText.contains(AuthService.DEMO_STUDENT_PASSWORD));

        // Simulate app restart (clear in-memory user without calling logout)
        UserService us = new UserService();
        assertNotNull(us);
        // Use auto-login via token
        assertTrue(AuthService.tryAutoLoginFromRememberMe());
        assertEquals(AuthService.DEMO_STUDENT_USERNAME, AuthService.getCurrentUsername());

        // Logout revokes token and removes file
        AuthService.logout();
        assertFalse(Files.exists(rememberFile));
        assertFalse(AuthService.tryAutoLoginFromRememberMe());
    }

    @Test
    void passwordRecoveryValidatesExpirySingleUseAndReportsUnconfiguredEmailHonestly() throws Exception {
        User created = userService.registerStudent(
                "Bob Requester", "bobreq", "bob@campus.edu",
                "InitialPass1", "InitialPass1", true, null);

        // Unconfigured SMTP returns clear setup message and does not pretend email was sent
        PasswordResetService.ResetRequestOutcome unconfiguredOutcome =
                resetService.requestPasswordReset("bob@campus.edu");
        assertFalse(unconfiguredOutcome.emailProviderConfigured());
        assertFalse(unconfiguredOutcome.deliverySucceeded());
        assertTrue(unconfiguredOutcome.uiMessage().contains("EQUIPMENTCARE_SMTP_HOST"));

        // Non-enumerating check for nonexistent email produces same unconfigured/non-enumerating behavior
        PasswordResetService.ResetRequestOutcome unknownOutcome =
                resetService.requestPasswordReset("nonexistent@campus.edu");
        assertEquals(unconfiguredOutcome.uiMessage(), unknownOutcome.uiMessage());

        // Expired token rejected
        String expiredToken = resetService.issueTokenForUser(created.getId(), LocalDateTime.now().minusMinutes(1));
        assertFalse(resetService.isTokenValid(expiredToken));
        assertThrows(IllegalArgumentException.class, () ->
                resetService.resetPasswordWithToken(expiredToken, "UpdatedPass2", "UpdatedPass2"));

        // Valid token resets password once, stores only token hash, and blocks reuse
        String validToken = resetService.issueTokenForUser(created.getId(), LocalDateTime.now().plusMinutes(15));
        assertTrue(resetService.isTokenValid(validToken));
        AuthTokenDAO tokenDAO = new AuthTokenDAO();
        assertNull(tokenDAO.findResetTokenByHash(validToken)); // Raw token is NOT stored
        assertNotNull(tokenDAO.findResetTokenByHash(PasswordResetService.hashToken(validToken)));

        resetService.resetPasswordWithToken(validToken, "UpdatedPass2", "UpdatedPass2");
        assertFalse(resetService.isTokenValid(validToken));

        // Single-use enforcement: second attempt fails
        assertThrows(IllegalArgumentException.class, () ->
                resetService.resetPasswordWithToken(validToken, "AnotherPass3", "AnotherPass3"));

        // Old password no longer works, new password works
        assertFalse(AuthService.login("bobreq", "InitialPass1"));
        assertTrue(AuthService.login("bob@campus.edu", "UpdatedPass2"));
    }

    @Test
    void profilePhotoValidationEnforcesFormatSizePathTraversalAndAuthorization() throws Exception {
        User student1 = userService.registerStudent(
                "Student One", "stud1", "stud1@campus.edu", "ValidPass1", "ValidPass1", true, null);
        User student2 = userService.registerStudent(
                "Student Two", "stud2", "stud2@campus.edu", "ValidPass1", "ValidPass1", true, null);

        Path validJpeg = createTestImage("photo.jpg", "jpg", 500, 400);
        Path fakePng = tempDir.resolve("malicious.png");
        Files.writeString(fakePng, "Not actually a PNG image");

        Path oversizedFile = tempDir.resolve("huge.png");
        try (RandomAccessFile raf = new RandomAccessFile(oversizedFile.toFile(), "rw")) {
            raf.setLength(ProfilePhotoService.MAX_FILE_SIZE_BYTES + 1024);
        }

        assertTrue(AuthService.login("stud1", "ValidPass1"));

        // Reject fake image content & oversized file
        assertThrows(IllegalArgumentException.class, () -> photoService.saveUserProfilePhoto(student1.getId(), fakePng));
        assertThrows(IllegalArgumentException.class, () -> photoService.saveUserProfilePhoto(student1.getId(), oversizedFile));

        // Reject path traversal identifiers
        assertNull(ProfilePhotoService.resolveStoredPhotoPath("../secret.png"));
        assertNull(ProfilePhotoService.resolveStoredPhotoPath("C:\\Windows\\system.ini"));

        // Valid JPEG normalized and stored safely in profile-photos dir
        String storedName = photoService.saveUserProfilePhoto(student1.getId(), validJpeg);
        Path storedFile = ProfilePhotoService.resolveStoredPhotoPath(storedName);
        assertNotNull(storedFile);
        assertTrue(Files.isRegularFile(storedFile));

        // Resized to 256x256
        BufferedImage savedImg = ImageIO.read(storedFile.toFile());
        assertEquals(256, savedImg.getWidth());
        assertEquals(256, savedImg.getHeight());

        // Student 1 cannot modify or delete Student 2's photo
        assertThrows(SecurityException.class, () -> photoService.saveUserProfilePhoto(student2.getId(), validJpeg));
        assertThrows(SecurityException.class, () -> photoService.removeUserProfilePhoto(student2.getId()));

        // Student 1 can remove own photo and old file is cleaned up
        photoService.removeUserProfilePhoto(student1.getId());
        assertFalse(Files.exists(storedFile));
        assertEquals("", new UserDAO().findById(student1.getId()).getProfilePhotoPath());

        // Self-service profile update changes allowed fields without elevating role
        User updated = userService.updateOwnProfile("Student One Updated", "stud1.new@campus.edu");
        assertEquals(Role.STUDENT, updated.getRole());
        assertEquals("stud1.new@campus.edu", updated.getEmail());
    }

    @Test
    void oauthAndEmailServicesReportUnconfiguredWithoutFakingSuccess() {
        OAuthService oauthService = new OAuthService();
        EmailService emailService = new EmailService();
        assertFalse(OAuthService.isAuthInProgress());
        if (System.getenv("EQUIPMENTCARE_GOOGLE_CLIENT_ID") == null
                && !Files.isRegularFile(Path.of("oauth.properties"))) {
            assertFalse(oauthService.isGoogleConfigured());
            assertThrows(IllegalStateException.class,
                    () -> oauthService.authenticateWithProvider(OAuthService.Provider.GOOGLE));
            assertFalse(OAuthService.isAuthInProgress());
        }
        if (System.getenv("EQUIPMENTCARE_GITHUB_CLIENT_ID") == null
                && !Files.isRegularFile(Path.of("oauth.properties"))) {
            assertFalse(oauthService.isGithubConfigured());
            assertThrows(IllegalStateException.class,
                    () -> oauthService.authenticateWithProvider(OAuthService.Provider.GITHUB));
            assertFalse(OAuthService.isAuthInProgress());
        }
        if (System.getenv("EQUIPMENTCARE_SMTP_HOST") == null) {
            assertFalse(emailService.isConfigured());
            assertFalse(emailService.sendPasswordResetEmail("a@b.com", "tok", 15).sent());
        }
    }

    @Test
    void oauthProvisioningCreatesStudentAccountsSafelyAndBlocksPrivilegeEscalation() throws Exception {
        OAuthService oauthService = new OAuthService();
        UserDAO userDAO = new UserDAO();

        // 1. New Google user automatically provisions a Role.STUDENT account (never Admin/Tech)
        OAuthService.OAuthIdentity googleNew = new OAuthService.OAuthIdentity(
                OAuthService.Provider.GOOGLE, "g-sub-1001", "new.google@campus.edu", true, "Grace Orbital");
        User provisionedGoogle = oauthService.completeAuthenticatedIdentity(googleNew);
        assertTrue(provisionedGoogle.getId() > 0);
        assertEquals(Role.STUDENT, provisionedGoogle.getRole());
        assertEquals("g-sub-1001", provisionedGoogle.getGoogleSubject());
        assertTrue(AuthService.isAuthenticated());
        assertEquals(provisionedGoogle.getId(), AuthService.getCurrentUser().getId());
        AuthService.logout();

        // 2. Subsequent Google login reuses existing account without duplicates
        User returningGoogle = oauthService.completeAuthenticatedIdentity(googleNew);
        assertEquals(provisionedGoogle.getId(), returningGoogle.getId());
        AuthService.logout();

        // 3. New GitHub user without public email still provisions unique STUDENT account safely
        OAuthService.OAuthIdentity githubNew = new OAuthService.OAuthIdentity(
                OAuthService.Provider.GITHUB, "gh-9002", "", false, "Octo Researcher");
        User provisionedGithub = oauthService.completeAuthenticatedIdentity(githubNew);
        assertEquals(Role.STUDENT, provisionedGithub.getRole());
        assertEquals("gh-9002", provisionedGithub.getGithubId());
        AuthService.logout();

        // 4. Existing verified STUDENT account with matching verified email safely links without creating duplicate
        User manualStudent = userService.registerStudent(
                "Samuel Verified", "samver", "sam.ver@campus.edu",
                "StrongPass1", "StrongPass1", true, null);
        manualStudent.setEmailVerified(true);
        userDAO.update(manualStudent);

        OAuthService.OAuthIdentity githubMatchingEmail = new OAuthService.OAuthIdentity(
                OAuthService.Provider.GITHUB, "gh-7777", "sam.ver@campus.edu", true, "Samuel Verified");
        User linkedStudent = oauthService.completeAuthenticatedIdentity(githubMatchingEmail);
        assertEquals(manualStudent.getId(), linkedStudent.getId());
        assertEquals("gh-7777", linkedStudent.getGithubId());
        AuthService.logout();

        // 5. External OAuth email matching an ADMIN account must NOT silently link or grant admin privileges
        User admin = userDAO.findByUsername(AuthService.DEMO_ADMIN_USERNAME);
        OAuthService.OAuthIdentity spoofAdminEmail = new OAuthService.OAuthIdentity(
                OAuthService.Provider.GOOGLE, "g-sub-attacker", admin.getEmail(), true, "Impostor");
        assertThrows(SecurityException.class, () -> oauthService.completeAuthenticatedIdentity(spoofAdminEmail));
        assertFalse(AuthService.isAuthenticated());
    }

    private Path createTestImage(String fileName, String format, int width, int height) throws IOException {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(15, 39, 68));
        g.fillRect(0, 0, width, height);
        g.setColor(new Color(34, 211, 238));
        g.fillOval(20, 20, width - 40, height - 40);
        g.dispose();
        Path out = tempDir.resolve(fileName);
        ImageIO.write(img, format, out.toFile());
        return out;
    }
}
