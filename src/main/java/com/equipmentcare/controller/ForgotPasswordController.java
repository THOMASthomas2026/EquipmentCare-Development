package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.service.PasswordResetService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.UiHelper;
import com.equipmentcare.util.ThemeManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;

import java.sql.SQLException;

/**
 * Controller for email-based password recovery using single-use, hashed, time-limited reset tokens.
 */
public class ForgotPasswordController {

    @FXML private StackPane logoContainer;
    @FXML private TextField emailField;
    @FXML private TextField tokenField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label feedbackBanner;
    @FXML private Button sendTokenButton;
    @FXML private Button resetPasswordButton;
    @FXML private Button themeToggleBtn;
    @FXML private Hyperlink backToLoginLink;

    private final PasswordResetService resetService = new PasswordResetService();

    @FXML
    public void initialize() {
        if (logoContainer != null) {
            logoContainer.getChildren().setAll(BrandAssets.createFullLogo(40, true));
        }
        IconSystem.applyToButton(sendTokenButton, IconSystem.Icon.MAIL, 15, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(resetPasswordButton, IconSystem.Icon.KEY, 15, IconSystem.COLOR_ON_SUCCESS);
        IconSystem.applyToLabel(backToLoginLink, IconSystem.Icon.ARROW_LEFT, 14, IconSystem.COLOR_SOFT_BLUE);
        ThemeManager.configureToggle(themeToggleBtn, emailField.getScene());
        UiHelper.clearBanner(feedbackBanner);
    }

    @FXML
    public void handleToggleTheme() {
        ThemeManager.toggle(themeToggleBtn.getScene());
        ThemeManager.configureToggle(themeToggleBtn, themeToggleBtn.getScene());
    }

    @FXML
    public void handleRequestReset() {
        UiHelper.clearBanner(feedbackBanner);
        sendTokenButton.setDisable(true);
        try {
            PasswordResetService.ResetRequestOutcome outcome =
                    resetService.requestPasswordReset(emailField.getText());
            if (!outcome.emailProviderConfigured() || !outcome.deliverySucceeded()) {
                UiHelper.showErrorBanner(feedbackBanner, outcome.uiMessage());
            } else {
                UiHelper.showSuccessBanner(feedbackBanner, outcome.uiMessage());
            }
        } catch (IllegalArgumentException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        } finally {
            sendTokenButton.setDisable(false);
        }
    }

    @FXML
    public void handleConfirmReset() {
        UiHelper.clearBanner(feedbackBanner);
        resetPasswordButton.setDisable(true);
        try {
            resetService.resetPasswordWithToken(
                    tokenField.getText(),
                    newPasswordField.getText(),
                    confirmPasswordField.getText()
            );
            MainApp.showLogin("Your password has been reset. Please sign in with your new password.", null);
        } catch (IllegalArgumentException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        } finally {
            resetPasswordButton.setDisable(false);
        }
    }

    @FXML
    public void handleBackToLogin() {
        MainApp.showLogin();
    }
}
