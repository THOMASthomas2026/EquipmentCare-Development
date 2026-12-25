package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.Models.Equipment;
import com.equipmentcare.model.Models.MaintenanceRecord;
import com.equipmentcare.model.Models.MaintenanceRequest;
import com.equipmentcare.model.Models.Role;
import com.equipmentcare.model.Models.User;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.AuthService;
import com.equipmentcare.service.EquipmentService;
import com.equipmentcare.service.MaintenanceService;
import com.equipmentcare.service.SettingsService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.UiHelper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Role-specific portal controller for STUDENT / Requester users.
 * Students can browse equipment, submit requests, cancel pending requests, and track only their own requests.
 */
public class StudentDashboardController {

    @FXML private StackPane sidebarLogoContainer;
    @FXML private Button navOverviewBtn;
    @FXML private Button navEquipmentBtn;
    @FXML private Button navSubmitBtn;
    @FXML private Button navMyRequestsBtn;
    @FXML private Button navProfileBtn;
    @FXML private Button logoutBtn;
    @FXML private Button ovRefreshBtn;
    @FXML private Button ovSubmitBtn;
    @FXML private Button ovBrowseBtn;
    @FXML private Button ovRequestsBtn;
    @FXML private Button eqSearchBtn;
    @FXML private Button eqResetBtn;
    @FXML private Button reportSelectedBtn;
    @FXML private Button submitRequestBtn;
    @FXML private Button clearSubmitBtn;
    @FXML private Button reqDetailsBtn;
    @FXML private Button reqRefreshBtn;
    @FXML private Label kpiTotalLabel;
    @FXML private Label kpiPendingLabel;
    @FXML private Label kpiActiveLabel;
    @FXML private Label kpiResolvedLabel;
    @FXML private Label recentReqTitleLabel;
    @FXML private Label eqSummaryTitleLabel;
    @FXML private Label techUpdatesTitleLabel;
    @FXML private StackPane sidebarAvatarContainer;
    @FXML private StackPane headerAvatarContainer;
    @FXML private Label breadcrumbLabel;
    @FXML private Label topDateLabel;
    @FXML private Label topUserNameLabel;
    @FXML private Button themeToggleBtn;
    @FXML private Label signedInUserLabel;
    @FXML private Label feedbackBanner;

    @FXML private VBox overviewPane;
    @FXML private VBox equipmentPane;
    @FXML private VBox submitPane;
    @FXML private VBox requestsPane;
    @FXML private VBox profilePane;
    @FXML private StackPane profileHost;

    @FXML private Label totalCountLabel;
    @FXML private Label pendingCountLabel;
    @FXML private Label activeCountLabel;
    @FXML private Label resolvedCountLabel;

    @FXML private TableView<MaintenanceRequest> overviewRequestsTable;
    @FXML private TableColumn<MaintenanceRequest, Number> ovIdCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovEquipCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovProblemCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovPriorityCol;
    @FXML private TableColumn<MaintenanceRequest, LocalDate> ovDateCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovTechCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovStatusCol;

    @FXML private TextField equipmentSearchField;
    @FXML private ComboBox<String> equipmentCategoryFilterCombo;
    @FXML private ComboBox<String> equipmentStatusFilterCombo;
    @FXML private TableView<Equipment> equipmentTable;
    @FXML private TableColumn<Equipment, Number> eqIdCol;
    @FXML private TableColumn<Equipment, String> eqNameCol;
    @FXML private TableColumn<Equipment, String> eqCategoryCol;
    @FXML private TableColumn<Equipment, String> eqLocationCol;
    @FXML private TableColumn<Equipment, String> eqConditionCol;
    @FXML private TableColumn<Equipment, String> eqStatusCol;
    @FXML private TableColumn<Equipment, Void> eqActionsCol;
    @FXML private Label eqDetailLabel;

    @FXML private ComboBox<Equipment> requestEquipmentCombo;
    @FXML private TextField faultTitleField;
    @FXML private TextField requestLocationField;
    @FXML private TextArea problemArea;
    @FXML private ComboBox<String> priorityCombo;
    @FXML private Label submissionDateLabel;

    @FXML private TextField requestSearchField;
    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private Button cancelRequestBtn;
    @FXML private TableView<MaintenanceRequest> myRequestsTable;
    @FXML private TableColumn<MaintenanceRequest, Number> reqIdCol;
    @FXML private TableColumn<MaintenanceRequest, String> reqEquipCol;
    @FXML private TableColumn<MaintenanceRequest, String> reqTitleCol;
    @FXML private TableColumn<MaintenanceRequest, String> reqPriorityCol;
    @FXML private TableColumn<MaintenanceRequest, LocalDate> reqDateCol;
    @FXML private TableColumn<MaintenanceRequest, String> reqTechCol;
    @FXML private TableColumn<MaintenanceRequest, String> reqStatusCol;
    @FXML private TableColumn<MaintenanceRequest, Void> reqActionsCol;

    @FXML private TableView<MaintenanceRecord> myRequestRecordsTable;
    @FXML private TableColumn<MaintenanceRecord, String> recTechCol;
    @FXML private TableColumn<MaintenanceRecord, String> recActionCol;
    @FXML private TableColumn<MaintenanceRecord, String> recNotesCol;
    @FXML private TableColumn<MaintenanceRecord, LocalDate> recDateCol;

    private final EquipmentService equipmentService = new EquipmentService();
    private final MaintenanceService maintenanceService = new MaintenanceService();
    private final SettingsService settingsService = new SettingsService();

    @FXML
    public void initialize() {
        AccessControlService.requireRole(Role.STUDENT);
        UiHelper.clearBanner(feedbackBanner);

        if (sidebarLogoContainer != null) {
            sidebarLogoContainer.getChildren().setAll(MainApp.createBrandLogo(38));
        }
        refreshProfileBadge();
        if (submissionDateLabel != null) {
            submissionDateLabel.setText("Submission Date: " + LocalDate.now());
        }

        configureTables();
        configureForms();

        equipmentTable.getSelectionModel().selectedItemProperty().addListener((obs, o, eq) -> {
            if (eq != null) {
                eqDetailLabel.setText(
                        "Name: " + eq.getName()
                                + "\nCategory: " + eq.getCategory()
                                + "\nLocation: " + eq.getLocation()
                                + "\nCondition: " + eq.getCondition()
                                + "\nAvailability: " + eq.getStatus()
                                + (eq.getDescription().isBlank() ? "" : "\nNotes: " + eq.getDescription())
                );
            }
        });

        requestEquipmentCombo.setOnAction(event -> {
            Equipment eq = requestEquipmentCombo.getValue();
            if (eq != null) {
                requestLocationField.setText(eq.getLocation());
            }
        });

        myRequestsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                loadRecordsForSelectedRequest(selected.getId());
                if (cancelRequestBtn != null) {
                    cancelRequestBtn.setDisable(!"Pending".equalsIgnoreCase(selected.getStatus()));
                }
            } else {
                myRequestRecordsTable.getItems().clear();
                if (cancelRequestBtn != null) {
                    cancelRequestBtn.setDisable(true);
                }
            }
        });

        equipmentSearchField.setOnAction(event -> handleEquipmentSearch());
        if (requestSearchField != null) {
            requestSearchField.setOnAction(event -> loadMyRequests());
        }

        if (topDateLabel != null) {
            topDateLabel.setText(LocalDate.now().toString());
            IconSystem.applyToLabel(topDateLabel, IconSystem.Icon.CALENDAR_CLOCK, 14, IconSystem.COLOR_MUTED);
        }
        applyIcons();
        UiHelper.configureThemeToggle(themeToggleBtn, overviewPane.getScene());
        showOverview();
        refreshAll();
    }

    @FXML
    public void handleToggleTheme() {
        UiHelper.toggleTheme(overviewPane.getScene());
        UiHelper.configureThemeToggle(themeToggleBtn, overviewPane.getScene());
    }

    private void applyIcons() {
        IconSystem.applyToButton(navOverviewBtn, IconSystem.Icon.LAYOUT_DASHBOARD, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navEquipmentBtn, IconSystem.Icon.MONITOR, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navSubmitBtn, IconSystem.Icon.ALERT_TRIANGLE, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navMyRequestsBtn, IconSystem.Icon.CLIPBOARD_LIST, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navProfileBtn, IconSystem.Icon.USER, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(logoutBtn, IconSystem.Icon.LOG_OUT, 16, IconSystem.COLOR_DANGER);

        IconSystem.applyToButton(ovRefreshBtn, IconSystem.Icon.REFRESH_CW, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(ovSubmitBtn, IconSystem.Icon.PLUS, 15, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(ovBrowseBtn, IconSystem.Icon.MONITOR, 15, IconSystem.COLOR_PRIMARY);
        IconSystem.applyToButton(ovRequestsBtn, IconSystem.Icon.CLIPBOARD_LIST, 15, IconSystem.COLOR_PRIMARY);

        IconSystem.applyToButton(eqSearchBtn, IconSystem.Icon.SEARCH, 15, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(eqResetBtn, IconSystem.Icon.X, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(reportSelectedBtn, IconSystem.Icon.ALERT_TRIANGLE, 15, IconSystem.COLOR_ON_PRIMARY);

        IconSystem.applyToButton(submitRequestBtn, IconSystem.Icon.CHECK_CIRCLE, 15, IconSystem.COLOR_ON_SUCCESS);
        IconSystem.applyToButton(clearSubmitBtn, IconSystem.Icon.X, 15, IconSystem.COLOR_DEFAULT);

        IconSystem.applyToButton(reqDetailsBtn, IconSystem.Icon.EYE, 15, IconSystem.COLOR_PRIMARY);
        IconSystem.applyToButton(cancelRequestBtn, IconSystem.Icon.X_CIRCLE, 15, IconSystem.COLOR_DANGER);
        IconSystem.applyToButton(reqRefreshBtn, IconSystem.Icon.REFRESH_CW, 15, IconSystem.COLOR_DEFAULT);

        IconSystem.applyToLabel(kpiTotalLabel, IconSystem.Icon.CLIPBOARD_LIST, 13, IconSystem.COLOR_SOFT_BLUE);
        IconSystem.applyToLabel(kpiPendingLabel, IconSystem.Icon.CLOCK, 13, IconSystem.COLOR_WARNING);
        IconSystem.applyToLabel(kpiActiveLabel, IconSystem.Icon.WRENCH, 13, IconSystem.COLOR_CYAN);
        IconSystem.applyToLabel(kpiResolvedLabel, IconSystem.Icon.CHECK_CIRCLE, 13, IconSystem.COLOR_SUCCESS);

        IconSystem.applyToLabel(recentReqTitleLabel, IconSystem.Icon.ACTIVITY, 16, IconSystem.COLOR_SOFT_BLUE);
        IconSystem.applyToLabel(eqSummaryTitleLabel, IconSystem.Icon.MONITOR, 16, IconSystem.COLOR_SOFT_BLUE);
        IconSystem.applyToLabel(techUpdatesTitleLabel, IconSystem.Icon.WRENCH, 16, IconSystem.COLOR_CYAN);
    }

    @FXML
    public void showOverview() {
        AccessControlService.requireRole(Role.STUDENT);
        UiHelper.clearBanner(feedbackBanner);
        switchPane(overviewPane, navOverviewBtn);
        refreshAll();
    }

    @FXML
    public void showEquipment() {
        AccessControlService.requireRole(Role.STUDENT);
        UiHelper.clearBanner(feedbackBanner);
        switchPane(equipmentPane, navEquipmentBtn);
        loadEquipment();
    }

    @FXML
    public void showSubmitRequest() {
        AccessControlService.requireRole(Role.STUDENT);
        UiHelper.clearBanner(feedbackBanner);
        switchPane(submitPane, navSubmitBtn);
        loadEquipmentDropdown();
    }

    @FXML
    public void showMyRequests() {
        AccessControlService.requireRole(Role.STUDENT);
        UiHelper.clearBanner(feedbackBanner);
        switchPane(requestsPane, navMyRequestsBtn);
        loadMyRequests();
    }

    @FXML
    public void showProfile() {
        AccessControlService.requireRole(Role.STUDENT);
        UiHelper.clearBanner(feedbackBanner);
        switchPane(profilePane, navProfileBtn);
        try {
            URL url = getClass().getResource("/com/equipmentcare/view/profile.fxml");
            if (url == null) {
                throw new IOException("Profile view missing.");
            }
            FXMLLoader loader = new FXMLLoader(url);
            Node view = loader.load();
            ProfileController profileCtrl = loader.getController();
            profileCtrl.setOnProfileUpdated(this::refreshProfileBadge);
            profileHost.getChildren().setAll(view);
        } catch (IOException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load profile settings: " + e.getMessage());
        }
    }

    public void refreshProfileBadge() {
        User current = AuthService.getCurrentUser();
        if (current == null) {
            return;
        }
        if (signedInUserLabel != null) {
            signedInUserLabel.setText(current.getFullName() + " (" + current.getUsername() + ")");
        }
        if (topUserNameLabel != null) {
            topUserNameLabel.setText(current.getFullName());
        }
        if (sidebarAvatarContainer != null) {
            sidebarAvatarContainer.getChildren().setAll(
                    BrandAssets.createAvatarNode(current.getFullName(), current.getProfilePhotoPath(), 34));
        }
        if (headerAvatarContainer != null) {
            headerAvatarContainer.getChildren().setAll(
                    BrandAssets.createAvatarNode(current.getFullName(), current.getProfilePhotoPath(), 30));
        }
    }

    @FXML
    public void refreshAll() {
        AccessControlService.requireRole(Role.STUDENT);
        loadOverview();
        loadEquipment();
        loadEquipmentDropdown();
        loadMyRequests();
    }

    @FXML
    public void handleEquipmentSearch() {
        AccessControlService.requireRole(Role.STUDENT);
        loadEquipment();
    }

    @FXML
    public void handleClearEquipmentSearch() {
        AccessControlService.requireRole(Role.STUDENT);
        equipmentSearchField.clear();
        equipmentCategoryFilterCombo.setValue("All");
        equipmentStatusFilterCombo.setValue("All");
        loadEquipment();
    }

    @FXML
    public void handleReportSelectedEquipment() {
        AccessControlService.requireRole(Role.STUDENT);
        Equipment selected = equipmentTable.getSelectionModel().getSelectedItem();
        showSubmitRequest();
        if (selected != null) {
            requestEquipmentCombo.getItems().stream()
                    .filter(eq -> eq.getId() == selected.getId())
                    .findFirst()
                    .ifPresent(eq -> {
                        requestEquipmentCombo.setValue(eq);
                        requestLocationField.setText(eq.getLocation());
                    });
        }
    }

    @FXML
    public void handleSubmitRequest() {
        AccessControlService.requireRole(Role.STUDENT);
        UiHelper.clearBanner(feedbackBanner);
        Equipment selectedEquipment = requestEquipmentCombo.getValue();
        int equipmentId = selectedEquipment != null ? selectedEquipment.getId() : 0;

        try {
            if (faultTitleField.getText() == null || faultTitleField.getText().isBlank()) {
                throw new IllegalArgumentException("Please provide a short fault title / summary.");
            }
            MaintenanceRequest request = new MaintenanceRequest(
                    equipmentId,
                    problemArea.getText(),
                    priorityCombo.getValue(),
                    LocalDate.now(),
                    null,
                    "Pending"
            );
            request.setFaultTitle(faultTitleField.getText());
            request.setLocation(requestLocationField.getText());

            maintenanceService.createRequest(request);
            handleClearSubmitForm();
            refreshAll();
            showMyRequests();
            UiHelper.showSuccessBanner(feedbackBanner,
                    "Maintenance request #" + request.getId() + " submitted with status 'Pending'.");
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }

    @FXML
    public void handleCancelSelectedRequest() {
        AccessControlService.requireRole(Role.STUDENT);
        UiHelper.clearBanner(feedbackBanner);
        MaintenanceRequest selected = myRequestsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.showErrorBanner(feedbackBanner, "Select one of your Pending requests to cancel.");
            return;
        }
        if (!MainApp.showConfirmation("Confirm Cancellation",
                "Are you sure you want to cancel request #" + selected.getId()
                        + " for '" + selected.getEquipmentName() + "'?")) {
            return;
        }
        try {
            maintenanceService.cancelMyRequest(selected.getId(), "Cancelled by requester");
            refreshAll();
            UiHelper.showSuccessBanner(feedbackBanner, "Request #" + selected.getId() + " has been cancelled.");
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }

    @FXML
    public void handleViewRequestDetails() {
        AccessControlService.requireRole(Role.STUDENT);
        MaintenanceRequest selected = myRequestsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.showErrorBanner(feedbackBanner, "Select one of your requests to view its full details.");
            return;
        }
        try {
            List<MaintenanceRecord> records = maintenanceService.getRecordsForRequest(selected.getId());
            StringBuilder sb = new StringBuilder();
            sb.append("Request #").append(selected.getId()).append("\n");
            sb.append("Equipment: ").append(selected.getEquipmentName()).append("\n");
            sb.append("Location: ").append(selected.getLocation().isBlank() ? "-" : selected.getLocation()).append("\n");
            sb.append("Fault Title: ").append(selected.getFaultTitle().isBlank() ? "-" : selected.getFaultTitle()).append("\n");
            sb.append("Description:\n").append(selected.getProblemDescription()).append("\n\n");
            sb.append("Priority: ").append(selected.getPriority()).append("   |   Status: ").append(selected.getStatus()).append("\n");
            sb.append("Assigned Technician: ").append(selected.getTechnicianName()).append("\n");
            sb.append("Submitted: ").append(selected.getRequestDate())
                    .append("   |   Resolved: ").append(selected.getResolvedDate() != null ? selected.getResolvedDate() : "-").append("\n");
            if (!selected.getResolutionSummary().isBlank()) {
                sb.append("Resolution Note: ").append(selected.getResolutionSummary()).append("\n");
            }
            sb.append("\n--- Technician Updates (").append(records.size()).append(") ---\n");
            if (records.isEmpty()) {
                sb.append("No technician updates recorded yet.");
            } else {
                for (MaintenanceRecord rec : records) {
                    sb.append(String.format("â€¢ %s (%s): %s%n",
                            rec.getCompletionDate(), rec.getTechnicianName(), rec.getActionTaken()));
                    if (!rec.getRequesterNotes().isBlank()) {
                        sb.append("  Note: ").append(rec.getRequesterNotes()).append("\n");
                    }
                }
            }
            UiHelper.showDetailDialog("My Request Details", "Request #" + selected.getId() + " â€” " + selected.getStatus(), sb.toString());
        } catch (SQLException | SecurityException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        }
    }

    @FXML
    public void handleClearSubmitForm() {
        requestEquipmentCombo.setValue(null);
        faultTitleField.clear();
        requestLocationField.clear();
        problemArea.clear();
        priorityCombo.setValue("Medium");
    }

    @FXML
    public void handleLogout() {
        if (MainApp.showConfirmation("Confirm Logout", "Are you sure you want to log out of EquipmentCare?")) {
            MainApp.logout();
        }
    }
}
