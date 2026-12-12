package com.equipmentcare;

import com.equipmentcare.controller.LoginController;
import com.equipmentcare.database.Database;
import com.equipmentcare.model.Role;
import com.equipmentcare.service.AuthService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.UiHelper;
import com.equipmentcare.util.ThemeManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Entry point and single-stage navigation coordinator for EquipmentCare.
 */
public class MainApp extends Application {

    private static Stage primaryStage;
    private static Scene mainScene;

    @Override
    public void start(Stage stage) {
        primaryStage = stage;

        try {
            Database.initialize();
        } catch (SQLException e) {
            showError("Database Initialization Error",
                    "Could not initialize the SQLite database at:\n"
                            + Database.getDatabasePath().toAbsolutePath() + "\n\n" + e.getMessage());
            return;
        }

        primaryStage.setMinWidth(1000);
        primaryStage.setMinHeight(660);
        try {
            primaryStage.getIcons().setAll(
                    BrandAssets.createWindowIconImage(32),
                    BrandAssets.createWindowIconImage(64)
            );
        } catch (Exception ignored) {
        }

        if (AuthService.tryAutoLoginFromRememberMe()) {
            showDashboard();
        } else {
            showLanding();
        }
        primaryStage.show();
    }

    public static void showLogin() {
        showLogin(null, null);
    }

    /** Displays the public, unauthenticated product overview. */
    public static void showLanding() {
        setRoot("/com/equipmentcare/view/landing.fxml", "EquipmentCare - Equipment Management Platform");
    }

    public static void showLogin(String infoMessage, String prefillIdentifier) {
        Object controller = setRoot("/com/equipmentcare/view/login.fxml", "EquipmentCare - Sign In");
        if (controller instanceof LoginController loginController) {
            if (prefillIdentifier != null && !prefillIdentifier.isBlank()) {
                loginController.prefillIdentifier(prefillIdentifier);
            }
            if (infoMessage != null && !infoMessage.isBlank()) {
                loginController.showInfoBanner(infoMessage);
            }
        }
    }

    public static void showRegister() {
        setRoot("/com/equipmentcare/view/register.fxml", "EquipmentCare - Create Account");
    }

    public static void showForgotPassword() {
        setRoot("/com/equipmentcare/view/forgot_password.fxml", "EquipmentCare - Password Recovery");
    }

    /**
     * Displays the role-appropriate dashboard only if a user session is authenticated.
     */
    public static void showDashboard() {
        if (!AuthService.isAuthenticated()) {
            showError("Access Denied", "Please sign in to access EquipmentCare.");
            showLogin();
            return;
        }
        Role role = AuthService.getCurrentRole();
        switch (role) {
            case ADMIN -> setRoot("/com/equipmentcare/view/dashboard.fxml",
                    "EquipmentCare - Administrator Dashboard");
            case TECHNICIAN -> setRoot("/com/equipmentcare/view/technician_dashboard.fxml",
                    "EquipmentCare - Technician Workspace");
            case STUDENT -> setRoot("/com/equipmentcare/view/student_dashboard.fxml",
                    "EquipmentCare - Student Maintenance Portal");
            default -> {
                showError("Access Denied", "Unsupported user role.");
                logout();
            }
        }
    }

    public static void logout() {
        AuthService.logout();
        showLogin();
    }

    private static Object setRoot(String fxmlPath, String title) {
        if (primaryStage == null) {
            return null;
        }
        try {
            URL fxmlUrl = MainApp.class.getResource(fxmlPath);
            if (fxmlUrl == null) {
                throw new IOException("Resource not found: " + fxmlPath);
            }
            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent root = loader.load();

            if (mainScene == null) {
                mainScene = new Scene(root, 1220, 760);
                URL cssUrl = MainApp.class.getResource("/com/equipmentcare/styles/styles.css");
                if (cssUrl != null) {
                    mainScene.getStylesheets().add(cssUrl.toExternalForm());
                }
                primaryStage.setScene(mainScene);
            } else {
                mainScene.setRoot(root);
            }
            ThemeManager.apply(mainScene);
            primaryStage.setTitle(title);
            return loader.getController();
        } catch (IOException e) {
            showError("Navigation Error",
                    "Failed to load view: " + fxmlPath + "\n\n" + e.getMessage());
            return null;
        }
    }

    /**
     * Builds the vector EquipmentCare emblem icon.
     */
    public static Node createBrandLogo(double size) {
        return BrandAssets.createIconLogo(size);
    }

    public static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        UiHelper.applyDarkTheme(alert);
        alert.showAndWait();
    }

    public static void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        UiHelper.applyDarkTheme(alert);
        alert.showAndWait();
    }

    public static boolean showConfirmation(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        UiHelper.applyDarkTheme(alert);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
