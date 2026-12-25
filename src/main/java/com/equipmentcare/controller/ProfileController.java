package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.Models.User;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.AuthService;
import com.equipmentcare.service.ProfilePhotoService;
import com.equipmentcare.service.UserService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.UiHelper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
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
 * Self-service User Profile & Account Settings controller shared across Admin, Technician, and Student shells.
 */
public class ProfileController {

    @FXML private Label feedbackBanner;
    @FXML private Label photoTitleLabel;
    @FXML private Label accountTitleLabel;
    @FXML private Label passwordTitleLabel;
    @FXML private Button signOutBtn;
    @FXML private Button choosePhotoBtn;
    @FXML private Button removePhotoBtn;
    @FXML private Button saveProfileBtn;
    @FXML private Button updatePasswordBtn;
    @FXML private StackPane avatarContainer;
    @FXML private Label photoHintLabel;
    @FXML private Button savePhotoButton;

    @FXML private TextField fullNameField;
    @FXML private TextField usernameField;
    @FXML private TextField emailField;
    @FXML private Label roleBadgeLabel;
    @FXML private Label emailStatusLabel;

    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;

    private final UserService userService = new UserService();
    private final ProfilePhotoService photoService = new ProfilePhotoService();

    private Path pendingPhotoFile;
    private Runnable onProfileUpdated;

    @FXML
    public void initialize() {
        AccessControlService.requireAuthenticated();
        UiHelper.clearBanner(feedbackBanner);
        applyIcons();
        loadUserData();
    }

    private void applyIcons() {
        IconSystem.applyToButton(signOutBtn, IconSystem.Icon.LOG_OUT, 15, IconSystem.COLOR_DANGER);
        IconSystem.applyToButton(choosePhotoBtn, IconSystem.Icon.IMAGE, 14, IconSystem.COLOR_PRIMARY);
        IconSystem.applyToButton(savePhotoButton, IconSystem.Icon.SAVE, 14, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(removePhotoBtn, IconSystem.Icon.REFRESH_CW, 14, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(saveProfileBtn, IconSystem.Icon.SAVE, 15, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(updatePasswordBtn, IconSystem.Icon.LOCK, 15, IconSystem.COLOR_ON_SUCCESS);

        IconSystem.applyToLabel(photoTitleLabel, IconSystem.Icon.IMAGE, 16, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(accountTitleLabel, IconSystem.Icon.USER, 16, IconSystem.COLOR_SOFT_BLUE);
        IconSystem.applyToLabel(passwordTitleLabel, IconSystem.Icon.LOCK, 16, IconSystem.COLOR_SUCCESS);
    }

    public void setOnProfileUpdated(Runnable callback) {
        this.onProfileUpdated = callback;
    }

    @FXML
    public void handleChoosePhoto() {
        UiHelper.clearBanner(feedbackBanner);
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Profile Photo (PNG or JPEG, max 5 MB)");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images (*.png, *.jpg, *.jpeg)", "*.png", "*.jpg", "*.jpeg"));

        File chosen = chooser.showOpenDialog(
                avatarContainer.getScene() != null ? avatarContainer.getScene().getWindow() : null);
        if (chosen == null) {
            return;
        }
        Path candidate = chosen.toPath();
        try {
            photoService.validateAndLoadImage(candidate);
            pendingPhotoFile = candidate;
            showPreviewFromFile(candidate);
            photoHintLabel.setText("Preview ready: " + chosen.getName() + " (click Save Photo to apply)");
            savePhotoButton.setDisable(false);
        } catch (IllegalArgumentException | IOException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        }
    }

    @FXML
    public void handleSavePhoto() {
        User current = AccessControlService.requireAuthenticated();
        UiHelper.clearBanner(feedbackBanner);
        if (pendingPhotoFile == null) {
            UiHelper.showErrorBanner(feedbackBanner, "Choose a PNG or JPEG image first.");
            return;
        }
        try {
            photoService.saveUserProfilePhoto(current.getId(), pendingPhotoFile);
            pendingPhotoFile = null;
            savePhotoButton.setDisable(true);
            loadUserData();
            notifyUpdated();
            UiHelper.showSuccessBanner(feedbackBanner, "Profile photo updated.");
        } catch (IllegalArgumentException | SecurityException | IOException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not save profile photo: " + e.getMessage());
        }
    }

    @FXML
    public void handleRemovePhoto() {
        User current = AccessControlService.requireAuthenticated();
        UiHelper.clearBanner(feedbackBanner);
        if ((current.getProfilePhotoPath() == null || current.getProfilePhotoPath().isBlank())
                && pendingPhotoFile == null) {
            UiHelper.showErrorBanner(feedbackBanner, "You are already using the default avatar.");
            return;
        }
        if (!MainApp.showConfirmation("Restore Default Avatar",
                "Remove your custom profile photo and restore the default monogram avatar?")) {
            return;
        }
        try {
            pendingPhotoFile = null;
            savePhotoButton.setDisable(true);
            photoService.removeUserProfilePhoto(current.getId());
            loadUserData();
            notifyUpdated();
            UiHelper.showSuccessBanner(feedbackBanner, "Default avatar restored.");
        } catch (SecurityException | IllegalArgumentException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }
}
