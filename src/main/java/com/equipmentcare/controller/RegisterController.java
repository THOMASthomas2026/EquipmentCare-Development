package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.User;
import com.equipmentcare.service.ProfilePhotoService;
import com.equipmentcare.service.UserService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.UiHelper;
import com.equipmentcare.util.ThemeManager;
import javafx.fxml.FXML;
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
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;

/**
 * Controller for self-service Student account registration.
 */
public class RegisterController {

    @FXML private StackPane logoContainer;
    @FXML private StackPane avatarPreviewContainer;
    @FXML private Label photoStatusLabel;
    @FXML private TextField fullNameField;
    @FXML private TextField usernameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField visiblePasswordField;
    @FXML private ToggleButton togglePasswordBtn;
    @FXML private PasswordField confirmPasswordField;
    @FXML private CheckBox termsCheck;
    @FXML private Label feedbackBanner;
    @FXML private Button registerButton;
    @FXML private Button themeToggleBtn;
    @FXML private Button choosePhotoBtn;
    @FXML private Button removePhotoBtn;
    @FXML private Hyperlink backToLoginLink;

    private final UserService userService = new UserService();
    private final ProfilePhotoService photoService = new ProfilePhotoService();
    private Path selectedPhotoPath;

    @FXML
    public void initialize() {
        if (logoContainer != null) {
            logoContainer.getChildren().setAll(BrandAssets.createFullLogo(40, true));
        }
        IconSystem.applyToButton(choosePhotoBtn, IconSystem.Icon.IMAGE, 14, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(removePhotoBtn, IconSystem.Icon.REFRESH_CW, 14, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(togglePasswordBtn, IconSystem.Icon.EYE, 14, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(registerButton, IconSystem.Icon.USER_PLUS, 16, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToLabel(backToLoginLink, IconSystem.Icon.ARROW_LEFT, 14, IconSystem.COLOR_SOFT_BLUE);

        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        setPasswordVisible(false);
        ThemeManager.configureToggle(themeToggleBtn, usernameField.getScene());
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
        ThemeManager.toggle(themeToggleBtn.getScene());
        ThemeManager.configureToggle(themeToggleBtn, themeToggleBtn.getScene());
    }

    @FXML
    public void handleTogglePassword() {
        setPasswordVisible(togglePasswordBtn.isSelected());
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
            UiHelper.showErrorBanner(feedbackBanner, "Could not complete registration: " + e.getMessage());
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
                Image img = new Image(selectedPhotoPath.toUri().toString(), 120, 120, true, true, false);
                if (!img.isError()) {
                    ImageView iv = new ImageView(img);
                    iv.setFitWidth(58);
                    iv.setFitHeight(58);
                    iv.setPreserveRatio(false);
                    iv.setClip(new Circle(29, 29, 29));
                    avatarPreviewContainer.getChildren().setAll(iv);
                    return;
                }
            } catch (Exception ignored) {
            }
        }
        avatarPreviewContainer.getChildren().setAll(BrandAssets.createAvatarNode(fullNameField.getText(), "", 58));
    }

    private void setPasswordVisible(boolean visible) {
        visiblePasswordField.setVisible(visible);
        visiblePasswordField.setManaged(visible);
        passwordField.setVisible(!visible);
        passwordField.setManaged(!visible);
        togglePasswordBtn.setText(visible ? "Hide" : "Show");
    }
}
