package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.Models.User;
import com.equipmentcare.service.ProfilePhotoService;
import com.equipmentcare.service.UserService;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.UiHelper;
import com.equipmentcare.util.BrandAssets.OrbitalSpacecraft3D;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Locale;

/**
 * Controller for self-service Student account registration.
 */
public class RegisterController {

    @FXML private HBox authCard;

    @FXML private StackPane logoContainer;
    @FXML private StackPane illustrationContainer;
    @FXML private StackPane avatarPreviewContainer;
    @FXML private Label photoStatusLabel;
    @FXML private TextField fullNameField;
    @FXML private TextField usernameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField visiblePasswordField;
    @FXML private ToggleButton togglePasswordBtn;
    @FXML private PasswordField confirmPasswordField;
    @FXML private TextField visibleConfirmPasswordField;
    @FXML private ToggleButton toggleConfirmPasswordBtn;
    @FXML private CheckBox termsCheck;
    @FXML private Label feedbackBanner;
    @FXML private Button registerButton;
    @FXML private Button themeToggleBtn;
    @FXML private Button choosePhotoBtn;
    @FXML private Hyperlink backToLoginLink;

    private final UserService userService = new UserService();
    private final ProfilePhotoService photoService = new ProfilePhotoService();
    private Path selectedPhotoPath;

    @FXML
    public void initialize() {
        if (authCard != null) {
            Rectangle cardClip = new Rectangle();
            cardClip.setArcWidth(40.0);
            cardClip.setArcHeight(40.0);
            cardClip.widthProperty().bind(authCard.widthProperty());
            cardClip.heightProperty().bind(authCard.heightProperty());
            authCard.setClip(cardClip);
        }
        if (logoContainer != null) {
            VBox referenceLogo = new VBox(10);
            referenceLogo.setAlignment(Pos.CENTER);
            StackPane emblem = new StackPane();
            Label gear = new Label();
            gear.setGraphic(IconSystem.create(IconSystem.Icon.SETTINGS, 108, IconSystem.COLOR_PRIMARY));
            Label wrench = new Label();
            wrench.setGraphic(IconSystem.create(IconSystem.Icon.WRENCH, 56, IconSystem.COLOR_PRIMARY));
            wrench.setTranslateY(3);
            emblem.getChildren().setAll(gear, wrench);
            emblem.getStyleClass().add("login-reference-emblem");
            Label equipment = new Label("EQUIPMENT");
            equipment.getStyleClass().add("login-wordmark-equipment");
            equipment.setMinWidth(Region.USE_PREF_SIZE);
            Label care = new Label("CARE");
            care.getStyleClass().add("login-wordmark-care");
            care.setMinWidth(Region.USE_PREF_SIZE);
            Region leftRule = new Region();
            Region rightRule = new Region();
            leftRule.getStyleClass().add("login-wordmark-rule");
            rightRule.getStyleClass().add("login-wordmark-rule");
            HBox wordmark = new HBox(12, leftRule, equipment, care, rightRule);
            wordmark.setAlignment(Pos.CENTER);
            wordmark.setMinWidth(Region.USE_PREF_SIZE);
            wordmark.getStyleClass().add("login-wordmark");
            Label system = new Label("INDUSTRIAL MANAGEMENT SYSTEM");
            system.getStyleClass().add("login-system-pill");
            Label tagline = new Label("Smart Equipment. Reliable Operations.");
            tagline.getStyleClass().add("login-reference-tagline");
            referenceLogo.getChildren().setAll(emblem, wordmark, system, tagline);
            logoContainer.getChildren().setAll(referenceLogo);
        }
        if (illustrationContainer != null) {
            illustrationContainer.getChildren().setAll(
                    OrbitalSpacecraft3D.createSpacecraftViewport(480, 280, true, 0.92, true));
        }
        IconSystem.applyToButton(choosePhotoBtn, IconSystem.Icon.IMAGE, 14, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(togglePasswordBtn, IconSystem.Icon.EYE, 10, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(toggleConfirmPasswordBtn, IconSystem.Icon.EYE, 10, IconSystem.COLOR_DEFAULT);
        togglePasswordBtn.setText("");
        toggleConfirmPasswordBtn.setText("");
        IconSystem.applyToButton(registerButton, IconSystem.Icon.USER_PLUS, 16, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToLabel(backToLoginLink, IconSystem.Icon.ARROW_LEFT, 14, IconSystem.COLOR_SOFT_BLUE);

        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        visibleConfirmPasswordField.textProperty().bindBidirectional(confirmPasswordField.textProperty());
        setPasswordVisible(false);
        setConfirmPasswordVisible(false);
        UiHelper.configureThemeToggle(themeToggleBtn, usernameField.getScene());
        UiHelper.clearBanner(feedbackBanner);
        renderAvatarPreview();

        fullNameField.textProperty().addListener((obs, o, n) -> {
            if (selectedPhotoPath == null) {
                renderAvatarPreview();
            }
        });
    }

    @FXML
    public void handleToggleTheme() {
        UiHelper.toggleTheme(themeToggleBtn.getScene());
        UiHelper.configureThemeToggle(themeToggleBtn, themeToggleBtn.getScene());
    }

    @FXML
    public void handleTogglePassword() {
        setPasswordVisible(togglePasswordBtn.isSelected());
    }

    @FXML
    public void handleToggleConfirmPassword() {
        setConfirmPasswordVisible(toggleConfirmPasswordBtn.isSelected());
    }

    @FXML
    public void handleChoosePhoto() {
        UiHelper.clearBanner(feedbackBanner);
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Profile Photo (PNG or JPEG, max 5 MB)");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images (*.png, *.jpg, *.jpeg)", "*.png", "*.jpg", "*.jpeg"));

        File chosen = chooser.showOpenDialog(
                avatarPreviewContainer.getScene() != null ? avatarPreviewContainer.getScene().getWindow() : null);
        if (chosen == null) {
            return;
        }
        Path candidate = chosen.toPath();
        try {
            photoService.validateAndLoadImage(candidate);
            selectedPhotoPath = candidate;
            photoStatusLabel.setText(chosen.getName());
            renderAvatarPreview();
        } catch (IllegalArgumentException | IOException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        }
    }

    @FXML
    public void handleRemovePhoto() {
        selectedPhotoPath = null;
        photoStatusLabel.setText("Default avatar");
        renderAvatarPreview();
    }

    @FXML
    public void handleRegister() {
        UiHelper.clearBanner(feedbackBanner);
        registerButton.setDisable(true);
        try {
            User created = userService.registerStudent(
                    fullNameField.getText(),
                    usernameField.getText(),
                    emailField.getText(),
                    passwordField.getText(),
                    confirmPasswordField.getText(),
                    termsCheck.isSelected(),
                    selectedPhotoPath
            );
            MainApp.showLogin(
                    "Student account '" + created.getUsername() + "' created successfully. Please sign in.",
                    created.getUsername()
            );
        } catch (IllegalArgumentException | IOException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, registrationDatabaseMessage(e));
        } finally {
            registerButton.setDisable(false);
        }
    }

    @FXML
    public void handleBackToLogin() {
        MainApp.showLogin();
    }

    private void renderAvatarPreview() {
        if (selectedPhotoPath != null) {
            try {
                Image img = new Image(selectedPhotoPath.toUri().toString(), 90, 90, true, true, false);
                if (!img.isError()) {
                    ImageView iv = new ImageView(img);
                    iv.setFitWidth(42);
                    iv.setFitHeight(42);
                    iv.setPreserveRatio(false);
                    iv.setClip(new Circle(21, 21, 21));
                    avatarPreviewContainer.getChildren().setAll(iv, createAvatarRing());
                    return;
                }
            } catch (Exception ignored) {
            }
        }
        avatarPreviewContainer.getChildren().setAll(createDefaultAvatar());
    }

    private StackPane createDefaultAvatar() {
        Circle avatar = new Circle(21.0, Color.web("#0B4F2C"));
        avatar.setStroke(Color.web("#22C55E"));
        avatar.setStrokeWidth(2.0);
        Label initials = new Label("EC");
        initials.setTextFill(Color.WHITE);
        initials.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15.0));
        return new StackPane(avatar, initials);
    }

    private Circle createAvatarRing() {
        Circle ring = new Circle(21.0, Color.TRANSPARENT);
        ring.setStroke(Color.web("#22C55E"));
        ring.setStrokeWidth(2.5);
        return ring;
    }

    private void setPasswordVisible(boolean visible) {
        visiblePasswordField.setVisible(visible);
        visiblePasswordField.setManaged(visible);
        passwordField.setVisible(!visible);
        passwordField.setManaged(!visible);
        IconSystem.applyToButton(
                togglePasswordBtn,
                visible ? IconSystem.Icon.EYE_OFF : IconSystem.Icon.EYE,
                10,
                IconSystem.COLOR_DEFAULT
        );
        togglePasswordBtn.setText("");
        togglePasswordBtn.setAccessibleText(visible ? "Hide password" : "Show password");
    }

    private void setConfirmPasswordVisible(boolean visible) {
        visibleConfirmPasswordField.setVisible(visible);
        visibleConfirmPasswordField.setManaged(visible);
        confirmPasswordField.setVisible(!visible);
        confirmPasswordField.setManaged(!visible);
        IconSystem.applyToButton(
                toggleConfirmPasswordBtn,
                visible ? IconSystem.Icon.EYE_OFF : IconSystem.Icon.EYE,
                10,
                IconSystem.COLOR_DEFAULT
        );
        toggleConfirmPasswordBtn.setText("");
        toggleConfirmPasswordBtn.setAccessibleText(visible ? "Hide password" : "Show password");
    }

    /** Converts a late database uniqueness failure into a message the registrant can act on. */
    private String registrationDatabaseMessage(SQLException exception) {
        String detail = exception.getMessage() == null
                ? "" : exception.getMessage().toLowerCase(Locale.ROOT);
        if (detail.contains("users.username") || detail.contains("username")) {
            return "That username is already taken. Please choose another username.";
        }
        if (detail.contains("users.email") || detail.contains("email")) {
            return "That email address is already registered. Please use another email address.";
        }
        return "Could not complete registration right now. Please check your details and try again.";
    }
}
