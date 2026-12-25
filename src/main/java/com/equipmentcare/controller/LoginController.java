package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.service.AuthService;
import com.equipmentcare.service.OAuthService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.BrandAssets.OrbitalSpacecraft3D;
import com.equipmentcare.util.UiHelper;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.sql.SQLException;

/**
 * Controller for the centered two-panel EquipmentCare login screen with real direct-browser OAuth support.
 */
public class LoginController {

    @FXML private StackPane logoContainer;
    @FXML private StackPane illustrationContainer;
    @FXML private Label formTitleLabel;
    @FXML private Label formSubtitleLabel;
    @FXML private Label identifierLabel;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private TextField visiblePasswordField;
    @FXML private ToggleButton togglePasswordBtn;
    @FXML private CheckBox rememberMeCheck;
    @FXML private Label infoBanner;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;
    @FXML private HBox oauthDividerBox;
    @FXML private HBox oauthButtonsBox;
    @FXML private Button googleButton;
    @FXML private Button githubButton;
    @FXML private Button emailOptionButton;
    @FXML private Button themeToggleBtn;

    @FXML private VBox oauthNoticeCard;
    @FXML private Label oauthNoticeTitleLabel;
    @FXML private Label oauthNoticeMessageLabel;
    @FXML private Button dismissOauthNoticeBtn;
    @FXML private Hyperlink noticeEmailActionLink;
    @FXML private Hyperlink noticeSetupActionLink;
    @FXML private Hyperlink noticeCancelOAuthLink;

    private final OAuthService oauthService = new OAuthService();
    private boolean emailOnlyMode = false;
    private OAuthService.Provider pendingSetupProvider;

    @FXML
    public void initialize() {
        if (logoContainer != null) {
            logoContainer.getChildren().setAll(
                    BrandAssets.createFullLogo(40, true, "EQUIPMENT MANAGEMENT & MAINTENANCE SYSTEM"));
        }
        if (illustrationContainer != null) {
            illustrationContainer.getChildren().setAll(
                    OrbitalSpacecraft3D.createSpacecraftViewport(610, 395, true, 1.04, true));
        }

        IconSystem.applyToButton(loginButton, IconSystem.Icon.LOG_IN, 16, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(emailOptionButton, IconSystem.Icon.MAIL, 15, IconSystem.COLOR_DEFAULT);

        if (dismissOauthNoticeBtn != null) {
            dismissOauthNoticeBtn.setGraphic(IconSystem.create(IconSystem.Icon.X, 13, IconSystem.COLOR_DEFAULT));
            dismissOauthNoticeBtn.setTooltip(new Tooltip("Dismiss notification"));
        }

        boolean hasGoogle = oauthService.isGoogleConfigured(); // OAuth provider availability
        boolean hasGithub = oauthService.isGithubConfigured();

        if (githubButton != null) {
            githubButton.setGraphic(BrandAssets.createGithubIcon(15));
            githubButton.setGraphicTextGap(8);
            githubButton.setTooltip(new Tooltip(hasGithub
                    ? "Sign in with GitHub in your browser"
                    : "GitHub OAuth requires client configuration. Click for setup details."));
        }
        if (googleButton != null) {
            googleButton.setGraphic(BrandAssets.createGoogleIcon(15));
            googleButton.setGraphicTextGap(8);
            googleButton.setTooltip(new Tooltip(hasGoogle
                    ? "Sign in with Google in your browser"
                    : "Google OAuth requires client configuration. Click for setup details."));
        }

        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        setPasswordVisible(false);
        clearMessages();
        UiHelper.configureThemeToggle(themeToggleBtn, usernameField.getScene());

        usernameField.textProperty().addListener((obs, oldVal, newVal) -> clearError());
        passwordField.textProperty().addListener((obs, oldVal, newVal) -> clearError());

        usernameField.setOnAction(event ->
                (passwordField.isVisible() ? passwordField : visiblePasswordField).requestFocus());
        passwordField.setOnAction(event -> handleLogin());
        visiblePasswordField.setOnAction(event -> handleLogin());
    }

    @FXML
    public void handleToggleTheme() {
        UiHelper.toggleTheme(themeToggleBtn.getScene());
        UiHelper.configureThemeToggle(themeToggleBtn, themeToggleBtn.getScene());
    }

    public void prefillIdentifier(String identifier) {
        if (usernameField != null && identifier != null) {
            usernameField.setText(identifier);
            passwordField.requestFocus();
        }
    }

    public void showInfoBanner(String message) {
        UiHelper.showSuccessBanner(infoBanner, message);
    }

    @FXML
    public void handleTogglePassword() {
        setPasswordVisible(togglePasswordBtn.isSelected());
    }

    @FXML
    public void handleLogin() {
        clearMessages();
        String identifier = usernameField.getText();
        String password = passwordField.getText();
        boolean remember = rememberMeCheck != null && rememberMeCheck.isSelected();

        if (emailOnlyMode && (identifier == null || identifier.isBlank() || !AuthService.isValidEmail(identifier))) {
            showError("Please enter a valid registered email address.");
            usernameField.requestFocus();
            return;
        }

        setBusy(true, "Signing in...");
        try {
            if (AuthService.login(identifier, password, remember)) {
                passwordField.clear();
                MainApp.showDashboard();
            } else {
                showError("Invalid credentials. Check your username/email and password and try again.");
                passwordField.selectAll();
            }
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (SQLException e) {
            showError("Database error. Please verify local storage permissions and try again.");
        } finally {
            setBusy(false, "Sign In");
        }
    }
}
