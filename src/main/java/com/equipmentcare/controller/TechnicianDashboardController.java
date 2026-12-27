package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.Models.Equipment;
import com.equipmentcare.model.Models.MaintenanceRecord;
import com.equipmentcare.model.Models.MaintenanceRequest;
import com.equipmentcare.model.Models.PreventiveMaintenanceLog;
import com.equipmentcare.model.Models.Technician;
import com.equipmentcare.model.Models.User;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.AuthService;
import com.equipmentcare.service.EquipmentService;
import com.equipmentcare.service.MaintenanceService;
import com.equipmentcare.service.PreventiveMaintenanceService;
import com.equipmentcare.service.SettingsService;
import com.equipmentcare.service.TechnicianService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.UiHelper;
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

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Role-specific workspace controller for TECHNICIAN users.
 * Strictly scopes tasks and repair logs to the authenticated technician's linked profile.
 */
public class TechnicianDashboardController {

    @FXML private StackPane sidebarLogoContainer;
    @FXML private Button navOverviewBtn;
    @FXML private Button navTasksBtn;
    @FXML private Button navEquipmentBtn;
    @FXML private Button navPreventiveBtn;
    @FXML private Button navHistoryBtn;
    @FXML private Button navProfileBtn;
    @FXML private Button logoutBtn;
    @FXML private Button ovRefreshBtn;
    @FXML private Button openTasksBtn;
    @FXML private Button openPmBtn;
    @FXML private Button openEqBtn;
    @FXML private Button tasksFullDetailsBtn;
    @FXML private Button tasksRefreshBtn;
    @FXML private Button tasksResetBtn;
    @FXML private Button startWorkBtn;
    @FXML private Button markCompletedBtn;
    @FXML private Button saveProgressBtn;
    @FXML private Button eqSearchBtn;
    @FXML private Button eqResetBtn;
    @FXML private Button pmRefreshBtn;
    @FXML private Button completePmBtn;
    @FXML private Button historyRefreshBtn;
    @FXML private Label kpiAssignedLabel;
    @FXML private Label kpiInProgressLabel;
    @FXML private Label kpiResolvedLabel;
    @FXML private Label kpiUrgentLabel;
    @FXML private Label kpiOverdueLabel;
    @FXML private Label kpiPmLabel;
    @FXML private Label recentTasksTitleLabel;
    @FXML private Label assignedQueueTitleLabel;
    @FXML private Label workLogTitleLabel;
    @FXML private Label eqDirectoryTitleLabel;
    @FXML private Label eqSpecsTitleLabel;
    @FXML private Label pmCompleteTitleLabel;
    @FXML private StackPane sidebarAvatarContainer;
    @FXML private StackPane headerAvatarContainer;
    @FXML private Label breadcrumbLabel;
    @FXML private Label topDateLabel;
    @FXML private Label topUserNameLabel;
    @FXML private Button themeToggleBtn;
    @FXML private Label signedInUserLabel;
    @FXML private Label specializationLabel;
    @FXML private Label feedbackBanner;

    @FXML private VBox overviewPane;
    @FXML private VBox tasksPane;
    @FXML private VBox equipmentPane;
    @FXML private VBox preventivePane;
    @FXML private VBox historyPane;
    @FXML private VBox profilePane;
    @FXML private StackPane profileHost;

    @FXML private Label assignedCountLabel;
    @FXML private Label inProgressCountLabel;
    @FXML private Label resolvedCountLabel;
    @FXML private Label urgentCountLabel;
    @FXML private Label overdueCountLabel;
    @FXML private Label pmCountLabel;

    @FXML private TableView<MaintenanceRequest> overviewTasksTable;
    @FXML private TableColumn<MaintenanceRequest, Number> ovIdCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovEquipCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovProblemCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovPriorityCol;
    @FXML private TableColumn<MaintenanceRequest, LocalDate> ovDateCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovStatusCol;

    @FXML private TextField taskSearchField;
    @FXML private ComboBox<String> taskStatusFilterCombo;
    @FXML private ComboBox<String> taskPriorityFilterCombo;
    @FXML private TableView<MaintenanceRequest> assignedTasksTable;
    @FXML private TableColumn<MaintenanceRequest, Number> taskIdCol;
    @FXML private TableColumn<MaintenanceRequest, String> taskEquipCol;
    @FXML private TableColumn<MaintenanceRequest, String> taskProblemCol;
    @FXML private TableColumn<MaintenanceRequest, String> taskPriorityCol;
    @FXML private TableColumn<MaintenanceRequest, LocalDate> taskDateCol;
    @FXML private TableColumn<MaintenanceRequest, LocalDate> taskDueCol;
    @FXML private TableColumn<MaintenanceRequest, String> taskStatusCol;
    @FXML private TableColumn<MaintenanceRequest, Void> taskActionsCol;

    @FXML private Label selectedTaskEquipLabel;
    @FXML private Label selectedTaskProblemLabel;
    @FXML private ComboBox<String> taskUpdateStatusCombo;
    @FXML private TextField findingsField;
    @FXML private TextField diagnosisField;
    @FXML private TextArea repairNotesArea;
    @FXML private TextField partsUsedField;
    @FXML private TextField requesterNoteField;
    @FXML private TextField repairCostField;

    @FXML private TextField equipmentSearchField;
    @FXML private ComboBox<String> equipmentCategoryFilterCombo;
    @FXML private TableView<Equipment> equipmentTable;
    @FXML private TableColumn<Equipment, Number> eqIdCol;
    @FXML private TableColumn<Equipment, String> eqNameCol;
    @FXML private TableColumn<Equipment, String> eqCategoryCol;
    @FXML private TableColumn<Equipment, String> eqSerialCol;
    @FXML private TableColumn<Equipment, String> eqLocationCol;
    @FXML private TableColumn<Equipment, String> eqConditionCol;
    @FXML private TableColumn<Equipment, String> eqStatusCol;
    @FXML private Label eqDetailLabel;

    @FXML private TableView<PreventiveMaintenanceLog> pmTable;
    @FXML private TableColumn<PreventiveMaintenanceLog, Number> pmIdCol;
    @FXML private TableColumn<PreventiveMaintenanceLog, String> pmEquipCol;
    @FXML private TableColumn<PreventiveMaintenanceLog, String> pmLocationCol;
    @FXML private TableColumn<PreventiveMaintenanceLog, LocalDate> pmSchedCol;
    @FXML private TableColumn<PreventiveMaintenanceLog, String> pmSummaryCol;
    @FXML private TableColumn<PreventiveMaintenanceLog, String> pmStatusCol;
    @FXML private TextField pmSummaryField;
    @FXML private TextArea pmNotesArea;
    @FXML private TextField pmCostField;

    @FXML private TableView<MaintenanceRecord> historyTable;
    @FXML private TableColumn<MaintenanceRecord, Number> histIdCol;
    @FXML private TableColumn<MaintenanceRecord, Number> histReqIdCol;
    @FXML private TableColumn<MaintenanceRecord, String> histEquipCol;
    @FXML private TableColumn<MaintenanceRecord, String> histActionCol;
    @FXML private TableColumn<MaintenanceRecord, String> histPartsCol;
    @FXML private TableColumn<MaintenanceRecord, LocalDate> histDateCol;
    @FXML private TableColumn<MaintenanceRecord, Number> histCostCol;

    private final MaintenanceService maintenanceService = new MaintenanceService();
    private final EquipmentService equipmentService = new EquipmentService();
    private final TechnicianService technicianService = new TechnicianService();
    private final PreventiveMaintenanceService pmService = new PreventiveMaintenanceService();
    private final SettingsService settingsService = new SettingsService();
    private Integer workLogTaskId;

    @FXML
    public void initialize() {
        User techUser = AccessControlService.requireTechnicianWithProfile();
        UiHelper.clearBanner(feedbackBanner);

        if (sidebarLogoContainer != null) {
            sidebarLogoContainer.getChildren().setAll(MainApp.createBrandLogo(38));
        }
        refreshProfileBadge();

        try {
            Technician profile = technicianService.getMyTechnicianProfile();
            if (profile != null) {
                specializationLabel.setText(profile.getSpecialization() + " (" + profile.getAvailabilityStatus() + ")");
            }
        } catch (SQLException e) {
            specializationLabel.setText("Technician Profile #" + techUser.getTechnicianId());
        }

        configureTables();
        configureFilters();

        assignedTasksTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                String title = selected.getFaultTitle().isBlank() ? "" : " — " + selected.getFaultTitle();
                selectedTaskEquipLabel.setText(selected.getEquipmentName() + " (Req #" + selected.getId() + ")" + title);
                selectedTaskProblemLabel.setText(selected.getProblemDescription()
                        + (selected.getLocation().isBlank() ? "" : "\nLocation: " + selected.getLocation()));
                taskUpdateStatusCombo.setValue(selected.getStatus());
                bindWorkLogToTask(selected);
            } else {
                selectedTaskEquipLabel.setText("Select a task from the table");
                selectedTaskProblemLabel.setText("-");
                taskUpdateStatusCombo.setValue(null);
            }
        });

        equipmentTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                showSelectedEquipmentDetails(selected);
            }
        });

        pmTable.getSelectionModel().selectedItemProperty().addListener((obs, o, selected) -> {
            if (selected != null) {
                pmSummaryField.setText(selected.getSummary());
                pmNotesArea.setText(selected.getNotes());
                pmCostField.clear();
            }
        });

        equipmentSearchField.setOnAction(event -> handleEquipmentSearch());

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
        IconSystem.applyToButton(navTasksBtn, IconSystem.Icon.WRENCH, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navPreventiveBtn, IconSystem.Icon.CALENDAR_CLOCK, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navEquipmentBtn, IconSystem.Icon.MONITOR, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navHistoryBtn, IconSystem.Icon.HISTORY, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navProfileBtn, IconSystem.Icon.USER, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(logoutBtn, IconSystem.Icon.LOG_OUT, 16, IconSystem.COLOR_DANGER);

        IconSystem.applyToButton(ovRefreshBtn, IconSystem.Icon.REFRESH_CW, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(openTasksBtn, IconSystem.Icon.WRENCH, 15, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(openPmBtn, IconSystem.Icon.CALENDAR_CLOCK, 15, IconSystem.COLOR_PRIMARY);
        IconSystem.applyToButton(openEqBtn, IconSystem.Icon.MONITOR, 15, IconSystem.COLOR_PRIMARY);

        IconSystem.applyToButton(tasksFullDetailsBtn, IconSystem.Icon.EYE, 15, IconSystem.COLOR_PRIMARY);
        IconSystem.applyToButton(tasksRefreshBtn, IconSystem.Icon.REFRESH_CW, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(tasksResetBtn, IconSystem.Icon.X, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(startWorkBtn, IconSystem.Icon.PLAY, 14, IconSystem.COLOR_ACCENT);
        IconSystem.applyToButton(markCompletedBtn, IconSystem.Icon.CHECK_CIRCLE, 14, IconSystem.COLOR_ON_SUCCESS);
        IconSystem.applyToButton(saveProgressBtn, IconSystem.Icon.SAVE, 15, IconSystem.COLOR_ON_PRIMARY);

        IconSystem.applyToButton(eqSearchBtn, IconSystem.Icon.SEARCH, 15, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(eqResetBtn, IconSystem.Icon.X, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(pmRefreshBtn, IconSystem.Icon.REFRESH_CW, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(completePmBtn, IconSystem.Icon.CHECK_CIRCLE, 15, IconSystem.COLOR_ON_SUCCESS);
        IconSystem.applyToButton(historyRefreshBtn, IconSystem.Icon.REFRESH_CW, 15, IconSystem.COLOR_DEFAULT);

        IconSystem.applyToLabel(kpiAssignedLabel, IconSystem.Icon.USER_CHECK, 13, IconSystem.COLOR_WARNING);
        IconSystem.applyToLabel(kpiInProgressLabel, IconSystem.Icon.WRENCH, 13, IconSystem.COLOR_CYAN);
        IconSystem.applyToLabel(kpiResolvedLabel, IconSystem.Icon.CHECK_CIRCLE, 13, IconSystem.COLOR_SUCCESS);
        IconSystem.applyToLabel(kpiUrgentLabel, IconSystem.Icon.FLAG, 13, IconSystem.COLOR_DANGER);
        IconSystem.applyToLabel(kpiOverdueLabel, IconSystem.Icon.ALERT_TRIANGLE, 13, IconSystem.COLOR_DANGER);
        IconSystem.applyToLabel(kpiPmLabel, IconSystem.Icon.CALENDAR_CLOCK, 13, IconSystem.COLOR_ACCENT);

        IconSystem.applyToLabel(recentTasksTitleLabel, IconSystem.Icon.CLIPBOARD_LIST, 16, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(assignedQueueTitleLabel, IconSystem.Icon.WRENCH, 16, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(workLogTitleLabel, IconSystem.Icon.FILE_TEXT, 16, IconSystem.COLOR_CYAN);
        IconSystem.applyToLabel(eqDirectoryTitleLabel, IconSystem.Icon.MONITOR, 16, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(eqSpecsTitleLabel, IconSystem.Icon.LAYERS, 16, IconSystem.COLOR_CYAN);
        IconSystem.applyToLabel(pmCompleteTitleLabel, IconSystem.Icon.CHECK_CIRCLE, 16, IconSystem.COLOR_SUCCESS);
    }

    @FXML
    public void showOverview() {
        AccessControlService.requireTechnicianWithProfile();
        UiHelper.clearBanner(feedbackBanner);
        switchPane(overviewPane, navOverviewBtn);
        refreshAll();
    }

    @FXML
    public void showTasks() {
        AccessControlService.requireTechnicianWithProfile();
        UiHelper.clearBanner(feedbackBanner);
        switchPane(tasksPane, navTasksBtn);
        loadAssignedTasks();
    }

    @FXML
    public void showEquipment() {
        AccessControlService.requireTechnicianWithProfile();
        UiHelper.clearBanner(feedbackBanner);
        switchPane(equipmentPane, navEquipmentBtn);
        loadEquipment();
    }

    @FXML
    public void showPreventive() {
        AccessControlService.requireTechnicianWithProfile();
        UiHelper.clearBanner(feedbackBanner);
        switchPane(preventivePane, navPreventiveBtn);
        loadPreventiveTasks();
    }

    @FXML
    public void showHistory() {
        AccessControlService.requireTechnicianWithProfile();
        UiHelper.clearBanner(feedbackBanner);
        switchPane(historyPane, navHistoryBtn);
        loadHistory();
    }

    @FXML
    public void showProfile() {
        AccessControlService.requireTechnicianWithProfile();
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
            signedInUserLabel.setText(current.getFullName());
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
        AccessControlService.requireTechnicianWithProfile();
        loadOverview();
        loadAssignedTasks();
        loadEquipment();
        loadPreventiveTasks();
        loadHistory();
    }

    @FXML
    public void handleStartSelectedWork() {
        AccessControlService.requireTechnicianWithProfile();
        UiHelper.clearBanner(feedbackBanner);
        MaintenanceRequest selected = assignedTasksTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.showErrorBanner(feedbackBanner, "Select an assigned task first.");
            return;
        }
        try {
            maintenanceService.updateMyAssignedRequestStatus(selected.getId(), "In Progress");
            refreshAll();
            UiHelper.showSuccessBanner(feedbackBanner, "Request #" + selected.getId() + " is now In Progress.");
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }

    @FXML
    public void handleMarkTaskCompleted() {
        taskUpdateStatusCombo.setValue("Resolved");
        handleSaveTaskProgress();
    }

    @FXML
    public void handleSaveTaskProgress() {
        AccessControlService.requireTechnicianWithProfile();
        UiHelper.clearBanner(feedbackBanner);
        MaintenanceRequest selected = assignedTasksTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.showErrorBanner(feedbackBanner, "Please select one of your assigned maintenance tasks.");
            return;
        }

        String newStatus = taskUpdateStatusCombo.getValue();
        if (newStatus == null || newStatus.isBlank()) {
            UiHelper.showErrorBanner(feedbackBanner, "Please choose a status (Assigned, In Progress, or Resolved).");
            return;
        }

        try {
            String notes = repairNotesArea.getText();
            if ("Resolved".equals(newStatus) && (notes == null || notes.isBlank())) {
                throw new IllegalArgumentException("Please enter work performed / repair notes before marking a task Resolved.");
            }
            double cost = parseCost(repairCostField.getText());
            String reqNote = requesterNoteField.getText();

            maintenanceService.updateMyAssignedRequestStatus(selected.getId(), newStatus, reqNote);

            boolean hasWorkDetails = hasText(notes)
                    || hasText(findingsField.getText())
                    || hasText(diagnosisField.getText())
                    || hasText(partsUsedField.getText())
                    || cost > 0;
            if (hasWorkDetails) {
                MaintenanceRecord record = new MaintenanceRecord(
                        selected.getId(),
                        null,
                        !hasText(notes) ? "Inspection / status update: " + newStatus : notes.trim(),
                        LocalDate.now(),
                        cost
                );
                record.setInspectionFindings(findingsField.getText());
                record.setFaultDiagnosis(diagnosisField.getText());
                record.setPartsUsed(partsUsedField.getText());
                record.setRequesterNotes(reqNote);
                maintenanceService.addRepairRecord(record);
            }

            clearWorkLogForm();
            refreshAll();
            UiHelper.showSuccessBanner(feedbackBanner,
                    "Maintenance request #" + selected.getId() + " updated to " + newStatus + ".");
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }

    @FXML
    public void handleViewTaskDetails() {
        MaintenanceRequest selected = assignedTasksTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.showErrorBanner(feedbackBanner, "Select a task to view full details.");
            return;
        }
        try {
            List<MaintenanceRecord> records = maintenanceService.getRecordsForRequest(selected.getId());
            StringBuilder sb = new StringBuilder();
            sb.append("Request #").append(selected.getId()).append(" — ").append(selected.getEquipmentName()).append("\n");
            sb.append("Fault Title: ").append(selected.getFaultTitle().isBlank() ? "-" : selected.getFaultTitle()).append("\n");
            sb.append("Location: ").append(selected.getLocation().isBlank() ? "-" : selected.getLocation()).append("\n");
            sb.append("Priority: ").append(selected.getPriority()).append(" | Status: ").append(selected.getStatus()).append("\n");
            sb.append("Requested: ").append(selected.getRequestDate())
                    .append(" | Due: ").append(selected.getDueDate() != null ? selected.getDueDate() : "-").append("\n\n");
            sb.append("Problem Description:\n").append(selected.getProblemDescription()).append("\n\n");
            sb.append("--- Repair History (").append(records.size()).append(") ---\n");
            for (MaintenanceRecord r : records) {
                sb.append(String.format("%s: %s (Diagnosis: %s | Parts: %s | Cost: $%.2f)%n",
                        r.getCompletionDate(), r.getActionTaken(),
                        r.getFaultDiagnosis().isBlank() ? "-" : r.getFaultDiagnosis(),
                        r.getPartsUsed().isBlank() ? "-" : r.getPartsUsed(),
                        r.getCost()));
            }
            UiHelper.showDetailDialog("Assigned Task Details", "Request #" + selected.getId(), sb.toString());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Error loading details: " + e.getMessage());
        }
    }

    @FXML
    public void handleCompletePreventiveTask() {
        AccessControlService.requireTechnicianWithProfile();
        UiHelper.clearBanner(feedbackBanner);
        PreventiveMaintenanceLog selected = pmTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.showErrorBanner(feedbackBanner, "Select a scheduled preventive maintenance task first.");
            return;
        }
        if ("Completed".equalsIgnoreCase(selected.getStatus())) {
            UiHelper.showErrorBanner(feedbackBanner, "This preventive maintenance task is already completed.");
            return;
        }
        try {
            pmService.markPreventiveCompleted(
                    selected.getId(),
                    selected.getEquipmentId(),
                    null,
                    pmSummaryField.getText(),
                    pmNotesArea.getText(),
                    parseCost(pmCostField.getText()),
                    LocalDate.now()
            );
            pmSummaryField.clear();
            pmNotesArea.clear();
            pmCostField.clear();
            refreshAll();
            UiHelper.showSuccessBanner(feedbackBanner, "Preventive maintenance #" + selected.getId() + " marked completed.");
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }

    @FXML
    public void handleEquipmentSearch() {
        AccessControlService.requireTechnicianWithProfile();
        loadEquipment();
    }

    @FXML
    public void handleClearEquipmentSearch() {
        AccessControlService.requireTechnicianWithProfile();
        equipmentSearchField.clear();
        equipmentCategoryFilterCombo.setValue("All");
        loadEquipment();
    }

    @FXML
    public void handleClearTaskFilters() {
        taskSearchField.clear();
        taskStatusFilterCombo.setValue("All");
        taskPriorityFilterCombo.setValue("All");
        loadAssignedTasks();
    }

    @FXML
    public void handleLogout() {
        if (MainApp.showConfirmation("Confirm Logout", "Are you sure you want to log out of SIT EquipmentCare?")) {
            MainApp.logout();
        }
    }

    private void configureTables() {
        ovIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        ovEquipCol.setCellValueFactory(cell -> cell.getValue().equipmentNameProperty());
        ovProblemCol.setCellValueFactory(cell -> cell.getValue().problemDescriptionProperty());
        ovPriorityCol.setCellValueFactory(cell -> cell.getValue().priorityProperty());
        ovPriorityCol.setCellFactory(UiHelper.badgeCellFactory());
        ovDateCol.setCellValueFactory(cell -> cell.getValue().requestDateProperty());
        ovStatusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        ovStatusCol.setCellFactory(UiHelper.badgeCellFactory());
        overviewTasksTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        overviewTasksTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.WRENCH,
                "No Assigned Tasks", "Assigned maintenance requests will appear here."));

        taskIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        taskEquipCol.setCellValueFactory(cell -> cell.getValue().equipmentNameProperty());
        taskProblemCol.setCellValueFactory(cell -> cell.getValue().problemDescriptionProperty());
        taskPriorityCol.setCellValueFactory(cell -> cell.getValue().priorityProperty());
        taskPriorityCol.setCellFactory(UiHelper.badgeCellFactory());
        taskDateCol.setCellValueFactory(cell -> cell.getValue().requestDateProperty());
        taskDueCol.setCellValueFactory(cell -> cell.getValue().dueDateProperty());
        taskStatusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        taskStatusCol.setCellFactory(UiHelper.badgeCellFactory());
        if (taskActionsCol != null) {
            taskActionsCol.setCellFactory(col -> new TableCell<>() {
                private final Button viewBtn = IconSystem.createIconActionButton(
                        IconSystem.Icon.EYE, "View Full Details", "table-action-btn-accent", () -> {
                            MaintenanceRequest item = getTableRow() != null ? getTableRow().getItem() : null;
                            if (item != null) {
                                assignedTasksTable.getSelectionModel().select(item);
                                handleViewTaskDetails();
                            }
                        });
                private final Button startBtn = IconSystem.createIconActionButton(
                        IconSystem.Icon.PLAY, "Start Work", "table-action-btn-success", () -> {
                            MaintenanceRequest item = getTableRow() != null ? getTableRow().getItem() : null;
                            if (item != null) {
                                assignedTasksTable.getSelectionModel().select(item);
                                handleStartSelectedWork();
                            }
                        });
                private final HBox box = new HBox(5, viewBtn, startBtn);

                {
                    box.setAlignment(Pos.CENTER);
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                        setGraphic(null);
                    } else {
                        MaintenanceRequest req = getTableRow().getItem();
                        boolean canStart = "Assigned".equalsIgnoreCase(req.getStatus());
                        startBtn.setVisible(canStart);
                        startBtn.setManaged(canStart);
                        setGraphic(box);
                    }
                }
            });
        }
        assignedTasksTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        assignedTasksTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.SEARCH,
                "No Matching Tasks", "No assigned tasks match this filter."));

        eqIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        eqNameCol.setCellValueFactory(cell -> cell.getValue().nameProperty());
        eqCategoryCol.setCellValueFactory(cell -> cell.getValue().categoryProperty());
        eqSerialCol.setCellValueFactory(cell -> cell.getValue().serialNumberProperty());
        eqLocationCol.setCellValueFactory(cell -> cell.getValue().locationProperty());
        eqConditionCol.setCellValueFactory(cell -> cell.getValue().conditionProperty());
        eqConditionCol.setCellFactory(UiHelper.badgeCellFactory());
        eqStatusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        eqStatusCol.setCellFactory(UiHelper.badgeCellFactory());
        equipmentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        equipmentTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.MONITOR,
                "No Equipment Found", "Try clearing your search or category filter."));

        pmIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        pmEquipCol.setCellValueFactory(cell -> cell.getValue().equipmentNameProperty());
        pmLocationCol.setCellValueFactory(cell -> cell.getValue().equipmentLocationProperty());
        pmSchedCol.setCellValueFactory(cell -> cell.getValue().scheduledDateProperty());
        pmSummaryCol.setCellValueFactory(cell -> cell.getValue().summaryProperty());
        pmStatusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        pmStatusCol.setCellFactory(UiHelper.badgeCellFactory());
        pmTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        pmTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.CALENDAR_CLOCK,
                "No Preventive Schedules", "Scheduled preventive maintenance assigned to you will appear here."));

        histIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        histReqIdCol.setCellValueFactory(cell -> cell.getValue().requestIdProperty());
        histEquipCol.setCellValueFactory(cell -> cell.getValue().equipmentNameProperty());
        histActionCol.setCellValueFactory(cell -> cell.getValue().actionTakenProperty());
        histPartsCol.setCellValueFactory(cell -> cell.getValue().partsUsedProperty());
        histDateCol.setCellValueFactory(cell -> cell.getValue().completionDateProperty());
        histCostCol.setCellValueFactory(cell -> cell.getValue().costProperty());
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        historyTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.HISTORY,
                "No Repair History Yet", "Completed repairs logged under your account will appear here."));
    }

    private void configureFilters() {
        taskStatusFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "Assigned", "In Progress", "Resolved"
        ));
        taskStatusFilterCombo.setValue("All");
        taskStatusFilterCombo.setOnAction(event -> loadAssignedTasks());

        taskPriorityFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "Low", "Medium", "High", "Critical"
        ));
        taskPriorityFilterCombo.setValue("All");
        taskPriorityFilterCombo.setOnAction(event -> loadAssignedTasks());
        taskSearchField.setOnAction(event -> loadAssignedTasks());

        taskUpdateStatusCombo.setItems(FXCollections.observableArrayList(
                "Assigned", "In Progress", "Resolved"
        ));

        List<String> cats = new ArrayList<>();
        cats.add("All");
        cats.addAll(settingsService.getEquipmentCategories());
        equipmentCategoryFilterCombo.setItems(FXCollections.observableArrayList(cats));
        equipmentCategoryFilterCombo.setValue("All");
        equipmentCategoryFilterCombo.setOnAction(event -> loadEquipment());
    }

    private void showSelectedEquipmentDetails(Equipment selected) {
        StringBuilder sb = new StringBuilder();
        sb.append("ID: #").append(selected.getId()).append("\n")
                .append("Name: ").append(selected.getName()).append("\n")
                .append("Category: ").append(selected.getCategory()).append("\n")
                .append("Serial No.: ").append(selected.getSerialNumber()).append("\n")
                .append("Model / Make: ").append(selected.getModel().isBlank() ? "-" : selected.getModel())
                .append(" / ").append(selected.getManufacturer().isBlank() ? "-" : selected.getManufacturer()).append("\n")
                .append("Location: ").append(selected.getLocation()).append("\n")
                .append("Condition: ").append(selected.getCondition()).append("\n")
                .append("Status: ").append(selected.getStatus()).append("\n")
                .append("Last / Next PM: ")
                .append(selected.getLastMaintenanceDate() != null ? selected.getLastMaintenanceDate() : "N/A")
                .append(" -> ")
                .append(selected.getNextMaintenanceDate() != null ? selected.getNextMaintenanceDate() : "N/A");
        try {
            List<MaintenanceRecord> hist = maintenanceService.getRecordsForEquipment(selected.getId());
            sb.append("\n\nRecent Repair Logs: ").append(hist.size());
            int max = Math.min(3, hist.size());
            for (int i = 0; i < max; i++) {
                MaintenanceRecord r = hist.get(i);
                sb.append("\n• ").append(r.getCompletionDate()).append(": ").append(r.getActionTaken());
            }
        } catch (SQLException ignored) {
        }
        eqDetailLabel.setText(sb.toString());
    }

    private void loadOverview() {
        try {
            List<MaintenanceRequest> allMine = maintenanceService.getRequestsForCurrentUser("All");
            int overdueDays = settingsService.getOverdueDaysThreshold();
            long assigned = allMine.stream().filter(r -> "Assigned".equals(r.getStatus())).count();
            long inProgress = allMine.stream().filter(r -> "In Progress".equals(r.getStatus())).count();
            long resolved = allMine.stream().filter(r -> "Resolved".equals(r.getStatus())).count();
            long urgent = allMine.stream()
                    .filter(r -> !r.isClosed() && ("High".equals(r.getPriority()) || "Critical".equals(r.getPriority())))
                    .count();
            long overdue = allMine.stream().filter(r -> r.isOverdue(overdueDays)).count();
            long scheduledPm = pmService.getAllLogs().stream()
                    .filter(l -> "Scheduled".equalsIgnoreCase(l.getStatus())).count();

            assignedCountLabel.setText(String.valueOf(assigned));
            inProgressCountLabel.setText(String.valueOf(inProgress));
            resolvedCountLabel.setText(String.valueOf(resolved));
            if (urgentCountLabel != null) {
                urgentCountLabel.setText(String.valueOf(urgent));
            }
            if (overdueCountLabel != null) {
                overdueCountLabel.setText(String.valueOf(overdue));
            }
            if (pmCountLabel != null) {
                pmCountLabel.setText(String.valueOf(scheduledPm));
            }

            List<MaintenanceRequest> recent = allMine.size() > 10 ? allMine.subList(0, 10) : allMine;
            overviewTasksTable.setItems(FXCollections.observableArrayList(recent));
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load technician overview: " + e.getMessage());
        }
    }

    private void loadAssignedTasks() {
        try {
            String query = taskSearchField == null || taskSearchField.getText() == null
                    ? "" : taskSearchField.getText().trim().toLowerCase(Locale.ROOT);
            String priority = taskPriorityFilterCombo == null ? "All" : taskPriorityFilterCombo.getValue();

            List<MaintenanceRequest> tasks = maintenanceService.getRequestsForCurrentUser(taskStatusFilterCombo.getValue())
                    .stream()
                    .filter(r -> priority == null || "All".equals(priority) || priority.equalsIgnoreCase(r.getPriority()))
                    .filter(r -> query.isEmpty()
                            || String.valueOf(r.getId()).contains(query)
                            || safeLower(r.getEquipmentName()).contains(query)
                            || safeLower(r.getProblemDescription()).contains(query)
                            || safeLower(r.getFaultTitle()).contains(query)
                            || safeLower(r.getLocation()).contains(query))
                    .toList();
            assignedTasksTable.setItems(FXCollections.observableArrayList(tasks));
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load assigned tasks: " + e.getMessage());
        }
    }

    private void loadEquipment() {
        try {
            String cat = equipmentCategoryFilterCombo != null ? equipmentCategoryFilterCombo.getValue() : "All";
            List<Equipment> list = equipmentService.searchEquipmentFiltered(
                    equipmentSearchField.getText(), cat, "All", "All", null);
            equipmentTable.setItems(FXCollections.observableArrayList(list));
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load equipment details: " + e.getMessage());
        }
    }

    private void loadPreventiveTasks() {
        try {
            pmTable.setItems(FXCollections.observableArrayList(pmService.getAllLogs()));
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load preventive schedules: " + e.getMessage());
        }
    }

    private void loadHistory() {
        try {
            List<MaintenanceRecord> records = maintenanceService.getMyRepairRecords();
            historyTable.setItems(FXCollections.observableArrayList(records));
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load repair history: " + e.getMessage());
        }
    }

    private double parseCost(String costText) {
        if (costText == null || costText.isBlank()) {
            return 0.0;
        }
        try {
            double cost = Double.parseDouble(costText.trim());
            if (!Double.isFinite(cost) || cost < 0) {
                throw new IllegalArgumentException("Repair cost must be a non-negative finite number.");
            }
            return cost;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid numeric repair cost (e.g., 20.00).");
        }
    }

    private void bindWorkLogToTask(MaintenanceRequest task) {
        if (workLogTaskId != null && workLogTaskId == task.getId()) {
            return;
        }
        if (workLogTaskId != null) {
            clearWorkLogForm();
        }
        workLogTaskId = task.getId();
        requesterNoteField.setText(task.getResolutionSummary());
    }

    private void clearWorkLogForm() {
        findingsField.clear();
        diagnosisField.clear();
        repairNotesArea.clear();
        partsUsedField.clear();
        requesterNoteField.clear();
        repairCostField.clear();
        workLogTaskId = null;
    }

    private static boolean hasText(String text) {
        return text != null && !text.isBlank();
    }

    private static String safeLower(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }

    private void switchPane(VBox targetPane, Button activeButton) {
        for (VBox pane : List.of(overviewPane, tasksPane, equipmentPane, preventivePane, historyPane, profilePane)) {
            boolean show = pane == targetPane;
            pane.setVisible(show);
            pane.setManaged(show);
        }
        for (Button btn : List.of(navOverviewBtn, navTasksBtn, navEquipmentBtn, navPreventiveBtn, navHistoryBtn, navProfileBtn)) {
            btn.getStyleClass().remove("nav-button-active");
        }
        if (!activeButton.getStyleClass().contains("nav-button-active")) {
            activeButton.getStyleClass().add("nav-button-active");
        }
        if (breadcrumbLabel != null) {
            breadcrumbLabel.setText(activeButton.getText());
        }
        UiHelper.playSubtleEntrance(targetPane);
    }
}
