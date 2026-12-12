package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.service.AuthService;
import com.equipmentcare.service.OAuthService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.OrbitalSpacecraft3D;
import com.equipmentcare.util.UiHelper;
import com.equipmentcare.util.ThemeManager;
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
        ThemeManager.configureToggle(themeToggleBtn, usernameField.getScene());

        usernameField.textProperty().addListener((obs, oldVal, newVal) -> clearError());
        passwordField.textProperty().addListener((obs, oldVal, newVal) -> clearError());

        usernameField.setOnAction(event ->
                (passwordField.isVisible() ? passwordField : visiblePasswordField).requestFocus());
        passwordField.setOnAction(event -> handleLogin());
        visiblePasswordField.setOnAction(event -> handleLogin());
    }

    @FXML
    public void handleToggleTheme() {
        ThemeManager.toggle(themeToggleBtn.getScene());
        ThemeManager.configureToggle(themeToggleBtn, themeToggleBtn.getScene());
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

    @FXML
    public void handleContinueWithEmail() {
        clearMessages();
        emailOnlyMode = !emailOnlyMode;
        if (emailOnlyMode) {
            formTitleLabel.setText("Sign In with Email");
            formSubtitleLabel.setText("Enter your registered institutional email address and password");
            identifierLabel.setText("Email Address");
            usernameField.setPromptText("you@institution.edu");
            emailOptionButton.setText("Use Username or Email");
        } else {
            formTitleLabel.setText("Welcome Back");
            formSubtitleLabel.setText("Sign in to your EquipmentCare workspace using your registered credentials.");
            identifierLabel.setText("Username or Email");
            usernameField.setPromptText("Enter username or email");
            emailOptionButton.setText("Continue with Email");
        }
        usernameField.requestFocus();
    }

    @FXML
    public void handleContinueWithGithub() {
        clearMessages();
        if (OAuthService.isAuthInProgress()) {
            showOAuthWaitingNotice(OAuthService.Provider.GITHUB);
            return;
        }
        if (!oauthService.isGithubConfigured()) {
            showOAuthUnavailableNotice(OAuthService.Provider.GITHUB,
                    "GitHub OAuth Setup Required",
                    "Configure EQUIPMENTCARE_GITHUB_CLIENT_ID & SECRET (or oauth.properties) to enable direct GitHub browser sign-in.");
            return;
        }
        runOAuthSignIn(OAuthService.Provider.GITHUB);
    }

    @FXML
    public void handleContinueWithGoogle() {
        clearMessages();
        if (OAuthService.isAuthInProgress()) {
            showOAuthWaitingNotice(OAuthService.Provider.GOOGLE);
            return;
        }
        if (!oauthService.isGoogleConfigured()) {
            showOAuthUnavailableNotice(OAuthService.Provider.GOOGLE,
                    "Google OAuth Setup Required",
                    "Configure EQUIPMENTCARE_GOOGLE_CLIENT_ID (or oauth.properties) to enable direct Google browser sign-in.");
            return;
        }
        runOAuthSignIn(OAuthService.Provider.GOOGLE);
    }

    @FXML
    public void handleDismissOauthNotice() {
        if (oauthNoticeCard != null) {
            oauthNoticeCard.setVisible(false);
            oauthNoticeCard.setManaged(false);
        }
        pendingSetupProvider = null;
    }

    @FXML
    public void handleUseEmailFromNotice() {
        handleDismissOauthNotice();
        if (!emailOnlyMode) {
            handleContinueWithEmail();
        } else {
            usernameField.requestFocus();
        }
    }

    @FXML
    public void handleOpenOAuthSetupGuide() {
        if (pendingSetupProvider == OAuthService.Provider.GOOGLE) {
            MainApp.showInfo("Google OAuth Setup Requirements", oauthService.getGoogleConfigurationHint());
        } else {
            MainApp.showInfo("GitHub OAuth Setup Requirements", oauthService.getGithubConfigurationHint());
        }
    }

    @FXML
    public void handleCancelOAuthFlow() {
        OAuthService.cancelActiveAuth();
        handleDismissOauthNotice();
        setBusy(false, "Sign In");
    }

    @FXML
    public void handleForgotPassword() {
        MainApp.showForgotPassword();
    }

    @FXML
    public void handleCreateAccount() {
        MainApp.showRegister();
    }

    private void runOAuthSignIn(OAuthService.Provider provider) {
        setBusy(true, "Waiting for " + provider.getDisplayName() + "...");
        showOAuthWaitingNotice(provider);

        Thread worker = new Thread(() -> {
            try {
                oauthService.authenticateWithProvider(provider);
                Platform.runLater(() -> {
                    setBusy(false, "Sign In");
                    handleDismissOauthNotice();
                    MainApp.showDashboard();
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    setBusy(false, "Sign In");
                    handleDismissOauthNotice();
                    showError(e.getMessage());
                });
            }
        }, "oauth-signin-" + provider.name().toLowerCase());
        worker.setDaemon(true);
        worker.start();
    }

    private void showOAuthUnavailableNotice(OAuthService.Provider provider, String title, String message) {
        if (oauthNoticeCard == null) {
            return;
        }
        pendingSetupProvider = provider;
        IconSystem.applyToLabel(oauthNoticeTitleLabel, IconSystem.Icon.ALERT_CIRCLE, 14, IconSystem.COLOR_CYAN);
        oauthNoticeTitleLabel.setText(title);
        oauthNoticeMessageLabel.setText(message);
        setNoticeLinks(true, true, false);
        oauthNoticeCard.setVisible(true);
        oauthNoticeCard.setManaged(true);
        UiHelper.playSubtleEntrance(oauthNoticeCard);
    }

    private void showOAuthWaitingNotice(OAuthService.Provider provider) {
        if (oauthNoticeCard == null) {
            return;
        }
        pendingSetupProvider = provider;
        IconSystem.applyToLabel(oauthNoticeTitleLabel, IconSystem.Icon.CLOCK, 14, IconSystem.COLOR_SOFT_BLUE);
        oauthNoticeTitleLabel.setText("Waiting for " + provider.getDisplayName());
        oauthNoticeMessageLabel.setText("Finish signing in using your default web browser. EquipmentCare will sign you in automatically once approved.");
        setNoticeLinks(false, false, true);
        oauthNoticeCard.setVisible(true);
        oauthNoticeCard.setManaged(true);
    }

    private void setNoticeLinks(boolean showEmail, boolean showSetup, boolean showCancel) {
        if (noticeEmailActionLink != null) {
            noticeEmailActionLink.setVisible(showEmail);
            noticeEmailActionLink.setManaged(showEmail);
        }
        if (noticeSetupActionLink != null) {
            noticeSetupActionLink.setVisible(showSetup);
            noticeSetupActionLink.setManaged(showSetup);
        }
        if (noticeCancelOAuthLink != null) {
            noticeCancelOAuthLink.setVisible(showCancel);
            noticeCancelOAuthLink.setManaged(showCancel);
        }
    }

    private void setBusy(boolean busy, String primaryButtonText) {
        if (loginButton != null) {
            loginButton.setDisable(busy);
            loginButton.setText(primaryButtonText);
        }
        if (googleButton != null) {
            googleButton.setDisable(busy);
        }
        if (githubButton != null) {
            githubButton.setDisable(busy);
        }
        if (emailOptionButton != null) {
            emailOptionButton.setDisable(busy);
        }
    }

    private void setPasswordVisible(boolean visible) {
        int caretPosition = visiblePasswordField.isVisible()
                ? visiblePasswordField.getCaretPosition()
                : passwordField.getCaretPosition();
        visiblePasswordField.setVisible(visible);
        visiblePasswordField.setManaged(visible);
        passwordField.setVisible(!visible);
        passwordField.setManaged(!visible);
        TextField activeField = visible ? visiblePasswordField : passwordField;
        activeField.requestFocus();
        activeField.positionCaret(Math.min(caretPosition, activeField.getText().length()));
        togglePasswordBtn.setGraphic(IconSystem.create(
                visible ? IconSystem.Icon.EYE_OFF : IconSystem.Icon.EYE,
                16,
                IconSystem.COLOR_DEFAULT));
        togglePasswordBtn.setTooltip(new Tooltip(visible ? "Hide password" : "Show password"));
        togglePasswordBtn.setAccessibleText(visible ? "Hide password" : "Show password");
        togglePasswordBtn.setText("");
    }

    private void showError(String message) {
        errorLabel.setText(message == null ? "An unexpected authentication error occurred." : message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void clearError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    private void clearMessages() {
        clearError();
        UiHelper.clearBanner(infoBanner);
        handleDismissOauthNotice();
    }
}
