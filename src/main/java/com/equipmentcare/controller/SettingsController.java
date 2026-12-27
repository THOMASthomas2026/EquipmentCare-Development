package com.equipmentcare.controller;

import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.SettingsService;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.UiHelper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.sql.SQLException;

/**
 * Administrator controller for system preferences, SLA thresholds, equipment categories, and motion preferences.
 */
public class SettingsController {

    @FXML private Label feedbackBanner;
    @FXML private Label generalTitleLabel;
    @FXML private Label maintTitleLabel;
    @FXML private Label techTitleLabel;
    @FXML private Label equipTitleLabel;
    @FXML private Label prefsTitleLabel;
    @FXML private Button resetDefaultsBtn;
    @FXML private Button saveBtn;

    @FXML private TextField institutionNameField;
    @FXML private TextField overdueDaysField;
    @FXML private TextField highWorkloadField;
    @FXML private TextField defaultPmIntervalField;
    @FXML private TextArea categoriesArea;
    @FXML private CheckBox reducedMotionCheck;

    private final SettingsService settingsService = new SettingsService();

    @FXML
    public void initialize() {
        AccessControlService.requireAdmin();
        UiHelper.clearBanner(feedbackBanner);
        applyIcons();
        loadSettings();
    }

    private void applyIcons() {
        IconSystem.applyToButton(resetDefaultsBtn, IconSystem.Icon.REFRESH_CW, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(saveBtn, IconSystem.Icon.SAVE, 15, IconSystem.COLOR_ON_PRIMARY);

        IconSystem.applyToLabel(generalTitleLabel, IconSystem.Icon.SETTINGS, 16, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(maintTitleLabel, IconSystem.Icon.CALENDAR_CLOCK, 16, IconSystem.COLOR_SOFT_BLUE);
        IconSystem.applyToLabel(techTitleLabel, IconSystem.Icon.USERS, 16, IconSystem.COLOR_SUCCESS);
        IconSystem.applyToLabel(equipTitleLabel, IconSystem.Icon.MONITOR, 16, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(prefsTitleLabel, IconSystem.Icon.ACTIVITY, 16, IconSystem.COLOR_CYAN);
    }

    @FXML
    public void handleSave() {
        AccessControlService.requireAdmin();
        UiHelper.clearBanner(feedbackBanner);
        try {
            int overdueDays = parsePositiveInt(overdueDaysField.getText(), "Overdue request threshold");
            int highWorkload = parsePositiveInt(highWorkloadField.getText(), "High workload threshold");
            int defaultPm = parsePositiveInt(defaultPmIntervalField.getText(), "Default preventive interval");
            boolean reducedMotion = reducedMotionCheck != null && reducedMotionCheck.isSelected();

            settingsService.saveSettings(
                    institutionNameField.getText(),
                    overdueDays,
                    highWorkload,
                    defaultPm,
                    categoriesArea.getText(),
                    reducedMotion
            );
            UiHelper.showSuccessBanner(feedbackBanner, "System settings saved to SQLite.");
        } catch (IllegalArgumentException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not save settings: " + e.getMessage());
        }
    }

    @FXML
    public void handleResetDefaults() {
        AccessControlService.requireAdmin();
        institutionNameField.setText("SIT EquipmentCare Institution");
        overdueDaysField.setText("7");
        highWorkloadField.setText("3");
        defaultPmIntervalField.setText("90");
        categoriesArea.setText(
                "IT & Computing, Laboratory, Medical, Audio / Visual, HVAC & Facilities, Workshop / Tools, Office Equipment");
        if (reducedMotionCheck != null) {
            reducedMotionCheck.setSelected(false);
        }
        UiHelper.showSuccessBanner(feedbackBanner, "Defaults loaded into form. Click 'Save Settings' to persist.");
    }

    private void loadSettings() {
        institutionNameField.setText(settingsService.getInstitutionName());
        overdueDaysField.setText(String.valueOf(settingsService.getOverdueDaysThreshold()));
        highWorkloadField.setText(String.valueOf(settingsService.getHighWorkloadThreshold()));
        defaultPmIntervalField.setText(String.valueOf(settingsService.getDefaultPreventiveIntervalDays()));
        categoriesArea.setText(String.join(", ", settingsService.getEquipmentCategories()));
        if (reducedMotionCheck != null) {
            reducedMotionCheck.setSelected(settingsService.isReducedMotionEnabled());
        }
    }

    private int parsePositiveInt(String text, String fieldName) {
        try {
            int val = Integer.parseInt(text == null ? "" : text.trim());
            if (val <= 0) {
                throw new IllegalArgumentException(fieldName + " must be a positive whole number.");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a valid whole number.");
        }
    }
}
