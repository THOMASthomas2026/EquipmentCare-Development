package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.service.AuthService;
import com.equipmentcare.service.OAuthService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.OrbitalSpacecraft3D;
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
                    BrandAssets.createFullLogo(40, true, "ORBIT CORE • ENGINEERING INTELLIGENCE"));
        }
        if (illustrationContainer != null) {
            illustrationContainer.getChildren().setAll(
                    OrbitalSpacecraft3D.createSpacecraftViewport(610, 395, true, 1.04, true));
        }

        IconSystem.applyToButton(loginButton, IconSystem.Icon.LOG_IN, 16, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(emailOptionButton, IconSystem.Icon.MAIL, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(togglePasswordBtn, IconSystem.Icon.EYE, 14, IconSystem.COLOR_DEFAULT);

        if (dismissOauthNoticeBtn != null) {
            dismissOauthNoticeBtn.setGraphic(IconSystem.create(IconSystem.Icon.X, 13, IconSystem.COLOR_DEFAULT));
            dismissOauthNoticeBtn.setTooltip(new Tooltip("Dismiss notification"));
        }

        boolean hasGoogle = oauthService.isGoogleConfigured();
        boolean hasGithub = oauthService.isGithubConfigured();