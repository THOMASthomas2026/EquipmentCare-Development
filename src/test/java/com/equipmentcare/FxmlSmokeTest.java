package com.equipmentcare;

import com.equipmentcare.controller.DashboardController;
import com.equipmentcare.controller.LoginController;
import com.equipmentcare.controller.StudentDashboardController;
import com.equipmentcare.controller.TechnicianDashboardController;
import com.equipmentcare.database.Database;
import com.equipmentcare.service.AuthService;
import com.equipmentcare.service.SettingsService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.OrbitalSpacecraft3D;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.net.URL;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        assertNull(errorRef.get(), () -> "FXML/UI error: " + errorRef.get());
    }
}
