package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.database.Database;
import com.equipmentcare.model.MaintenanceRequest;
import com.equipmentcare.model.User;
import com.equipmentcare.model.Models.MaintenanceRequest;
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
import com.equipmentcare.util.OrbitalSpacecraft3D;
import com.equipmentcare.util.UiHelper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Main navigation shell and operations dashboard controller for ADMINISTRATOR
 * users.
 */
public class DashboardController {

    @FXML
    private StackPane sidebarLogoContainer;
    @FXML
    private Label brandSubtitleLabel;
    @FXML
    private Label breadcrumbLabel;
    @FXML
    private Label topDateLabel;
    @FXML
    private Label topUserNameLabel;
    @FXML
    private Label topRoleBadgeLabel;
    @FXML
    private Button navDashboardBtn;
    @FXML
    private Button navEquipmentBtn;
    @FXML
    private Button navMaintenanceBtn;
    @FXML
    private Button navPreventiveBtn;
    @FXML
    private Button navTechniciansBtn;
    @FXML
    private Button navUsersBtn;
    @FXML
    private Button navReportsBtn;
    @FXML
    private Button navSettingsBtn;
    @FXML
    private Button navProfileBtn;
    @FXML
    private Button logoutBtn;
    @FXML
    private Button manageAssetsBtn;
    @FXML
    private Button openQueueBtn;
    @FXML
    private Button refreshBtn;
    @FXML
    private Button reliabilityBtn;
    @FXML
    private StackPane sidebarAvatarContainer;
    @FXML
    private StackPane headerAvatarContainer;
    @FXML
    private Label signedInUserLabel;
    @FXML
    private Label dbPathLabel;

    @FXML
    private StackPane contentArea;
    @FXML
    private StackPane orbitalBackdropLayer;
    @FXML
    private VBox dashboardOverview;

    @FXML
    private Label kpiTotalEqLabel;
    @FXML
    private Label kpiPendingLabel;
    @FXML
    private Label kpiActiveLabel;
    @FXML
    private Label kpiTechsLabel;
    @FXML
    private Label kpiUnderMaintLabel;
    @FXML
    private Label kpiOverdueReqLabel;
    @FXML
    private Label kpiUpcomingPmLabel;
    @FXML
    private Label kpiOverduePmLabel;
    @FXML
    private Label eqChartTitleLabel;
    @FXML
    private Label reqChartTitleLabel;
    @FXML
    private Label eqCondChartTitleLabel;
    @FXML
    private Label techWorkloadChartTitleLabel;
    @FXML
    private Label recentActivityTitleLabel;

    @FXML
    private Label totalEquipmentLabel;
    @FXML
    private Label operationalEquipmentLabel;
    @FXML
    private Label pendingRequestsLabel;
    @FXML
    private Label activeRequestsLabel;
    @FXML
    private Label resolvedRequestsLabel;
    @FXML
    private Label availableTechniciansLabel;
    @FXML
    private Label totalTechniciansLabel;
    @FXML
    private Label overdueRequestsLabel;
    @FXML
    private Label upcomingPmLabel;
    @FXML
    private Label overduePmLabel;
    @FXML
    private Label underMaintenanceEqLabel;
    @FXML
    private PieChart equipmentStatusChart;
    @FXML
    private BarChart<String, Number> requestStatusChart;
    @FXML
    private BarChart<String, Number> equipmentConditionChart;
    @FXML
    private BarChart<String, Number> technicianWorkloadChart;

    @FXML
    private TableView<MaintenanceRequest> recentRequestsTable;
    @FXML
    private TableColumn<MaintenanceRequest, Number> reqIdCol;
    @FXML
    private TableColumn<MaintenanceRequest, String> reqEquipmentCol;
    @FXML
    private TableColumn<MaintenanceRequest, String> reqProblemCol;
    @FXML
    private TableColumn<MaintenanceRequest, String> reqPriorityCol;
    @FXML
    private TableColumn<MaintenanceRequest, LocalDate> reqDateCol;
    @FXML
    private TableColumn<MaintenanceRequest, String> reqTechnicianCol;
    @FXML
    private TableColumn<MaintenanceRequest, String> reqStatusCol;
    @FXML
    private TableColumn<MaintenanceRequest, Void> reqActionsCol;

    private final EquipmentService equipmentService = new EquipmentService();
    private final MaintenanceService maintenanceService = new MaintenanceService();
    private final TechnicianService technicianService = new TechnicianService();
    private final PreventiveMaintenanceService preventiveService = new PreventiveMaintenanceService();
    private final SettingsService settingsService = new SettingsService();

    @FXML
    public void initialize() {
        User admin = AccessControlService.requireAdmin();
 * Main navigation shell and operations dashboard controller for ADMINISTRATOR users.
 *
 * <p>This controller has two responsibilities:</p>
 * <ul>
 *   <li><strong>Navigation:</strong> loads each administrator screen into a shared content
 *       area and keeps the breadcrumb and active sidebar button in sync.</li>
 *   <li><strong>Dashboard:</strong> displays KPI values, charts and recent maintenance
 *       requests supplied by the service layer.</li>
 * </ul>
 *
 * <p>Access is checked with {@link AccessControlService#requireAdmin()} on initialization,
 * on navigation and on every dashboard refresh.</p>
 *
 * @see EquipmentService
 * @see MaintenanceService
 * @see TechnicianService
 * @see PreventiveMaintenanceService
 * @see SettingsService
 */
public class DashboardController {

    /** Sidebar container that holds the brand logo. */
    @FXML private StackPane sidebarLogoContainer;
    /** Institution name shown under the sidebar brand. */
    @FXML private Label brandSubtitleLabel;
    /** Title of the section currently on screen. */
    @FXML private Label breadcrumbLabel;
    /** Current date shown in the top bar. */
    @FXML private Label topDateLabel;
    /** Full name of the signed-in user in the top bar. */
    @FXML private Label topUserNameLabel;
    /** Role badge of the signed-in user in the top bar. */
    @FXML private Label topRoleBadgeLabel;
    /** Switches the application theme. */
    @FXML private Button themeToggleBtn;
    /** Sidebar button for the dashboard overview. */
    @FXML private Button navDashboardBtn;
    /** Sidebar button for the equipment screen. */
    @FXML private Button navEquipmentBtn;
    /** Sidebar button for the maintenance screen. */
    @FXML private Button navMaintenanceBtn;
    /** Sidebar button for the preventive maintenance screen. */
    @FXML private Button navPreventiveBtn;
    /** Sidebar button for the technicians screen. */
    @FXML private Button navTechniciansBtn;
    /** Sidebar button for the users screen. */
    @FXML private Button navUsersBtn;
    /** Sidebar button for the reports screen. */
    @FXML private Button navReportsBtn;
    /** Sidebar button for the settings screen. */
    @FXML private Button navSettingsBtn;
    /** Sidebar button for the profile screen. */
    @FXML private Button navProfileBtn;
    /** Button that starts the logout flow. */
    @FXML private Button logoutBtn;
    /** Dashboard shortcut for managing assets. */
    @FXML private Button manageAssetsBtn;
    /** Dashboard shortcut for the maintenance queue. */
    @FXML private Button openQueueBtn;
    /** Button for refreshing the dashboard. */
    @FXML private Button refreshBtn;
    /** Dashboard shortcut for reliability and preventive maintenance. */
    @FXML private Button reliabilityBtn;
    /** Sidebar container for the user's avatar. */
    @FXML private StackPane sidebarAvatarContainer;
    /** Top bar container for the user's avatar. */
    @FXML private StackPane headerAvatarContainer;
    /** Full name of the signed-in user in the sidebar. */
    @FXML private Label signedInUserLabel;
    /** File name of the database in use. */
    @FXML private Label dbPathLabel;

    /** Host pane whose content is replaced on navigation. */
    @FXML private StackPane contentArea;
    /** Root node of the dashboard overview, reused when returning to it. */
    @FXML private VBox dashboardOverview;

    /** Caption of the total equipment KPI card. */
    @FXML private Label kpiTotalEqLabel;
    /** Caption of the pending requests KPI card. */
    @FXML private Label kpiPendingLabel;
    /** Caption of the active requests KPI card. */
    @FXML private Label kpiActiveLabel;
    /** Caption of the technicians KPI card. */
    @FXML private Label kpiTechsLabel;
    /** Caption of the equipment under maintenance KPI card. */
    @FXML private Label kpiUnderMaintLabel;
    /** Caption of the overdue requests KPI card. */
    @FXML private Label kpiOverdueReqLabel;
    /** Caption of the upcoming preventive maintenance KPI card. */
    @FXML private Label kpiUpcomingPmLabel;
    /** Caption of the overdue preventive maintenance KPI card. */
    @FXML private Label kpiOverduePmLabel;
    /** Title of the equipment status chart. */
    @FXML private Label eqChartTitleLabel;
    /** Title of the request status chart. */
    @FXML private Label reqChartTitleLabel;
    /** Title of the equipment condition chart. */
    @FXML private Label eqCondChartTitleLabel;
    /** Title of the technician workload chart. */
    @FXML private Label techWorkloadChartTitleLabel;
    /** Title of the recent requests section. */
    @FXML private Label recentActivityTitleLabel;

    /** Total number of equipment items. */
    @FXML private Label totalEquipmentLabel;
    /** Summary of operational and out-of-service equipment. */
    @FXML private Label operationalEquipmentLabel;
    /** Number of pending requests. */
    @FXML private Label pendingRequestsLabel;
    /** Number of active requests (assigned plus in progress). */
    @FXML private Label activeRequestsLabel;
    /** Summary of assigned, in-progress and resolved requests. */
    @FXML private Label resolvedRequestsLabel;
    /** Number of available technicians. */
    @FXML private Label availableTechniciansLabel;
    /** Number of registered technicians. */
    @FXML private Label totalTechniciansLabel;
    /** Number of requests past the configured overdue threshold. */
    @FXML private Label overdueRequestsLabel;
    /** Number of equipment items with preventive maintenance due within 14 days. */
    @FXML private Label upcomingPmLabel;
    /** Number of equipment items with overdue preventive maintenance. */
    @FXML private Label overduePmLabel;
    /** Number of equipment items under maintenance. */
    @FXML private Label underMaintenanceEqLabel;

    /** Pie chart of equipment by status. */
    @FXML private PieChart equipmentStatusChart;
    /** Bar chart of maintenance requests by status. */
    @FXML private BarChart<String, Number> requestStatusChart;
    /** Bar chart of equipment by condition. */
    @FXML private BarChart<String, Number> equipmentConditionChart;
    /** Bar chart of active tasks per active technician. */
    @FXML private BarChart<String, Number> technicianWorkloadChart;

    /** Table of the most recent maintenance requests. */
    @FXML private TableView<MaintenanceRequest> recentRequestsTable;
    /** Request ID column. */
    @FXML private TableColumn<MaintenanceRequest, Number> reqIdCol;
    /** Equipment name column. */
    @FXML private TableColumn<MaintenanceRequest, String> reqEquipmentCol;
    /** Problem description column. */
    @FXML private TableColumn<MaintenanceRequest, String> reqProblemCol;
    /** Priority column, rendered as a badge. */
    @FXML private TableColumn<MaintenanceRequest, String> reqPriorityCol;
    /** Request date column. */
    @FXML private TableColumn<MaintenanceRequest, LocalDate> reqDateCol;
    /** Technician name column. */
    @FXML private TableColumn<MaintenanceRequest, String> reqTechnicianCol;
    /** Status column, rendered as a badge. */
    @FXML private TableColumn<MaintenanceRequest, String> reqStatusCol;
    /** Actions column containing the view-details button. */
    @FXML private TableColumn<MaintenanceRequest, Void> reqActionsCol;

    /** Provides equipment counts and breakdowns. */
    private final EquipmentService equipmentService = new EquipmentService();
    /** Provides maintenance request counts and lists. */
    private final MaintenanceService maintenanceService = new MaintenanceService();
    /** Provides technician counts and workload. */
    private final TechnicianService technicianService = new TechnicianService();
    /** Provides upcoming and overdue preventive maintenance. */
    private final PreventiveMaintenanceService preventiveService = new PreventiveMaintenanceService();
    /** Provides the institution name and overdue threshold. */
    private final SettingsService settingsService = new SettingsService();

    /**
     * Initializes the shell after the FXML fields have been injected.
     *
     * <p>Verifies administrator access, fills in the branding, profile and database labels,
     * configures the recent requests table, applies icons and the theme toggle, and then
     * loads the dashboard data. Called automatically by {@link FXMLLoader}.</p>
     *
     * @throws SecurityException if the current user is not an administrator
     */
    @FXML
    public void initialize() {
        AccessControlService.requireAdmin();

        if (sidebarLogoContainer != null) {
            sidebarLogoContainer.getChildren().setAll(MainApp.createBrandLogo(38));
        }
        if (orbitalBackdropLayer != null) {
            Node bgSatellite = OrbitalSpacecraft3D.createSpacecraftViewport(430, 300, false, 0.88);
            orbitalBackdropLayer.getChildren().setAll(bgSatellite);
        }
        if (brandSubtitleLabel != null) {
            brandSubtitleLabel.setText(settingsService.getInstitutionName());
        }
        refreshProfileBadge();
        dbPathLabel.setText("DB: " + Database.getDatabasePath().getFileName());

        reqIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        reqEquipmentCol.setCellValueFactory(cell -> cell.getValue().equipmentNameProperty());
        reqProblemCol.setCellValueFactory(cell -> cell.getValue().problemDescriptionProperty());
        reqPriorityCol.setCellValueFactory(cell -> cell.getValue().priorityProperty());
        reqPriorityCol.setCellFactory(UiHelper.badgeCellFactory());
        reqDateCol.setCellValueFactory(cell -> cell.getValue().requestDateProperty());
        reqTechnicianCol.setCellValueFactory(cell -> cell.getValue().technicianNameProperty());
        reqStatusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        reqStatusCol.setCellFactory(UiHelper.badgeCellFactory());
        if (reqActionsCol != null) {
            reqActionsCol.setCellFactory(col -> new TableCell<>() {
                private final Button viewBtn = IconSystem.createIconActionButton(
                        IconSystem.Icon.EYE, "View Request Details", "table-action-btn-accent", () -> {
                            MaintenanceRequest req = getTableRow() != null ? getTableRow().getItem() : null;
                            if (req != null) {
                                inspectRecentRequest(req);
                            }
                        });
                private final HBox box = new HBox(4, viewBtn);

                {
                    box.setAlignment(Pos.CENTER);
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    setGraphic(empty ? null : box);
                }
            });
        }

        recentRequestsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        recentRequestsTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.CLIPBOARD_LIST,
                "No Maintenance Requests", "Submitted requests will appear here in real time."));
        if (topDateLabel != null) {
            topDateLabel.setText(LocalDate.now().toString());
            IconSystem.applyToLabel(topDateLabel, IconSystem.Icon.CALENDAR_CLOCK, 14, IconSystem.COLOR_MUTED);
        }
        if (breadcrumbLabel != null) {
            breadcrumbLabel.setText("Operations Command Center");
        }

        applyIcons();
        refreshDashboard();
    }

        UiHelper.configureThemeToggle(themeToggleBtn, contentArea.getScene());
        refreshDashboard();
    }

    /**
     * Toggles the theme of the current scene and updates the toggle button to match.
     */
    @FXML
    public void handleToggleTheme() {
        UiHelper.toggleTheme(contentArea.getScene());
        UiHelper.configureThemeToggle(themeToggleBtn, contentArea.getScene());
    }

    /**
     * Applies icons to the navigation buttons, dashboard action buttons, KPI captions and section titles.
     */
    private void applyIcons() {
        IconSystem.applyToButton(navDashboardBtn, IconSystem.Icon.LAYOUT_DASHBOARD, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navEquipmentBtn, IconSystem.Icon.MONITOR, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navMaintenanceBtn, IconSystem.Icon.WRENCH, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navPreventiveBtn, IconSystem.Icon.CALENDAR_CLOCK, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navTechniciansBtn, IconSystem.Icon.USERS, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navUsersBtn, IconSystem.Icon.USER_COG, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navReportsBtn, IconSystem.Icon.BAR_CHART_3, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navSettingsBtn, IconSystem.Icon.SETTINGS, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(navProfileBtn, IconSystem.Icon.USER, 17, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(logoutBtn, IconSystem.Icon.LOG_OUT, 16, IconSystem.COLOR_DANGER);

        IconSystem.applyToButton(manageAssetsBtn, IconSystem.Icon.PLUS, 15, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(openQueueBtn, IconSystem.Icon.WRENCH, 15, IconSystem.COLOR_PRIMARY);
        IconSystem.applyToButton(refreshBtn, IconSystem.Icon.REFRESH_CW, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(reliabilityBtn, IconSystem.Icon.CALENDAR_CLOCK, 15, IconSystem.COLOR_DEFAULT);

        IconSystem.applyToLabel(kpiTotalEqLabel, IconSystem.Icon.MONITOR, 13, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(kpiPendingLabel, IconSystem.Icon.CLOCK, 13, IconSystem.COLOR_WARNING);
        IconSystem.applyToLabel(kpiActiveLabel, IconSystem.Icon.WRENCH, 13, IconSystem.COLOR_CYAN);
        IconSystem.applyToLabel(kpiTechsLabel, IconSystem.Icon.USERS, 13, IconSystem.COLOR_SUCCESS);

        IconSystem.applyToLabel(kpiUnderMaintLabel, IconSystem.Icon.ALERT_TRIANGLE, 13, IconSystem.COLOR_MUTED);
        IconSystem.applyToLabel(kpiOverdueReqLabel, IconSystem.Icon.ALERT_CIRCLE, 13, IconSystem.COLOR_DANGER);
        IconSystem.applyToLabel(kpiUpcomingPmLabel, IconSystem.Icon.CALENDAR_CLOCK, 13, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(kpiOverduePmLabel, IconSystem.Icon.ALERT_TRIANGLE, 13, IconSystem.COLOR_DANGER);

        IconSystem.applyToLabel(eqChartTitleLabel, IconSystem.Icon.MONITOR, 16, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(reqChartTitleLabel, IconSystem.Icon.BAR_CHART_3, 16, IconSystem.COLOR_CYAN);
        IconSystem.applyToLabel(eqCondChartTitleLabel, IconSystem.Icon.SHIELD, 16, IconSystem.COLOR_SUCCESS);
        IconSystem.applyToLabel(techWorkloadChartTitleLabel, IconSystem.Icon.USERS, 16, IconSystem.COLOR_SOFT_BLUE);
        IconSystem.applyToLabel(recentActivityTitleLabel, IconSystem.Icon.ACTIVITY, 16, IconSystem.COLOR_ACCENT);
    }

    /**
     * Shows a dialog with the full details of a maintenance request.
     *
     * @param req the request to display; must not be {@code null}
     */
    private void inspectRecentRequest(MaintenanceRequest req) {
        String body = "Request #" + req.getId()
                + "\nEquipment: " + req.getEquipmentName()
                + "\nPriority: " + req.getPriority() + "  |  Status: " + req.getStatus()
                + "\nTechnician: " + req.getTechnicianName()
                + "\nSubmitted: " + req.getRequestDate()
                + "\n\nProblem Description:\n" + req.getProblemDescription();
        UiHelper.showDetailDialog("Maintenance Request Overview",
                "Request #" + req.getId() + " — " + req.getEquipmentName(), body);
    }

        UiHelper.showDetailDialog("Maintenance Request Overview", "Request #" + req.getId() + " — " + req.getEquipmentName(), body);
    }

    /**
     * Returns to the dashboard overview, then reloads the institution name and dashboard data.
     *
     * @throws SecurityException if the current user is not an administrator
     */
    @FXML
    public void showDashboard() {
        AccessControlService.requireAdmin();
        setActiveNav(navDashboardBtn);
        if (breadcrumbLabel != null) {
            breadcrumbLabel.setText("Operations Command Center");
        }
        contentArea.getChildren().setAll(dashboardOverview);
        if (orbitalBackdropLayer != null) {
            orbitalBackdropLayer.setVisible(true);
        }
        UiHelper.playSubtleEntrance(dashboardOverview);
        if (brandSubtitleLabel != null) {
            brandSubtitleLabel.setText(settingsService.getInstitutionName());
        }
        refreshDashboard();
    }

    /**
     * Opens the equipment screen in the content area under the "Asset Control &amp; Inventory" breadcrumb.
     *
     * @throws SecurityException if the current user is not an administrator
     */
    @FXML
    public void showEquipment() {
        loadAdminView("/com/equipmentcare/view/equipment.fxml", navEquipmentBtn, "Asset Control & Inventory");
    }

    /**
     * Opens the maintenance screen in the content area under the "Maintenance Workflow" breadcrumb.
     *
     * @throws SecurityException if the current user is not an administrator
     */
    @FXML
    public void showMaintenance() {
        loadAdminView("/com/equipmentcare/view/maintenance.fxml", navMaintenanceBtn, "Maintenance Workflow");
    }

    /**
     * Opens the preventive maintenance screen in the content area under the "Reliability &amp; Preventive" breadcrumb.
     *
     * @throws SecurityException if the current user is not an administrator
     */
    @FXML
    public void showPreventive() {
        loadAdminView("/com/equipmentcare/view/preventive.fxml", navPreventiveBtn, "Reliability & Preventive");
    }

    /**
     * Opens the technicians screen in the content area under the "Technicians &amp; Workload" breadcrumb.
     *
     * @throws SecurityException if the current user is not an administrator
     */
    @FXML
    public void showTechnicians() {
        loadAdminView("/com/equipmentcare/view/technicians.fxml", navTechniciansBtn, "Technicians & Workload");
    }

    /**
     * Opens the users screen in the content area under the "User &amp; Role Directory" breadcrumb.
     *
     * @throws SecurityException if the current user is not an administrator
     */
    @FXML
    public void showUsers() {
        loadAdminView("/com/equipmentcare/view/users.fxml", navUsersBtn, "User & Role Directory");
    }

    /**
     * Opens the reports screen in the content area under the "Reports &amp; Analytics" breadcrumb.
     *
     * @throws SecurityException if the current user is not an administrator
     */
    @FXML
    public void showReports() {
        loadAdminView("/com/equipmentcare/view/reports.fxml", navReportsBtn, "Reports & Analytics");
    }

    /**
     * Opens the settings screen in the content area under the "System Configuration" breadcrumb.
     *
     * @throws SecurityException if the current user is not an administrator
     */
    @FXML
    public void showSettings() {
        loadAdminView("/com/equipmentcare/view/settings.fxml", navSettingsBtn, "System Configuration");
    }

    /**
     * Opens the profile screen in the content area.
     *
     * <p>Unlike the other screens, this one is loaded directly so that
     * {@link #refreshProfileBadge()} can be registered with the {@link ProfileController}
     * as its profile-updated callback. Loading failures are reported in an error dialog.</p>
     *
     * @throws SecurityException if the current user is not an administrator
     */
    @FXML
    public void showProfile() {
        AccessControlService.requireAdmin();
        try {
            URL resource = getClass().getResource("/com/equipmentcare/view/profile.fxml");
            if (resource == null) {
                throw new IOException("View resource not found: /com/equipmentcare/view/profile.fxml");
            }
            FXMLLoader loader = new FXMLLoader(resource);
            Node view = loader.load();
            ProfileController profileCtrl = loader.getController();
            profileCtrl.setOnProfileUpdated(this::refreshProfileBadge);
            if (breadcrumbLabel != null) {
                breadcrumbLabel.setText("Profile & Account Settings");
            }
            if (orbitalBackdropLayer != null) {
                orbitalBackdropLayer.setVisible(false);
            }
            contentArea.getChildren().setAll(view);
            UiHelper.playSubtleEntrance(view);
            setActiveNav(navProfileBtn);
        } catch (IOException e) {
            MainApp.showError("Navigation Error", "Could not open profile settings.\n\n" + e.getMessage());
        }
    }

    /**
     * Updates the name, role badge and avatars from the signed-in user.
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
        if (topRoleBadgeLabel != null) {
            topRoleBadgeLabel.setText(current.getRole().name());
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
     * Asks for confirmation and logs the user out if they accept.
     */
    @FXML
    public void handleLogout() {
        boolean confirmed = MainApp.showConfirmation(
                "Confirm Logout",
                "Are you sure you want to log out of EquipmentCare?");
                "Are you sure you want to log out of EquipmentCare?"
        );
        if (confirmed) {
            MainApp.logout();
        }
    }

    /**
     * Reloads all dashboard data: KPI values, charts and the 10 most recent requests.
     *
     * <p>Active requests are the sum of assigned and in-progress requests. Overdue requests use
     * the threshold from {@link SettingsService}, and upcoming preventive maintenance covers the
     * next 14 days. Database errors are reported in an error dialog.</p>
     *
     * @throws SecurityException if the current user is not an administrator
     */
    @FXML
    public void refreshDashboard() {
        AccessControlService.requireAdmin();
        try {
            int totalEquipment = equipmentService.getTotalEquipmentCount();
            int operationalEquipment = equipmentService.getEquipmentCountByStatus("Operational");
            int underMaintEq = equipmentService.getEquipmentCountByStatus("Under Maintenance");
            int outOfServiceEq = equipmentService.getEquipmentCountByStatus("Out of Service");

            int pendingRequests = maintenanceService.getRequestCountByStatus("Pending");
            int assignedRequests = maintenanceService.getRequestCountByStatus("Assigned");
            int inProgressRequests = maintenanceService.getRequestCountByStatus("In Progress");
            int resolvedRequests = maintenanceService.getRequestCountByStatus("Resolved");

            int availableTechs = technicianService.getAvailableTechnicianCount();
            int totalTechs = technicianService.getTotalTechnicianCount();

            int overdueThreshold = settingsService.getOverdueDaysThreshold();
            int overdueReqs = maintenanceService.getOverdueRequests(overdueThreshold).size();
            int upcomingPm = preventiveService.getUpcomingEquipmentMaintenance(14).size();
            int overduePm = preventiveService.getOverdueEquipmentMaintenance().size();

            totalEquipmentLabel.setText(String.valueOf(totalEquipment));
            operationalEquipmentLabel
                    .setText(operationalEquipment + " Operational • " + outOfServiceEq + " Out of Service");
            pendingRequestsLabel.setText(String.valueOf(pendingRequests));
            activeRequestsLabel.setText(String.valueOf(assignedRequests + inProgressRequests));
            resolvedRequestsLabel.setText(assignedRequests + " Assigned • " + inProgressRequests + " In Progress • "
                    + resolvedRequests + " Resolved");
            operationalEquipmentLabel.setText(operationalEquipment + " Operational • " + outOfServiceEq + " Out of Service");
            pendingRequestsLabel.setText(String.valueOf(pendingRequests));
            activeRequestsLabel.setText(String.valueOf(assignedRequests + inProgressRequests));
            resolvedRequestsLabel.setText(assignedRequests + " Assigned • " + inProgressRequests + " In Progress • " + resolvedRequests + " Resolved");
            availableTechniciansLabel.setText(String.valueOf(availableTechs));
            totalTechniciansLabel.setText(totalTechs + " Registered total");

            if (underMaintenanceEqLabel != null) {
                underMaintenanceEqLabel.setText(String.valueOf(underMaintEq));
            }
            if (overdueRequestsLabel != null) {
                overdueRequestsLabel.setText(String.valueOf(overdueReqs));
            }
            if (upcomingPmLabel != null) {
                upcomingPmLabel.setText(String.valueOf(upcomingPm));
            }
            if (overduePmLabel != null) {
                overduePmLabel.setText(String.valueOf(overduePm));
            }

            populateCharts();

            List<MaintenanceRequest> recent = maintenanceService.getRecentRequests(10);
            recentRequestsTable.setItems(FXCollections.observableArrayList(recent));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Unable to load dashboard statistics.\n\n" + e.getMessage());
        }
    }

    /**
     * Rebuilds the four dashboard charts, skipping any that are absent from the FXML.
     *
     * <ul>
     *   <li>Equipment status: only statuses with at least one item are shown.</li>
     *   <li>Request status: "Rejected" and "Cancelled" are shown only when non-zero.</li>
     *   <li>Equipment condition: all five conditions are always shown.</li>
     *   <li>Technician workload: only active technicians are included.</li>
     * </ul>
     *
     * @throws SQLException if chart data cannot be read from the database
     */
    private void populateCharts() throws SQLException {
        if (equipmentStatusChart != null) {
            Map<String, Integer> eqByStatus = equipmentService.getEquipmentCountsByStatus();
            ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
            eqByStatus.forEach((status, count) -> {
                if (count > 0) {
                    pieData.add(new PieChart.Data(status + " (" + count + ")", count));
                }
            });
            equipmentStatusChart.setData(pieData);
            equipmentStatusChart.setLegendVisible(true);
            equipmentStatusChart.setLabelsVisible(false);
        }

        if (requestStatusChart != null) {
            Map<String, Integer> reqByStatus = maintenanceService.getRequestCountsByStatus();
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Requests");
            for (String st : List.of("Pending", "Assigned", "In Progress", "Resolved", "Rejected", "Cancelled")) {
                int cnt = reqByStatus.getOrDefault(st, 0);
                if (cnt > 0 || List.of("Pending", "Assigned", "In Progress", "Resolved").contains(st)) {
                    series.getData().add(new XYChart.Data<>(st, cnt));
                }
            }
            requestStatusChart.getData().clear();
            requestStatusChart.getData().add(series);
            requestStatusChart.setLegendVisible(false);
        }

        if (equipmentConditionChart != null) {
            Map<String, Integer> condMap = equipmentService.getEquipmentCountsByCondition();
            XYChart.Series<String, Number> condSeries = new XYChart.Series<>();
            condSeries.setName("Assets");
            for (String cond : List.of("Excellent", "Good", "Fair", "Poor", "Critical")) {
                condSeries.getData().add(new XYChart.Data<>(cond, condMap.getOrDefault(cond, 0)));
            }
            equipmentConditionChart.getData().clear();
            equipmentConditionChart.getData().add(condSeries);
            equipmentConditionChart.setLegendVisible(false);
        }

        if (technicianWorkloadChart != null) {
            XYChart.Series<String, Number> techSeries = new XYChart.Series<>();
            techSeries.setName("Active Tasks");
            for (var tech : technicianService.getAllTechnicians()) {
                if (tech.isActive()) {
                    techSeries.getData().add(new XYChart.Data<>(tech.getFullName(), tech.getActiveTaskCount()));
                }
            }
            technicianWorkloadChart.getData().clear();
            technicianWorkloadChart.getData().add(techSeries);
            technicianWorkloadChart.setLegendVisible(false);
        }
    }

    /**
     * Loads an FXML view into the content area and updates the breadcrumb and active button.
     *
     * <p>Loading failures are reported in an error dialog and leave the current view in place.</p>
     *
     * @param fxmlPath     absolute classpath location of the FXML file
     * @param activeButton navigation button to highlight
     * @param sectionName  breadcrumb text for the section
     * @throws SecurityException if the current user is not an administrator
     */
    private void loadAdminView(String fxmlPath, Button activeButton, String sectionName) {
        AccessControlService.requireAdmin();
        try {
            URL resource = getClass().getResource(fxmlPath);
            if (resource == null) {
                throw new IOException("View resource not found: " + fxmlPath);
            }
            Node view = FXMLLoader.load(resource);
            if (breadcrumbLabel != null) {
                breadcrumbLabel.setText(sectionName);
            }
            if (orbitalBackdropLayer != null) {
                orbitalBackdropLayer.setVisible(false);
            }
            contentArea.getChildren().setAll(view);
            UiHelper.playSubtleEntrance(view);
            setActiveNav(activeButton);
        } catch (IOException e) {
            MainApp.showError("Navigation Error", "Could not open the requested screen.\n\n" + e.getMessage());
        } catch (SecurityException e) {
            MainApp.showError("Access Denied", e.getMessage());
        }
    }

    private void setActiveNav(Button activeButton) {
        List<Button> navButtons = List.of(
                navDashboardBtn, navEquipmentBtn, navMaintenanceBtn, navPreventiveBtn,
                navTechniciansBtn, navUsersBtn, navReportsBtn, navSettingsBtn, navProfileBtn);
    /**
     * Highlights one navigation button and clears the highlight from all others.
     *
     * @param activeButton the button to highlight, or {@code null} to clear every highlight
     */
    private void setActiveNav(Button activeButton) {
        List<Button> navButtons = List.of(
                navDashboardBtn, navEquipmentBtn, navMaintenanceBtn, navPreventiveBtn,
                navTechniciansBtn, navUsersBtn, navReportsBtn, navSettingsBtn, navProfileBtn
        );
        for (Button btn : navButtons) {
            if (btn != null) {
                btn.getStyleClass().remove("nav-button-active");
            }
        }
        if (activeButton != null && !activeButton.getStyleClass().contains("nav-button-active")) {
            activeButton.getStyleClass().add("nav-button-active");
        }
    }
}
