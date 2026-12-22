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

/**
 * Role-specific workspace controller for TECHNICIAN users.
 * Strictly scopes tasks and repair logs to the authenticated technician's linked profile.
 *
 * <p>The workspace has six panes, and only one is visible at a time:</p>
 * <ul>
 *   <li><strong>Overview:</strong> KPI values and a short task list.</li>
 *   <li><strong>Tasks:</strong> assigned requests, with a form for updating status and logging work.</li>
 *   <li><strong>Equipment:</strong> a searchable, read-only equipment directory.</li>
 *   <li><strong>Preventive:</strong> preventive maintenance tasks and their completion form.</li>
 *   <li><strong>History:</strong> the technician's own repair records.</li>
 *   <li><strong>Profile:</strong> the shared profile screen.</li>
 * </ul>
 *
 * <p>Access is checked with {@link AccessControlService#requireTechnicianWithProfile()} on
 * initialization, on navigation and before changes are saved. Most outcomes are reported in a
 * feedback banner.</p>
 *
 * @see MaintenanceService
 * @see EquipmentService
 * @see TechnicianService
 * @see PreventiveMaintenanceService
 * @see SettingsService
 */
public class TechnicianDashboardController {

    /** Sidebar container that holds the brand logo. */
    @FXML private StackPane sidebarLogoContainer;
    /** Sidebar button for the overview pane. */
    @FXML private Button navOverviewBtn;
    /** Sidebar button for the assigned tasks pane. */
    @FXML private Button navTasksBtn;
    /** Sidebar button for the equipment pane. */
    @FXML private Button navEquipmentBtn;
    /** Sidebar button for the preventive maintenance pane. */
    @FXML private Button navPreventiveBtn;
    /** Sidebar button for the repair history pane. */
    @FXML private Button navHistoryBtn;
    /** Sidebar button for the profile pane. */
    @FXML private Button navProfileBtn;
    /** Button that starts the logout flow. */
    @FXML private Button logoutBtn;
    /** Overview button for refreshing the data. */
    @FXML private Button ovRefreshBtn;
    /** Overview shortcut for the assigned tasks. */
    @FXML private Button openTasksBtn;
    /** Overview shortcut for preventive maintenance. */
    @FXML private Button openPmBtn;
    /** Overview shortcut for the equipment directory. */
    @FXML private Button openEqBtn;
    /** Button for viewing the selected task's full details. */
    @FXML private Button tasksFullDetailsBtn;
    /** Button for refreshing the assigned tasks. */
    @FXML private Button tasksRefreshBtn;
    /** Button for resetting the task search and filters. */
    @FXML private Button tasksResetBtn;
    /** Button for starting work on the selected task. */
    @FXML private Button startWorkBtn;
    /** Button for marking the selected task as resolved. */
    @FXML private Button markCompletedBtn;
    /** Button for saving the work log form. */
    @FXML private Button saveProgressBtn;
    /** Button for running the equipment search. */
    @FXML private Button eqSearchBtn;
    /** Button for resetting the equipment search and filter. */
    @FXML private Button eqResetBtn;
    /** Button for refreshing the preventive maintenance tasks. */
    @FXML private Button pmRefreshBtn;
    /** Button for completing the selected preventive maintenance task. */
    @FXML private Button completePmBtn;
    /** Button for refreshing the repair history. */
    @FXML private Button historyRefreshBtn;
    /** Caption of the assigned tasks KPI card. */
    @FXML private Label kpiAssignedLabel;
    /** Caption of the in-progress tasks KPI card. */
    @FXML private Label kpiInProgressLabel;
    /** Caption of the resolved tasks KPI card. */
    @FXML private Label kpiResolvedLabel;
    /** Caption of the urgent tasks KPI card. */
    @FXML private Label kpiUrgentLabel;
    /** Caption of the overdue tasks KPI card. */
    @FXML private Label kpiOverdueLabel;
    /** Caption of the preventive maintenance KPI card. */
    @FXML private Label kpiPmLabel;
    /** Title of the recent tasks section. */
    @FXML private Label recentTasksTitleLabel;
    /** Title of the assigned tasks section. */
    @FXML private Label assignedQueueTitleLabel;
    /** Title of the work log form. */
    @FXML private Label workLogTitleLabel;
    /** Title of the equipment directory section. */
    @FXML private Label eqDirectoryTitleLabel;
    /** Title of the equipment details section. */
    @FXML private Label eqSpecsTitleLabel;
    /** Title of the preventive maintenance completion form. */
    @FXML private Label pmCompleteTitleLabel;
    /** Sidebar container for the user's avatar. */
    @FXML private StackPane sidebarAvatarContainer;
    /** Top bar container for the user's avatar. */
    @FXML private StackPane headerAvatarContainer;
    /** Title of the pane currently on screen. */
    @FXML private Label breadcrumbLabel;
    /** Current date shown in the top bar. */
    @FXML private Label topDateLabel;
    /** Full name of the signed-in user in the top bar. */
    @FXML private Label topUserNameLabel;
    /** Switches the application theme. */
    @FXML private Button themeToggleBtn;
    /** Full name of the signed-in user in the sidebar. */
    @FXML private Label signedInUserLabel;
    /** Specialization and availability of the signed-in technician. */
    @FXML private Label specializationLabel;
    /** Banner that shows success and error messages. */
    @FXML private Label feedbackBanner;

    /** Pane with the KPI values and recent tasks. */
    @FXML private VBox overviewPane;
    /** Pane with the assigned tasks and the work log form. */
    @FXML private VBox tasksPane;
    /** Pane with the equipment directory. */
    @FXML private VBox equipmentPane;
    /** Pane with the preventive maintenance tasks. */
    @FXML private VBox preventivePane;
    /** Pane with the technician's repair history. */
    @FXML private VBox historyPane;
    /** Pane that contains the profile screen. */
    @FXML private VBox profilePane;
    /** Container inside the profile pane that receives the loaded profile view. */
    @FXML private StackPane profileHost;

    /** Number of tasks with the status "Assigned". */
    @FXML private Label assignedCountLabel;
    /** Number of tasks with the status "In Progress". */
    @FXML private Label inProgressCountLabel;
    /** Number of tasks with the status "Resolved". */
    @FXML private Label resolvedCountLabel;
    /** Number of open tasks with "High" or "Critical" priority. */
    @FXML private Label urgentCountLabel;
    /** Number of overdue tasks. */
    @FXML private Label overdueCountLabel;
    /** Number of preventive maintenance tasks with the status "Scheduled". */
    @FXML private Label pmCountLabel;

    /** Overview table showing up to 10 of the technician's tasks. */
    @FXML private TableView<MaintenanceRequest> overviewTasksTable;
    /** Request ID column of the overview table. */
    @FXML private TableColumn<MaintenanceRequest, Number> ovIdCol;
    /** Equipment name column of the overview table. */
    @FXML private TableColumn<MaintenanceRequest, String> ovEquipCol;
    /** Problem description column of the overview table. */
    @FXML private TableColumn<MaintenanceRequest, String> ovProblemCol;
    /** Priority column of the overview table, rendered as a badge. */
    @FXML private TableColumn<MaintenanceRequest, String> ovPriorityCol;
    /** Request date column of the overview table. */
    @FXML private TableColumn<MaintenanceRequest, LocalDate> ovDateCol;
    /** Status column of the overview table, rendered as a badge. */
    @FXML private TableColumn<MaintenanceRequest, String> ovStatusCol;

    /** Free-text search input for assigned tasks. */
    @FXML private TextField taskSearchField;
    /** Task status filter; "All" is the default. */
    @FXML private ComboBox<String> taskStatusFilterCombo;
    /** Task priority filter; "All" is the default. */
    @FXML private ComboBox<String> taskPriorityFilterCombo;
    /** Table of assigned tasks matching the current search and filters. */
    @FXML private TableView<MaintenanceRequest> assignedTasksTable;
    /** Request ID column of the tasks table. */
    @FXML private TableColumn<MaintenanceRequest, Number> taskIdCol;
    /** Equipment name column of the tasks table. */
    @FXML private TableColumn<MaintenanceRequest, String> taskEquipCol;
    /** Problem description column of the tasks table. */
    @FXML private TableColumn<MaintenanceRequest, String> taskProblemCol;
    /** Priority column of the tasks table, rendered as a badge. */
    @FXML private TableColumn<MaintenanceRequest, String> taskPriorityCol;
    /** Request date column of the tasks table. */
    @FXML private TableColumn<MaintenanceRequest, LocalDate> taskDateCol;
    /** Due date column of the tasks table. */
    @FXML private TableColumn<MaintenanceRequest, LocalDate> taskDueCol;
    /** Status column of the tasks table, rendered as a badge. */
    @FXML private TableColumn<MaintenanceRequest, String> taskStatusCol;
    /** Actions column containing the view-details and start-work buttons. */
    @FXML private TableColumn<MaintenanceRequest, Void> taskActionsCol;

    /** Equipment, request ID and fault title of the selected task. */
    @FXML private Label selectedTaskEquipLabel;
    /** Problem description and location of the selected task. */
    @FXML private Label selectedTaskProblemLabel;
    /** New status for the selected task. */
    @FXML private ComboBox<String> taskUpdateStatusCombo;
    /** Inspection findings input. */
    @FXML private TextField findingsField;
    /** Fault diagnosis input. */
    @FXML private TextField diagnosisField;
    /** Work performed input; required when resolving a task. */
    @FXML private TextArea repairNotesArea;
    /** Parts used input. */
    @FXML private TextField partsUsedField;
    /** Note for the requester; filled with the task's resolution summary on selection. */
    @FXML private TextField requesterNoteField;
    /** Repair cost input; blank means zero. */
    @FXML private TextField repairCostField;

    /** Free-text search input for equipment. */
    @FXML private TextField equipmentSearchField;
    /** Equipment category filter; "All" is the default. */
    @FXML private ComboBox<String> equipmentCategoryFilterCombo;
    /** Table of equipment matching the current search and filter. */
    @FXML private TableView<Equipment> equipmentTable;
    /** Equipment ID column. */
    @FXML private TableColumn<Equipment, Number> eqIdCol;
    /** Equipment name column. */
    @FXML private TableColumn<Equipment, String> eqNameCol;
    /** Equipment category column. */
    @FXML private TableColumn<Equipment, String> eqCategoryCol;
    /** Serial number column. */
    @FXML private TableColumn<Equipment, String> eqSerialCol;
    /** Equipment location column. */
    @FXML private TableColumn<Equipment, String> eqLocationCol;
    /** Equipment condition column, rendered as a badge. */
    @FXML private TableColumn<Equipment, String> eqConditionCol;
    /** Equipment status column, rendered as a badge. */
    @FXML private TableColumn<Equipment, String> eqStatusCol;
    /** Details and recent repairs of the selected equipment. */
    @FXML private Label eqDetailLabel;

    /** Table of preventive maintenance tasks. */
    @FXML private TableView<PreventiveMaintenanceLog> pmTable;
    /** Preventive maintenance log ID column. */
    @FXML private TableColumn<PreventiveMaintenanceLog, Number> pmIdCol;
    /** Equipment name column of the preventive maintenance table. */
    @FXML private TableColumn<PreventiveMaintenanceLog, String> pmEquipCol;
    /** Equipment location column of the preventive maintenance table. */
    @FXML private TableColumn<PreventiveMaintenanceLog, String> pmLocationCol;
    /** Scheduled date column. */
    @FXML private TableColumn<PreventiveMaintenanceLog, LocalDate> pmSchedCol;
    /** Summary column of the preventive maintenance table. */
    @FXML private TableColumn<PreventiveMaintenanceLog, String> pmSummaryCol;
    /** Status column of the preventive maintenance table, rendered as a badge. */
    @FXML private TableColumn<PreventiveMaintenanceLog, String> pmStatusCol;
    /** Summary input for completing a preventive maintenance task. */
    @FXML private TextField pmSummaryField;
    /** Notes input for completing a preventive maintenance task. */
    @FXML private TextArea pmNotesArea;
    /** Cost input for completing a preventive maintenance task; blank means zero. */
    @FXML private TextField pmCostField;

    /** Table of the technician's own repair records. */
    @FXML private TableView<MaintenanceRecord> historyTable;
    /** Repair record ID column. */
    @FXML private TableColumn<MaintenanceRecord, Number> histIdCol;
    /** Related request ID column. */
    @FXML private TableColumn<MaintenanceRecord, Number> histReqIdCol;
    /** Equipment name column of the history table. */
    @FXML private TableColumn<MaintenanceRecord, String> histEquipCol;
    /** Action taken column. */
    @FXML private TableColumn<MaintenanceRecord, String> histActionCol;
    /** Parts used column. */
    @FXML private TableColumn<MaintenanceRecord, String> histPartsCol;
    /** Completion date column. */
    @FXML private TableColumn<MaintenanceRecord, LocalDate> histDateCol;
    /** Repair cost column. */
    @FXML private TableColumn<MaintenanceRecord, Number> histCostCol;

    /** Provides and updates the technician's tasks and repair records. */
    private final MaintenanceService maintenanceService = new MaintenanceService();
    /** Searches the equipment directory. */
    private final EquipmentService equipmentService = new EquipmentService();
    /** Provides the signed-in technician's profile. */
    private final TechnicianService technicianService = new TechnicianService();
    /** Provides and completes preventive maintenance tasks. */
    private final PreventiveMaintenanceService pmService = new PreventiveMaintenanceService();
    /** Provides the equipment categories and overdue threshold. */
    private final SettingsService settingsService = new SettingsService();

    /** ID of the task that the work log form belongs to, or {@code null} if it has no task yet. */
    private Integer workLogTaskId;

    /**
     * Initializes the workspace after the FXML fields have been injected.
     *
     * <p>Verifies technician access, fills in the branding and profile labels, configures the
     * tables and filters, registers the selection listeners, and then shows the overview with
     * fresh data. If the technician profile cannot be read, the technician ID is shown instead
     * of the specialization. Called automatically by {@link FXMLLoader}.</p>
     *
     * @throws SecurityException if the current user is not a technician with a linked profile
     */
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
    }

    /**
     * Toggles the theme of the current scene and updates the toggle button to match.
     */
    @FXML
    public void handleToggleTheme() {
        UiHelper.toggleTheme(overviewPane.getScene());
        UiHelper.configureThemeToggle(themeToggleBtn, overviewPane.getScene());
    }

    /**
     * Applies icons to the navigation buttons, action buttons, KPI captions and section titles.
     */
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

    /**
     * Shows the overview pane, clears the feedback banner and refreshes the data of the workspace.
     *
     * @throws SecurityException if the current user is not a technician with a linked profile
     */
    @FXML
    public void showOverview() {
        AccessControlService.requireTechnicianWithProfile();
        UiHelper.clearBanner(feedbackBanner);
        switchPane(overviewPane, navOverviewBtn);
        refreshAll();
    }

    /**
     * Shows the assigned tasks pane, clears the feedback banner and reloads the tasks.
     *
     * @throws SecurityException if the current user is not a technician with a linked profile
     */
    @FXML
    public void showTasks() {
        AccessControlService.requireTechnicianWithProfile();
        UiHelper.clearBanner(feedbackBanner);
        switchPane(tasksPane, navTasksBtn);
        loadAssignedTasks();
    }

    /**
     * Shows the equipment pane, clears the feedback banner and reloads the equipment directory.
     *
     * @throws SecurityException if the current user is not a technician with a linked profile
     */
    @FXML
    public void showEquipment() {
        AccessControlService.requireTechnicianWithProfile();
        UiHelper.clearBanner(feedbackBanner);
        switchPane(equipmentPane, navEquipmentBtn);
        loadEquipment();
    }

    /**
     * Shows the preventive maintenance pane, clears the feedback banner and reloads its tasks.
     *
     * @throws SecurityException if the current user is not a technician with a linked profile
     */
    @FXML
    public void showPreventive() {
        AccessControlService.requireTechnicianWithProfile();
        UiHelper.clearBanner(feedbackBanner);
        switchPane(preventivePane, navPreventiveBtn);
        loadPreventiveTasks();
    }

    /**
     * Shows the repair history pane, clears the feedback banner and reloads the records.
     *
     * @throws SecurityException if the current user is not a technician with a linked profile
     */
    @FXML
    public void showHistory() {
        AccessControlService.requireTechnicianWithProfile();
        UiHelper.clearBanner(feedbackBanner);
        switchPane(historyPane, navHistoryBtn);
        loadHistory();
    }

    /**
     * Shows the profile pane and loads a new profile view into it.
     *
     * <p>{@link #refreshProfileBadge()} is registered with the {@link ProfileController} as its
     * profile-updated callback. Loading failures are reported in the feedback banner.</p>
     *
     * @throws SecurityException if the current user is not a technician with a linked profile
     */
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

    /**
     * Updates the name labels and avatars from the signed-in user.
     *
     * <p>Does nothing if no user is signed in.</p>
     */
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

    /**
     * Reloads the overview, assigned tasks, equipment, preventive maintenance tasks and history.
     *
     * @throws SecurityException if the current user is not a technician with a linked profile
     */
    @FXML
    public void refreshAll() {
        AccessControlService.requireTechnicianWithProfile();
        loadOverview();
        loadAssignedTasks();
        loadEquipment();
        loadPreventiveTasks();
        loadHistory();
    }

    /**
     * Changes the selected task to "In Progress" and refreshes the workspace.
     *
     * <p>A missing selection and errors from the service are reported in the feedback banner.</p>
     *
     * @throws SecurityException if the current user is not a technician with a linked profile
     */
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

    /**
     * Sets the new status to "Resolved" and saves the work log form.
     *
     * <p>The same rules as {@link #handleSaveTaskProgress()} apply, so repair notes are required.</p>
     *
     * @throws SecurityException if the current user is not a technician with a linked profile
     */
    @FXML
    public void handleMarkTaskCompleted() {
        taskUpdateStatusCombo.setValue("Resolved");
        handleSaveTaskProgress();
    }

    /**
     * Saves the work log form for the selected task.
     *
     * <p>The steps are:</p>
     * <ol>
     *   <li>Check that a task and a status are chosen, that repair notes are given when the status
     *       is "Resolved", and that the cost is valid.</li>
     *   <li>Update the task's status and requester note.</li>
     *   <li>Add a repair record dated today if repair notes, findings, a diagnosis, parts or a
     *       cost above zero were entered.</li>
     *   <li>Clear the form and refresh the workspace.</li>
     * </ol>
     *
     * <p>Validation, access and database errors from these steps are reported in the feedback
     * banner, and the form keeps its values.</p>
     *
     * @throws SecurityException if the current user is not a technician with a linked profile
     */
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
            boolean hasWorkDetails = hasText(notes)
                    || hasText(findingsField.getText())
                    || hasText(diagnosisField.getText())
                    || hasText(partsUsedField.getText())
                    || cost > 0;

            maintenanceService.updateMyAssignedRequestStatus(selected.getId(), newStatus, reqNote);

            if (hasWorkDetails) {
                MaintenanceRecord record = new MaintenanceRecord(
                        selected.getId(),
                        null,
                        notes == null || notes.isBlank() ? "Inspection / status update: " + newStatus : notes.trim(),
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

    /**
     * Links the work log form to the selected task.
     *
     * <p>If the form belongs to a different task, it is cleared first so that its values cannot be
     * saved to the wrong task. Values are kept when the same task is selected again, for example
     * after the table is refreshed.</p>
     *
     * @param task the selected task; must not be {@code null}
     */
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

    /**
     * Clears the work log inputs and unlinks the form from its task.
     */
    private void clearWorkLogForm() {
        findingsField.clear();
        diagnosisField.clear();
        repairNotesArea.clear();
        partsUsedField.clear();
        requesterNoteField.clear();
        repairCostField.clear();
        workLogTaskId = null;
    }

    /**
     * Checks whether a text contains at least one non-blank character.
     *
     * @param text the text to check; may be {@code null}
     * @return {@code true} if the text is not {@code null} and not blank
     */
    private static boolean hasText(String text) {
        return text != null && !text.isBlank();
    }

    /**
     * Shows a dialog with the selected task's details and repair history.
     *
     * <p>A missing selection and database errors are reported in the feedback banner.</p>
     */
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

    /**
     * Marks the selected preventive maintenance task as completed today.
     *
     * <p>The summary, notes and cost are taken from the completion form, which is cleared on success.
     * A missing selection, a task that is already completed, an invalid cost and errors from the
     * service are reported in the feedback banner.</p>
     *
     * @throws SecurityException if the current user is not a technician with a linked profile
     */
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

    /**
     * Reloads the equipment table using the current search text and category.
     *
     * @throws SecurityException if the current user is not a technician with a linked profile
     */
    @FXML
    public void handleEquipmentSearch() {
        AccessControlService.requireTechnicianWithProfile();
        loadEquipment();
    }

    /**
     * Clears the equipment search, resets the category to "All" and reloads the table.
     *
     * @throws SecurityException if the current user is not a technician with a linked profile
     */
    @FXML
    public void handleClearEquipmentSearch() {
        AccessControlService.requireTechnicianWithProfile();
        equipmentSearchField.clear();
        equipmentCategoryFilterCombo.setValue("All");
        loadEquipment();
    }

    /**
     * Clears the task search, resets the status and priority filters to "All" and reloads the table.
     */
    @FXML
    public void handleClearTaskFilters() {
        taskSearchField.clear();
        taskStatusFilterCombo.setValue("All");
        taskPriorityFilterCombo.setValue("All");
        loadAssignedTasks();
    }

    /**
     * Asks for confirmation and logs the user out if they accept.
     */
    @FXML
    public void handleLogout() {
        if (MainApp.showConfirmation("Confirm Logout", "Are you sure you want to log out of EquipmentCare?")) {
            MainApp.logout();
        }
    }

    /**
     * Configures the columns, badges, resize policies and placeholders of all five tables.
     *
     * <p>The tasks table also receives its row buttons. The start-work button is shown only for tasks
     * with the status "Assigned".</p>
     */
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

    /**
     * Fills the filter and status choices and registers the listeners that reload the tables.
     *
     * <p>Every filter starts at "All". Equipment categories come from {@link SettingsService}.</p>
     */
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

    /**
     * Shows an equipment item's details and up to three repair logs in the details label.
     *
     * <p>If the repair logs cannot be read, the details are shown without them and no error is
     * reported.</p>
     *
     * @param selected the equipment to display; must not be {@code null}
     */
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

    /**
     * Reloads the KPI values and the overview table.
     *
     * <p>Urgent tasks are open tasks with "High" or "Critical" priority. Overdue tasks are decided by
     * {@link MaintenanceRequest#isOverdue(int)} with the threshold from {@link SettingsService}.
     * The table shows the first 10 tasks returned by the service. Database errors are reported in the feedback banner.</p>
     */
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

    /**
     * Reloads the tasks table using the current status, priority and search text.
     *
     * <p>The search ignores letter case and matches the request ID, equipment name, problem
     * description, fault title and location. Database errors are reported in the feedback banner.</p>
     */
    private void loadAssignedTasks() {
        try {
            String query = taskSearchField == null || taskSearchField.getText() == null
                    ? "" : taskSearchField.getText().trim().toLowerCase();
            String priority = taskPriorityFilterCombo == null ? "All" : taskPriorityFilterCombo.getValue();

            List<MaintenanceRequest> tasks = maintenanceService.getRequestsForCurrentUser(taskStatusFilterCombo.getValue())
                    .stream()
                    .filter(r -> priority == null || "All".equals(priority) || priority.equalsIgnoreCase(r.getPriority()))
                    .filter(r -> query.isEmpty()
                            || String.valueOf(r.getId()).contains(query)
                            || r.getEquipmentName().toLowerCase().contains(query)
                            || r.getProblemDescription().toLowerCase().contains(query)
                            || r.getFaultTitle().toLowerCase().contains(query)
                            || r.getLocation().toLowerCase().contains(query))
                    .toList();
            assignedTasksTable.setItems(FXCollections.observableArrayList(tasks));
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load assigned tasks: " + e.getMessage());
        }
    }

    /**
     * Reloads the equipment table using the current search text and category.
     *
     * <p>Database errors are reported in the feedback banner.</p>
     */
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

    /**
     * Reloads the preventive maintenance table with the logs returned by the service.
     *
     * <p>Database errors are reported in the feedback banner.</p>
     */
    private void loadPreventiveTasks() {
        try {
            pmTable.setItems(FXCollections.observableArrayList(pmService.getAllLogs()));
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load preventive schedules: " + e.getMessage());
        }
    }

    /**
     * Reloads the technician's own repair records.
     *
     * <p>Database errors are reported in the feedback banner.</p>
     */
    private void loadHistory() {
        try {
            List<MaintenanceRecord> records = maintenanceService.getMyRepairRecords();
            historyTable.setItems(FXCollections.observableArrayList(records));
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load repair history: " + e.getMessage());
        }
    }

    /**
     * Parses an optional cost.
     *
     * @param costText the text to parse; may be {@code null} or blank
     * @return the parsed cost, or {@code 0.0} if the text is {@code null} or blank
     * @throws IllegalArgumentException if the cost is negative or not a number
     */
    private double parseCost(String costText) {
        if (costText == null || costText.isBlank()) {
            return 0.0;
        }
        try {
            double cost = Double.parseDouble(costText.trim());
            if (cost < 0) {
                throw new IllegalArgumentException("Repair cost cannot be negative.");
            }
            return cost;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid numeric repair cost (e.g., 20.00).");
        }
    }

    /**
     * Shows one pane, hides the others, and updates the active button and breadcrumb.
     *
     * @param targetPane   the pane to show
     * @param activeButton the navigation button to highlight; its text becomes the breadcrumb
     */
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
