package com.equipmentcare;

import com.equipmentcare.controller.DashboardController;
import com.equipmentcare.controller.LoginController;
import com.equipmentcare.controller.StudentDashboardController;
import com.equipmentcare.controller.TechnicianDashboardController;
import com.equipmentcare.database.AuthTokenDAO;
import com.equipmentcare.database.Database;
import com.equipmentcare.database.MaintenanceDAO;
import com.equipmentcare.database.UserDAO;
import com.equipmentcare.model.Models.Equipment;
import com.equipmentcare.model.Models.MaintenanceRecord;
import com.equipmentcare.model.Models.MaintenanceRequest;
import com.equipmentcare.model.Models.PreventiveMaintenanceLog;
import com.equipmentcare.model.Models.Role;
import com.equipmentcare.model.Models.Technician;
import com.equipmentcare.model.Models.User;
import com.equipmentcare.service.AuthService;
import com.equipmentcare.service.PasswordResetService.EmailService;
import com.equipmentcare.service.EquipmentService;
import com.equipmentcare.service.MaintenanceService;
import com.equipmentcare.service.OAuthService;
import com.equipmentcare.service.PasswordResetService;
import com.equipmentcare.service.PreventiveMaintenanceService;
import com.equipmentcare.service.ProfilePhotoService;
import com.equipmentcare.service.SettingsService;
import com.equipmentcare.service.TechnicianService;
import com.equipmentcare.service.UserService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.BrandAssets.OrbitalSpacecraft3D;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.VBox;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Consolidated from AuthProfileAndPhotoTest.java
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

        // Full names must be human-readable and cannot contain digits or symbols outside name punctuation.
        assertThrows(IllegalArgumentException.class, () -> userService.registerStudent(
                "Alice 123", "alice2", "alice2@campus.edu", "StrongPass1", "StrongPass1", true, null));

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
    void oauthIdentityWithoutProviderIsRejected() {
        OAuthService oauthService = new OAuthService();
        OAuthService.OAuthIdentity identity =
                new OAuthService.OAuthIdentity(null, "provider-id", "", false, "Unknown User");

        assertThrows(SecurityException.class, () -> oauthService.completeAuthenticatedIdentity(identity));
    }

    @Test
    void oauthEmailNormalizationDoesNotDependOnDefaultLocale() throws Exception {
        Locale previousLocale = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            OAuthService.OAuthIdentity identity = new OAuthService.OAuthIdentity(
                    OAuthService.Provider.GOOGLE, "locale-normalization-user",
                    "Iris.I@example.com", true, "Iris");

            User created = new OAuthService().completeAuthenticatedIdentity(identity);

            assertEquals("iris.i@example.com", created.getEmail());
        } finally {
            Locale.setDefault(previousLocale);
        }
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

// Consolidated from AuthServiceTest.java
class AuthServiceTest {

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() throws SQLException {
        AuthService.logout();
        Database.setDatabasePath(tempDir.resolve("auth-test.db"));
        Database.initialize();
    }

    @AfterEach
    void tearDown() {
        AuthService.logout();
        Database.resetDefaultDatabasePath();
    }

    @Test
    void emptyUsernameOrPasswordThrowsValidationError() {
        assertThrows(IllegalArgumentException.class, () -> AuthService.login("", "admin123"));
        assertThrows(IllegalArgumentException.class, () -> AuthService.login("   ", "admin123"));
        assertThrows(IllegalArgumentException.class, () -> AuthService.login("admin", ""));
        assertThrows(IllegalArgumentException.class, () -> AuthService.login("admin", "   "));
        assertFalse(AuthService.isAuthenticated());
    }

    @Test
    void invalidCredentialsAreRejected() throws SQLException {
        assertFalse(AuthService.login("admin", "wrongpass"));
        assertFalse(AuthService.login("unknownuser", "admin123"));
        assertFalse(AuthService.isAuthenticated());
        assertNull(AuthService.getCurrentUser());
        assertThrows(SecurityException.class, AuthService::requireAuthenticated);
    }

    @Test
    void allThreeDemoRolesAuthenticateWithExpectedProfiles() throws SQLException {
        // Admin
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        assertEquals(Role.ADMIN, AuthService.getCurrentRole());
        AuthService.logout();

        // Technician linked to technician record
        assertTrue(AuthService.login(AuthService.DEMO_TECH_USERNAME, AuthService.DEMO_TECH_PASSWORD));
        assertEquals(Role.TECHNICIAN, AuthService.getCurrentRole());
        assertNotNull(AuthService.getCurrentUser().getTechnicianId());
        AuthService.logout();

        // Student
        assertTrue(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, AuthService.DEMO_STUDENT_PASSWORD));
        assertEquals(Role.STUDENT, AuthService.getCurrentRole());
        AuthService.logout();
    }

    @Test
    void disabledAccountCannotLogIn() throws SQLException {
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        UserService userService = new UserService();
        User created = userService.createUser(
                "Inactive Student", "inactive_stu", "pass1234",
                Role.STUDENT, User.STATUS_DISABLED, null
        );
        assertEquals(User.STATUS_DISABLED, created.getStatus());
        AuthService.logout();

        assertThrows(IllegalArgumentException.class,
                () -> AuthService.login("inactive_stu", "pass1234"));
        assertFalse(AuthService.isAuthenticated());
    }

    @Test
    void logoutClearsSessionAndReloginWorks() throws SQLException {
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        assertTrue(AuthService.isAuthenticated());

        AuthService.logout();
        assertFalse(AuthService.isAuthenticated());
        assertNull(AuthService.getCurrentUser());

        assertTrue(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, AuthService.DEMO_STUDENT_PASSWORD));
        assertEquals(Role.STUDENT, AuthService.getCurrentRole());
    }
}

// Consolidated from EquipmentServiceTest.java
class EquipmentServiceTest {

    @TempDir
    Path tempDir;

    private Path testDbPath;
    private EquipmentService equipmentService;

    @BeforeEach
    void setUp() throws SQLException {
        AuthService.logout();
        testDbPath = tempDir.resolve("test-equipment.db");
        Database.setDatabasePath(testDbPath);
        Database.initialize();
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        equipmentService = new EquipmentService();
    }

    @AfterEach
    void tearDown() {
        AuthService.logout();
        Database.resetDefaultDatabasePath();
    }

    @Test
    void databaseFileIsCreatedAutomatically() {
        assertTrue(Files.exists(testDbPath));
    }

    @Test
    void addSearchUpdateDeleteEquipmentPersistsInSqlite() throws SQLException {
        Equipment added = equipmentService.addEquipment(new Equipment(
                "Oscilloscope Tektronix",
                "Laboratory",
                "SN-TEK-101",
                "Electronics Lab 2",
                LocalDate.of(2024, 5, 10),
                "Excellent",
                "Operational"
        ));

        assertTrue(added.getId() > 0);
        assertEquals(1, equipmentService.getTotalEquipmentCount());

        List<Equipment> byName = equipmentService.searchEquipment("tektronix");
        assertEquals(1, byName.size());
        List<Equipment> bySerial = equipmentService.searchEquipment("TEK-101");
        assertEquals(1, bySerial.size());

        added.setLocation("Physics Lab 1");
        added.setStatus("Under Maintenance");
        assertTrue(equipmentService.updateEquipment(added));

        EquipmentService freshService = new EquipmentService();
        Equipment fetched = freshService.getAllEquipment().getFirst();
        assertEquals("Physics Lab 1", fetched.getLocation());
        assertEquals("Under Maintenance", fetched.getStatus());

        assertTrue(freshService.deleteEquipment(fetched.getId()));
        assertEquals(0, freshService.getTotalEquipmentCount());
        assertFalse(freshService.deleteEquipment(fetched.getId()));
    }

    @Test
    void rejectsDuplicateSerialNumberAndInvalidInputs() throws SQLException {
        equipmentService.addEquipment(new Equipment(
                "Projector Epson",
                "Audio / Visual",
                "EPS-999",
                "Lecture Hall A",
                LocalDate.of(2023, 2, 1),
                "Good",
                "Operational"
        ));

        Equipment duplicateSerial = new Equipment(
                "Another Projector",
                "Audio / Visual",
                "eps-999",
                "Lecture Hall B",
                LocalDate.of(2024, 1, 1),
                "Good",
                "Operational"
        );
        assertThrows(IllegalArgumentException.class, () -> equipmentService.addEquipment(duplicateSerial));

        Equipment futureDate = new Equipment(
                "Future Microscope",
                "Laboratory",
                "MIC-2099",
                "Bio Lab",
                LocalDate.now().plusDays(5),
                "Good",
                "Operational"
        );
        assertThrows(IllegalArgumentException.class, () -> equipmentService.addEquipment(futureDate));

        Equipment blankName = new Equipment(
                "   ",
                "Laboratory",
                "MIC-100",
                "Bio Lab",
                null,
                "Good",
                "Operational"
        );
        assertThrows(IllegalArgumentException.class, () -> equipmentService.addEquipment(blankName));
    }
}

// Consolidated from FxmlSmokeTest.java
class FxmlSmokeTest {

    @TempDir
    Path tempDir;

    @BeforeAll
    static void initJavaFxToolkit() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException alreadyStarted) {
            latch.countDown();
        }
        assertTrue(latch.await(10, TimeUnit.SECONDS), "JavaFX toolkit failed to start");
    }

    @BeforeEach
    void setUp() throws SQLException {
        AuthService.logout();
        Database.setDatabasePath(tempDir.resolve("smoke-test.db"));
        Database.initialize();
    }

    @AfterEach
    void tearDown() {
        AuthService.logout();
        Database.resetDefaultDatabasePath();
    }

    @Test
    void allRoleDashboardsAndAuthorizationGuardsWorkInJavaFx() throws Exception {
        AtomicReference<Throwable> errorRef = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);

        Platform.runLater(() -> {
            try {
                // 1. Login, Register, and Forgot Password views + Show/Hide password + validation
                FXMLLoader loginLoader = new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/login.fxml"));
                Parent loginRoot = loginLoader.load();
                LoginController loginController = loginLoader.getController();
                assertNotNull(loginController);

                Parent registerRoot = new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/register.fxml")).load();
                assertNotNull(registerRoot);

                Parent forgotRoot = new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/forgot_password.fxml")).load();
                assertNotNull(forgotRoot);

                Scene scene = new Scene(loginRoot, 1220, 760);
                URL cssUrl = getClass().getResource("/com/equipmentcare/styles/styles.css");
                assertNotNull(cssUrl);
                scene.getStylesheets().add(cssUrl.toExternalForm());
                loginRoot.applyCss();
                loginRoot.layout();

                TextField usernameField = (TextField) loginRoot.lookup("#usernameField");
                PasswordField passwordField = (PasswordField) loginRoot.lookup("#passwordField");
                TextField visiblePasswordField = (TextField) loginRoot.lookup("#visiblePasswordField");
                ToggleButton toggleBtn = (ToggleButton) loginRoot.lookup("#togglePasswordBtn");
                Button githubButton = (Button) loginRoot.lookup("#githubButton");
                Button googleButton = (Button) loginRoot.lookup("#googleButton");
                Button emailOptionButton = (Button) loginRoot.lookup("#emailOptionButton");
                VBox oauthNoticeCard = (VBox) loginRoot.lookup("#oauthNoticeCard");
                Label errorLabel = (Label) loginRoot.lookup("#errorLabel");

                assertNotNull(githubButton);
                assertTrue(githubButton.isVisible());
                assertNotNull(googleButton);
                assertTrue(googleButton.isVisible());
                assertNotNull(emailOptionButton);
                assertTrue(emailOptionButton.isVisible());
                assertNotNull(oauthNoticeCard);
                assertFalse(oauthNoticeCard.isVisible(), "OAuth error/notice must not appear before interaction");

                // Verify Orbit Core emblem + Stage icon + Deep Space 3D spacecraft construct cleanly
                assertNotNull(BrandAssets.createIconLogo(40));
                assertNotNull(BrandAssets.createWindowIconImage(32));
                Node space3d = OrbitalSpacecraft3D.createSpacecraftViewport(635, 420, true, 1.04, true);
                assertNotNull(space3d);

                // Verify GitHub & Google unconfigured notice is contextual, non-layout-breaking, and dismissible
                loginController.handleContinueWithGithub();
                assertTrue(oauthNoticeCard.isVisible());
                assertFalse(errorLabel.isVisible());
                loginController.handleDismissOauthNotice();
                assertFalse(oauthNoticeCard.isVisible());

                loginController.handleContinueWithGoogle();
                assertTrue(oauthNoticeCard.isVisible());
                loginController.handleUseEmailFromNotice();
                assertFalse(oauthNoticeCard.isVisible());
                assertEquals("Email Address", ((Label) loginRoot.lookup("#identifierLabel")).getText());
                loginController.handleContinueWithEmail();
                assertEquals("Username or Email", ((Label) loginRoot.lookup("#identifierLabel")).getText());

                // Verify restored centered contained two-panel login composition
                assertNotNull(loginRoot.lookup(".login-shell"));
                assertNotNull(loginRoot.lookup(".login-brand-panel"));
                assertNotNull(loginRoot.lookup(".login-form-panel"));
                assertNull(loginRoot.lookup("#floatingOverlayPane"));

                loginController.handleLogin();
                assertTrue(errorLabel.isVisible());

                passwordField.setText("secret123");
                toggleBtn.setSelected(true);
                loginController.handleTogglePassword();
                assertTrue(visiblePasswordField.isVisible());
                assertEquals("secret123", visiblePasswordField.getText());
                toggleBtn.setSelected(false);
                loginController.handleTogglePassword();

                // 2. Unauthenticated dashboard load blocked
                assertThrows(Exception.class, () -> new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/dashboard.fxml")).load());

                // 3. Admin login + all Admin screens
                usernameField.setText(AuthService.DEMO_ADMIN_USERNAME);
                passwordField.setText(AuthService.DEMO_ADMIN_PASSWORD);
                loginController.handleLogin();
                assertTrue(AuthService.isAuthenticated());

                FXMLLoader adminLoader = new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/dashboard.fxml"));
                Parent adminRoot = adminLoader.load();
                DashboardController adminController = adminLoader.getController();
                scene.setRoot(adminRoot);
                adminController.showEquipment();
                adminController.showMaintenance();
                adminController.showPreventive();
                adminController.showTechnicians();
                adminController.showUsers();
                adminController.showReports();
                adminController.showSettings();
                assertFalse(new SettingsService().isReducedMotionEnabled());
                adminController.showProfile();
                assertNull(scene.lookup("#providersTitleLabel"));
                assertNull(scene.lookup("#googleLinkButton"));
                assertNull(scene.lookup("#githubLinkButton"));
                adminController.showDashboard();
                AuthService.logout();

                // 4. Technician login + Technician workspace (Admin screen blocked)
                assertTrue(AuthService.login(AuthService.DEMO_TECH_USERNAME, AuthService.DEMO_TECH_PASSWORD));
                assertThrows(Exception.class, () -> new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/dashboard.fxml")).load());
                FXMLLoader techLoader = new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/technician_dashboard.fxml"));
                Parent techRoot = techLoader.load();
                TechnicianDashboardController techController = techLoader.getController();
                scene.setRoot(techRoot);
                techController.showTasks();
                techController.showEquipment();
                techController.showPreventive();
                techController.showHistory();
                techController.showProfile();
                assertNull(scene.lookup("#providersTitleLabel"));
                assertNull(scene.lookup("#googleLinkButton"));
                assertNull(scene.lookup("#githubLinkButton"));
                techController.showOverview();
                AuthService.logout();

                // 5. Student login + Student portal (Admin & Technician screens blocked)
                assertTrue(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, AuthService.DEMO_STUDENT_PASSWORD));
                assertThrows(Exception.class, () -> new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/dashboard.fxml")).load());
                assertThrows(Exception.class, () -> new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/technician_dashboard.fxml")).load());
                FXMLLoader studentLoader = new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/student_dashboard.fxml"));
                Parent studentRoot = studentLoader.load();
                StudentDashboardController studentController = studentLoader.getController();
                scene.setRoot(studentRoot);
                studentController.showEquipment();
                studentController.showSubmitRequest();
                studentController.showMyRequests();
                studentController.showProfile();
                assertNull(scene.lookup("#providersTitleLabel"));
                assertNull(scene.lookup("#googleLinkButton"));
                assertNull(scene.lookup("#githubLinkButton"));
                studentController.showOverview();

                AuthService.logout();
                assertFalse(AuthService.isAuthenticated());
            } catch (Throwable t) {
                errorRef.set(t);
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(15, TimeUnit.SECONDS), "JavaFX FXMLLoader smoke test timed out");
        if (errorRef.get() != null) {
            throw new AssertionError("FXML/UI error", errorRef.get());
        }
    }
}

// Consolidated from MaintenanceAndTechnicianServiceTest.java
class MaintenanceAndTechnicianServiceTest {

    @TempDir
    Path tempDir;

    private EquipmentService equipmentService;
    private TechnicianService technicianService;
    private MaintenanceService maintenanceService;

    @BeforeEach
    void setUp() throws SQLException {
        AuthService.logout();
        Database.setDatabasePath(tempDir.resolve("test-maintenance.db"));
        Database.initialize();
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        equipmentService = new EquipmentService();
        technicianService = new TechnicianService();
        maintenanceService = new MaintenanceService();
    }

    @AfterEach
    void tearDown() {
        AuthService.logout();
        Database.resetDefaultDatabasePath();
    }

    @Test
    void maintenanceWorkflowTechnicianAssignmentAndSafeDelete() throws SQLException {
        Equipment eq = equipmentService.addEquipment(new Equipment(
                "Centrifuge X2",
                "Laboratory",
                "CEN-402",
                "Chem Lab 1",
                LocalDate.of(2024, 3, 15),
                "Fair",
                "Under Maintenance"
        ));

        Technician tech = technicianService.addTechnician(new Technician(
                "Grace Wanjiku",
                "Lab Instruments",
                "+254 700 123 456",
                "Available"
        ));

        MaintenanceRequest req = maintenanceService.createRequest(new MaintenanceRequest(
                eq.getId(),
                "Rotor makes loud vibration above 3000 RPM",
                "High",
                LocalDate.now(),
                null,
                "Pending"
        ));
        assertTrue(req.getId() > 0);
        assertEquals(1, maintenanceService.getRequestCountByStatus("Pending"));

        req.setTechnicianId(tech.getId());
        assertTrue(maintenanceService.updateRequest(req));
        MaintenanceRequest fetched = maintenanceService.getRequestsByStatus("Assigned").getFirst();
        assertEquals("Assigned", fetched.getStatus());
        assertEquals("Grace Wanjiku", fetched.getTechnicianName());

        assertThrows(IllegalArgumentException.class, () -> technicianService.deleteTechnician(tech.getId()));

        fetched.setStatus("Resolved");
        assertTrue(maintenanceService.updateRequest(fetched));
        MaintenanceRecord record = maintenanceService.addRepairRecord(new MaintenanceRecord(
                fetched.getId(),
                tech.getId(),
                "Replaced worn rotor bearing and balanced shaft",
                LocalDate.now(),
                45.50
        ));
        assertTrue(record.getId() > 0);

        List<MaintenanceRecord> records = maintenanceService.getRecordsForRequest(fetched.getId());
        assertEquals(1, records.size());
        assertEquals(45.50, records.getFirst().getCost());

        assertTrue(technicianService.deleteTechnician(tech.getId()));
        MaintenanceRequest afterTechDelete = maintenanceService.getRequestsByStatus("Resolved").getFirst();
        assertNull(afterTechDelete.getTechnicianId());
        assertEquals("Unassigned", afterTechDelete.getTechnicianName());
    }

    @Test
    void validatesTechnicianAndMaintenanceRules() {
        Technician badPhone = new Technician("John Doe", "IT", "123", "Available");
        assertThrows(IllegalArgumentException.class, () -> technicianService.addTechnician(badPhone));

        MaintenanceRequest assignedWithoutTech = new MaintenanceRequest(
                1, "Broken screen", "Medium", LocalDate.now(), null, "Assigned"
        );
        assertThrows(IllegalArgumentException.class, () -> maintenanceService.createRequest(assignedWithoutTech));
    }
}

// Consolidated from PreventiveSettingsAndWorkflowTest.java
class PreventiveSettingsAndWorkflowTest {

    @TempDir
    Path tempDir;

    private EquipmentService equipmentService;
    private TechnicianService technicianService;
    private MaintenanceService maintenanceService;
    private PreventiveMaintenanceService pmService;
    private UserService userService;
    private SettingsService settingsService;

    @BeforeEach
    void setUp() throws SQLException {
        AuthService.logout();
        Database.setDatabasePath(tempDir.resolve("workflow-test.db"));
        Database.initialize();
        equipmentService = new EquipmentService();
        technicianService = new TechnicianService();
        maintenanceService = new MaintenanceService();
        pmService = new PreventiveMaintenanceService();
        userService = new UserService();
        settingsService = new SettingsService();
    }

    @AfterEach
    void tearDown() {
        AuthService.logout();
        Database.resetDefaultDatabasePath();
    }

    @Test
    void preventiveMaintenanceScheduleAndTransactionalCompletionUpdatesEquipment() throws SQLException {
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));

        Equipment eq = new Equipment(
                "Autoclave Sterilizer", "Laboratory", "AUTO-77",
                "Microbiology Lab", LocalDate.of(2023, 4, 1), "Good", "Operational"
        );
        eq.setManufacturer("Tuttnauer");
        eq.setModel("3870EA");
        eq.setAssignedDepartment("Biology");
        eq.setMaintenanceIntervalDays(90);
        eq.setLastMaintenanceDate(LocalDate.now().minusDays(100));
        eq.setNextMaintenanceDate(LocalDate.now().minusDays(10));
        equipmentService.addEquipment(eq);

        assertEquals(1, pmService.getOverdueEquipmentMaintenance().size());

        User techUser = userService.getAllUsers().stream()
                .filter(u -> AuthService.DEMO_TECH_USERNAME.equals(u.getUsername()))
                .findFirst()
                .orElseThrow();

        PreventiveMaintenanceLog log = new PreventiveMaintenanceLog();
        log.setEquipmentId(eq.getId());
        log.setTechnicianId(techUser.getTechnicianId());
        log.setScheduledDate(LocalDate.now());
        log.setSummary("Pressure valve & gasket inspection");
        pmService.schedulePreventiveMaintenance(log);
        assertTrue(log.getId() > 0);
        AuthService.logout();

        // Technician completes their assigned preventive maintenance
        assertTrue(AuthService.login(AuthService.DEMO_TECH_USERNAME, AuthService.DEMO_TECH_PASSWORD));
        LocalDate completedDate = LocalDate.now();
        pmService.markPreventiveCompleted(
                log.getId(), eq.getId(), null,
                "Pressure valve calibrated and gasket replaced", "Passed 121C cycle", 35.0, completedDate
        );

        Equipment refreshed = equipmentService.findEquipmentById(eq.getId());
        assertEquals(completedDate, refreshed.getLastMaintenanceDate());
        assertEquals(completedDate.plusDays(90), refreshed.getNextMaintenanceDate());
        assertFalse(refreshed.isPreventiveOverdue());
    }

    @Test
    void studentCancellationAdminRejectionAndOverdueAnalyticsWorkEndToEnd() throws SQLException {
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        Equipment eq = equipmentService.addEquipment(new Equipment(
                "Epson EB-X51 Projector", "Audio / Visual", "PRJ-51",
                "Room 101", LocalDate.of(2024, 1, 15), "Fair", "Operational"
        ));
        AuthService.logout();

        // Student submits two requests
        assertTrue(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, AuthService.DEMO_STUDENT_PASSWORD));
        MaintenanceRequest r1 = new MaintenanceRequest(
                eq.getId(), "Lamp flickering after 10 minutes", "High", LocalDate.now(), null, "Pending");
        r1.setFaultTitle("Lamp Flickering");
        r1 = maintenanceService.createRequest(r1);

        MaintenanceRequest r2 = new MaintenanceRequest(
                eq.getId(), "Remote control batteries dead", "Low", LocalDate.now(), null, "Pending");
        r2.setFaultTitle("Remote Dead");
        r2 = maintenanceService.createRequest(r2);

        // Student can cancel Pending request r2
        assertTrue(maintenanceService.cancelMyRequest(r2.getId(), "Replaced batteries myself"));
        assertEquals("Cancelled", maintenanceService.getRequestById(r2.getId()).getStatus());
        AuthService.logout();

        // Admin assigns r1 (backdate request date via admin update to simulate an overdue task)
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        Technician tech = technicianService.getAllTechnicians().getFirst();
        MaintenanceRequest r1Admin = maintenanceService.getRequestById(r1.getId());
        r1Admin.setRequestDate(LocalDate.now().minusDays(10));
        r1Admin.setDueDate(LocalDate.now().minusDays(1));
        r1Admin.setTechnicianId(tech.getId());
        r1Admin.setPriority("Critical");
        assertTrue(maintenanceService.updateRequest(r1Admin));
        MaintenanceRequest assigned = maintenanceService.getRequestById(r1.getId());
        assertEquals("Assigned", assigned.getStatus());
        assertNotNull(assigned.getAssignedDate());
        assertEquals(1, maintenanceService.getOverdueRequests(7).size());

        List<MaintenanceDAO.EquipmentBreakdownStat> breakdowns = maintenanceService.getEquipmentBreakdownStats(5);
        assertEquals(1, breakdowns.size());
        assertEquals(2, breakdowns.getFirst().totalRequests());
        AuthService.logout();

        // Student can no longer cancel r1 once Assigned
        assertTrue(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, AuthService.DEMO_STUDENT_PASSWORD));
        int r1Id = r1.getId();
        assertThrows(IllegalArgumentException.class, () -> maintenanceService.cancelMyRequest(r1Id, "Too late"));
        AuthService.logout();

        // Technician records diagnostic repair and resolves r1
        assertTrue(AuthService.login(AuthService.DEMO_TECH_USERNAME, AuthService.DEMO_TECH_PASSWORD));
        assertTrue(maintenanceService.updateMyAssignedRequestStatus(r1Id, "In Progress", "Diagnosing lamp ballast"));
        assertTrue(maintenanceService.updateMyAssignedRequestStatus(r1Id, "Resolved", "Replaced projector lamp"));
        MaintenanceRecord rec = new MaintenanceRecord(r1Id, null, "Installed new ELPLP97 lamp", LocalDate.now(), 85.0);
        rec.setInspectionFindings("Lamp hours exceeded 4000h");
        rec.setFaultDiagnosis("End-of-life lamp bulb");
        rec.setPartsUsed("ELPLP97 Lamp Module");
        rec.setRequesterNotes("Ready for lecture hall use.");
        maintenanceService.addRepairRecord(rec);
        AuthService.logout();

        // Admin rejects another request
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        MaintenanceRequest r3 = maintenanceService.createRequest(new MaintenanceRequest(
                eq.getId(), "Duplicate report", "Low", LocalDate.now(), null, "Pending"));
        assertTrue(maintenanceService.rejectRequest(r3.getId(), "Duplicate of #" + r1Id));
        assertEquals("Rejected", maintenanceService.getRequestById(r3.getId()).getStatus());
    }

    @Test
    void settingsMultiFilterSearchPasswordResetAndLegacyHashCompatibilityWork() throws Exception {
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));

        settingsService.saveSettings("Engineering Faculty", 5, 4, 60, "IT & Computing, Laboratory");
        assertEquals("Engineering Faculty", settingsService.getInstitutionName());
        assertEquals(5, settingsService.getOverdueDaysThreshold());
        assertEquals(2, settingsService.getEquipmentCategories().size());

        Equipment eq = new Equipment(
                "Fluke 87V Multimeter", "Laboratory", "FLK-87V",
                "Electronics Lab", LocalDate.of(2024, 2, 1), "Excellent", "Operational"
        );
        eq.setManufacturer("Fluke");
        eq.setModel("87V");
        equipmentService.addEquipment(eq);

        assertEquals(1, equipmentService.searchEquipmentFiltered("fluke", "Laboratory", "Operational", "Excellent", null).size());
        assertEquals(0, equipmentService.searchEquipmentFiltered("fluke", "IT & Computing", "Operational", "All", null).size());

        // Admin resets student password
        User student = userService.searchUsers("student", Role.STUDENT, User.STATUS_ACTIVE).getFirst();
        assertTrue(userService.resetPassword(student.getId(), "newpass99"));
        AuthService.logout();

        assertFalse(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, AuthService.DEMO_STUDENT_PASSWORD));
        assertTrue(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, "newpass99"));
        AuthService.logout();

        // Legacy 5000-iteration salt:hash verification remains compatible
        byte[] salt = new byte[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16};
        PBEKeySpec spec = new PBEKeySpec("legacyPass".toCharArray(), salt, 5000, 256);
        byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        String legacyEncoded = Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
        assertTrue(AuthService.verifyPassword("legacyPass", legacyEncoded));
        assertFalse(AuthService.verifyPassword("wrong", legacyEncoded));
    }
}

// Consolidated from RbacAndMigrationTest.java
class RbacAndMigrationTest {

    @TempDir
    Path tempDir;

    private EquipmentService equipmentService;
    private TechnicianService technicianService;
    private MaintenanceService maintenanceService;
    private UserService userService;

    @BeforeEach
    void setUp() throws SQLException {
        AuthService.logout();
        Database.setDatabasePath(tempDir.resolve("rbac-test.db"));
        Database.initialize();
        equipmentService = new EquipmentService();
        technicianService = new TechnicianService();
        maintenanceService = new MaintenanceService();
        userService = new UserService();
    }

    @AfterEach
    void tearDown() {
        AuthService.logout();
        Database.resetDefaultDatabasePath();
    }

    @Test
    void studentPermissionsAreStrictlyScoped() throws SQLException {
        // Admin creates equipment and a second student account
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        Equipment eq = equipmentService.addEquipment(new Equipment(
                "Router Cisco 2900", "IT & Computing", "CSC-2900",
                "Network Closet", LocalDate.of(2024, 1, 10), "Good", "Operational"));
        userService.createUser("Other Student", "student2", "pass1234", Role.STUDENT, User.STATUS_ACTIVE, null);
        AuthService.logout();

        // Student 1 submits a request
        assertTrue(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, AuthService.DEMO_STUDENT_PASSWORD));
        assertEquals(1, equipmentService.getAllEquipment().size());

        MaintenanceRequest s1Req = maintenanceService.createRequest(new MaintenanceRequest(
                eq.getId(), "No link lights on port 4", "Medium", LocalDate.now(), null, "Pending"));
        assertEquals(1, maintenanceService.getRequestsForCurrentUser("All").size());

        // Student cannot modify equipment, manage users/technicians, assign technicians, or change status
        assertThrows(SecurityException.class, () -> equipmentService.addEquipment(new Equipment(
                "Unauthorized PC", "IT", "PC-1", "Lab", null, "Good", "Operational")));
        assertThrows(SecurityException.class, () -> equipmentService.deleteEquipment(eq.getId()));
        assertThrows(SecurityException.class, () -> technicianService.getAllTechnicians());
        assertThrows(SecurityException.class, () -> userService.getAllUsers());
        assertThrows(SecurityException.class, () -> maintenanceService.getAllRequests());
        assertThrows(SecurityException.class, () -> maintenanceService.createRequest(new MaintenanceRequest(
                eq.getId(), "Trying to assign", "High", LocalDate.now(), 1, "Assigned")));
        s1Req.setStatus("Resolved");
        assertThrows(SecurityException.class, () -> maintenanceService.updateRequest(s1Req));
        AuthService.logout();

        // Student 2 cannot see Student 1's requests
        assertTrue(AuthService.login("student2", "pass1234"));
        assertEquals(0, maintenanceService.getRequestsForCurrentUser("All").size());
        assertThrows(SecurityException.class, () -> maintenanceService.getRequestById(s1Req.getId()));
    }

    @Test
    void technicianPermissionsAreScopedToOwnAssignedTasks() throws SQLException {
        // Admin creates equipment, a second technician + user, and two assigned requests
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        Equipment eq = equipmentService.addEquipment(new Equipment(
                "3D Printer Prusa", "Workshop / Tools", "PRS-880",
                "Maker Lab", LocalDate.of(2024, 6, 1), "Good", "Under Maintenance"));

        User demoTechUser = userService.getAllUsers().stream()
                .filter(u -> AuthService.DEMO_TECH_USERNAME.equals(u.getUsername()))
                .findFirst()
                .orElseThrow();

        Technician otherTech = technicianService.addTechnician(new Technician(
                "Other Tech", "Mechanical", "+254 711 999 000", "Available"));
        userService.createUser("Other Tech", "tech2", "pass1234", Role.TECHNICIAN, User.STATUS_ACTIVE, otherTech.getId());

        MaintenanceRequest reqForDemoTech = maintenanceService.createRequest(new MaintenanceRequest(
                eq.getId(), "Extruder nozzle jammed", "High", LocalDate.now(), demoTechUser.getTechnicianId(), "Assigned"));
        MaintenanceRequest reqForOtherTech = maintenanceService.createRequest(new MaintenanceRequest(
                eq.getId(), "Bed leveling sensor loose", "Low", LocalDate.now(), otherTech.getId(), "Assigned"));
        AuthService.logout();

        // Demo technician logs in
        assertTrue(AuthService.login(AuthService.DEMO_TECH_USERNAME, AuthService.DEMO_TECH_PASSWORD));

        List<MaintenanceRequest> myTasks = maintenanceService.getRequestsForCurrentUser("All");
        assertEquals(1, myTasks.size());
        assertEquals(reqForDemoTech.getId(), myTasks.getFirst().getId());

        // Can update own assigned task and log repair work
        assertTrue(maintenanceService.updateMyAssignedRequestStatus(reqForDemoTech.getId(), "In Progress"));
        assertTrue(maintenanceService.updateMyAssignedRequestStatus(reqForDemoTech.getId(), "Resolved"));
        MaintenanceRecord logged = maintenanceService.addRepairRecord(new MaintenanceRecord(
                reqForDemoTech.getId(), null, "Cleared nozzle and recalibrated", LocalDate.now(), 15.0));
        assertTrue(logged.getId() > 0);
        assertEquals(1, maintenanceService.getMyRepairRecords().size());

        // Cannot view or modify another technician's task
        assertThrows(SecurityException.class, () -> maintenanceService.getRequestById(reqForOtherTech.getId()));
        assertThrows(SecurityException.class,
                () -> maintenanceService.updateMyAssignedRequestStatus(reqForOtherTech.getId(), "Resolved"));
        assertThrows(SecurityException.class, () -> maintenanceService.addRepairRecord(new MaintenanceRecord(
                reqForOtherTech.getId(), null, "Unauthorized note", LocalDate.now(), 0.0)));

        // Cannot perform admin-only operations
        assertThrows(SecurityException.class, () -> equipmentService.deleteEquipment(eq.getId()));
        assertThrows(SecurityException.class, () -> equipmentService.addEquipment(new Equipment(
                "New Item", "IT", "NEW-1", "Lab", null, "Good", "Operational")));
        assertThrows(SecurityException.class, () -> technicianService.deleteTechnician(otherTech.getId()));
        assertThrows(SecurityException.class, () -> userService.getAllUsers());
    }

    @Test
    void databaseMigrationPreservesPreRbacData() throws SQLException {
        Path legacyDb = tempDir.resolve("legacy.db");
        String jdbcUrl = "jdbc:sqlite:" + legacyDb.toAbsolutePath();

        // Simulate pre-RBAC database without users table or submitted_by_user_id column
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE equipment (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        serial_number TEXT NOT NULL UNIQUE,
                        location TEXT NOT NULL,
                        purchase_date TEXT,
                        condition TEXT NOT NULL,
                        status TEXT NOT NULL
                    );
                    """);
            stmt.execute("""
                    CREATE TABLE technicians (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        full_name TEXT NOT NULL,
                        specialization TEXT NOT NULL,
                        phone_number TEXT NOT NULL,
                        availability_status TEXT NOT NULL
                    );
                    """);
            stmt.execute("""
                    CREATE TABLE maintenance_requests (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        equipment_id INTEGER NOT NULL,
                        problem_description TEXT NOT NULL,
                        priority TEXT NOT NULL,
                        request_date TEXT NOT NULL,
                        technician_id INTEGER,
                        status TEXT NOT NULL
                    );
                    """);
            stmt.execute("""
                    CREATE TABLE maintenance_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        request_id INTEGER NOT NULL,
                        technician_id INTEGER,
                        action_taken TEXT NOT NULL,
                        completion_date TEXT NOT NULL,
                        cost REAL NOT NULL DEFAULT 0.0
                    );
                    """);
            stmt.execute("""
                    INSERT INTO equipment (name, category, serial_number, location, purchase_date, condition, status)
                    VALUES ('Legacy Microscope', 'Laboratory', 'LEG-001', 'Bio Lab', '2022-09-01', 'Good', 'Operational');
                    """);
            stmt.execute("""
                    INSERT INTO maintenance_requests (equipment_id, problem_description, priority, request_date, technician_id, status)
                    VALUES (1, 'Bulb burnt out', 'Medium', '2025-02-01', NULL, 'Pending');
                    """);
        }

        Database.setDatabasePath(legacyDb);
        Database.initialize();

        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        assertEquals(1, equipmentService.getTotalEquipmentCount());
        assertEquals("Legacy Microscope", equipmentService.getAllEquipment().getFirst().getName());
        assertEquals(1, maintenanceService.getAllRequests().size());
        assertEquals("Bulb burnt out", maintenanceService.getAllRequests().getFirst().getProblemDescription());
    }
}

