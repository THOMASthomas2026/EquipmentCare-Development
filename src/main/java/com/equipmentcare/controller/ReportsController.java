package com.equipmentcare.controller;

import com.equipmentcare.database.MaintenanceDAO;
import com.equipmentcare.model.Models.MaintenanceRecord;
import com.equipmentcare.model.Models.MaintenanceRequest;
import com.equipmentcare.model.Models.Role;
import com.equipmentcare.model.Models.Technician;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.EquipmentService;
import com.equipmentcare.service.MaintenanceService;
import com.equipmentcare.service.SettingsService;
import com.equipmentcare.service.TechnicianService;
import com.equipmentcare.service.UserService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.UiHelper;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Administrator controller for operational reports, breakdown analytics, technician workload, and CSV export.
 */
public class ReportsController {

    @FXML private Label feedbackBanner;
    @FXML private Label kpiEqLabel;
    @FXML private Label kpiReqLabel;
    @FXML private Label kpiUrgentLabel;
    @FXML private Label kpiCostLabel;
    @FXML private Label recordsTitleLabel;
    @FXML private Button exportCsvBtn;
    @FXML private Button refreshBtn;
    @FXML private Label equipmentTotalLabel;
    @FXML private Label equipmentBreakdownLabel;
    @FXML private Label requestsTotalLabel;
    @FXML private Label requestsBreakdownLabel;
    @FXML private Label urgentRequestsLabel;
    @FXML private Label userAccountsSummaryLabel;
    @FXML private Label totalCostLabel;
    @FXML private Label repairRecordsCountLabel;

    @FXML private TextField recordSearchField;
    @FXML private TableView<MaintenanceRecord> recordsTable;
    @FXML private TableColumn<MaintenanceRecord, Number> idCol;
    @FXML private TableColumn<MaintenanceRecord, Number> requestIdCol;
    @FXML private TableColumn<MaintenanceRecord, String> equipmentCol;
    @FXML private TableColumn<MaintenanceRecord, String> technicianCol;
    @FXML private TableColumn<MaintenanceRecord, String> actionCol;
    @FXML private TableColumn<MaintenanceRecord, String> partsCol;
    @FXML private TableColumn<MaintenanceRecord, LocalDate> dateCol;
    @FXML private TableColumn<MaintenanceRecord, Number> costCol;

    @FXML private TableView<Map.Entry<String, Integer>> categorySummaryTable;
    @FXML private TableColumn<Map.Entry<String, Integer>, String> catNameCol;
    @FXML private TableColumn<Map.Entry<String, Integer>, Number> catCountCol;

    @FXML private TableView<Map.Entry<String, Integer>> conditionSummaryTable;
    @FXML private TableColumn<Map.Entry<String, Integer>, String> condNameCol;
    @FXML private TableColumn<Map.Entry<String, Integer>, Number> condCountCol;

    @FXML private TableView<MaintenanceDAO.EquipmentBreakdownStat> breakdownTable;
    @FXML private TableColumn<MaintenanceDAO.EquipmentBreakdownStat, String> bdEquipCol;
    @FXML private TableColumn<MaintenanceDAO.EquipmentBreakdownStat, String> bdSerialCol;
    @FXML private TableColumn<MaintenanceDAO.EquipmentBreakdownStat, String> bdCategoryCol;
    @FXML private TableColumn<MaintenanceDAO.EquipmentBreakdownStat, Number> bdTotalCol;
    @FXML private TableColumn<MaintenanceDAO.EquipmentBreakdownStat, Number> bdOpenCol;

    @FXML private TableView<Technician> workloadTable;
    @FXML private TableColumn<Technician, String> wlTechCol;
    @FXML private TableColumn<Technician, String> wlSpecCol;
    @FXML private TableColumn<Technician, String> wlAvailCol;
    @FXML private TableColumn<Technician, Number> wlActiveCol;

    @FXML private TableView<MaintenanceRequest> overdueTable;
    @FXML private TableColumn<MaintenanceRequest, Number> odIdCol;
    @FXML private TableColumn<MaintenanceRequest, String> odEquipCol;
    @FXML private TableColumn<MaintenanceRequest, String> odPriorityCol;
    @FXML private TableColumn<MaintenanceRequest, LocalDate> odReqDateCol;
    @FXML private TableColumn<MaintenanceRequest, LocalDate> odDueDateCol;
    @FXML private TableColumn<MaintenanceRequest, String> odTechCol;
    @FXML private TableColumn<MaintenanceRequest, String> odStatusCol;

    private final EquipmentService equipmentService = new EquipmentService();
    private final MaintenanceService maintenanceService = new MaintenanceService();
    private final TechnicianService technicianService = new TechnicianService();
    private final UserService userService = new UserService();
    private final SettingsService settingsService = new SettingsService();

    private List<MaintenanceRecord> cachedRecords = List.of();

    @FXML
    public void initialize() {
        AccessControlService.requireAdmin();
        UiHelper.clearBanner(feedbackBanner);
        configureTables();
        applyIcons();
        if (recordSearchField != null) {
            recordSearchField.textProperty().addListener((obs, o, n) -> applyRecordFilter());
        }
        handleRefresh();
    }

    private void applyIcons() {
        IconSystem.applyToButton(exportCsvBtn, IconSystem.Icon.DOWNLOAD, 15, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(refreshBtn, IconSystem.Icon.REFRESH_CW, 15, IconSystem.COLOR_DEFAULT);

        IconSystem.applyToLabel(kpiEqLabel, IconSystem.Icon.MONITOR, 13, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(kpiReqLabel, IconSystem.Icon.WRENCH, 13, IconSystem.COLOR_WARNING);
        IconSystem.applyToLabel(kpiUrgentLabel, IconSystem.Icon.FLAG, 13, IconSystem.COLOR_DANGER);
        IconSystem.applyToLabel(kpiCostLabel, IconSystem.Icon.DOLLAR_SIGN, 13, IconSystem.COLOR_SUCCESS);
        IconSystem.applyToLabel(recordsTitleLabel, IconSystem.Icon.HISTORY, 16, IconSystem.COLOR_ACCENT);
    }

    @FXML
    public void handleRefresh() {
        AccessControlService.requireAdmin();
        UiHelper.clearBanner(feedbackBanner);
        try {
            int totalEq = equipmentService.getTotalEquipmentCount();
            int operationalEq = equipmentService.getEquipmentCountByStatus("Operational");
            int underMaintEq = equipmentService.getEquipmentCountByStatus("Under Maintenance");

            int totalReq = maintenanceService.getTotalRequestCount();
            int resolvedReq = maintenanceService.getRequestCountByStatus("Resolved");
            int openReq = maintenanceService.getRequestCountByStatus("Pending")
                    + maintenanceService.getRequestCountByStatus("Assigned")
                    + maintenanceService.getRequestCountByStatus("In Progress");

            int highReq = maintenanceService.getRequestCountByPriority("High");
            int criticalReq = maintenanceService.getRequestCountByPriority("Critical");

            int totalUsers = userService.getTotalUserCount();
            int studentCount = userService.getUserCountByRole(Role.STUDENT);
            int techCount = userService.getUserCountByRole(Role.TECHNICIAN);

            int totalRecords = maintenanceService.getTotalRepairRecordCount();
            double totalCost = maintenanceService.getTotalRepairCost();

            equipmentTotalLabel.setText(String.valueOf(totalEq));
            equipmentBreakdownLabel.setText(operationalEq + " Operational â€¢ " + underMaintEq + " Under Maintenance");

            requestsTotalLabel.setText(String.valueOf(totalReq));
            requestsBreakdownLabel.setText(openReq + " Open â€¢ " + resolvedReq + " Resolved");

            urgentRequestsLabel.setText(String.valueOf(highReq + criticalReq));
            userAccountsSummaryLabel.setText(
                    totalUsers + " Users (" + techCount + " Tech, " + studentCount + " Student)");

            totalCostLabel.setText(String.format(Locale.US, "$%.2f", totalCost));
            repairRecordsCountLabel.setText(totalRecords + " Completed Repair Log(s)");

            cachedRecords = maintenanceService.getAllRepairRecords();
            applyRecordFilter();

            categorySummaryTable.setItems(FXCollections.observableArrayList(
                    equipmentService.getEquipmentCountsByCategory().entrySet()));
            conditionSummaryTable.setItems(FXCollections.observableArrayList(
                    equipmentService.getEquipmentCountsByCondition().entrySet()));
            breakdownTable.setItems(FXCollections.observableArrayList(
                    maintenanceService.getEquipmentBreakdownStats(15)));

            workloadTable.setItems(FXCollections.observableArrayList(technicianService.getAllTechnicians()));
            int overdueDays = settingsService.getOverdueDaysThreshold();
            overdueTable.setItems(FXCollections.observableArrayList(
                    maintenanceService.getOverdueRequests(overdueDays)));
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load report data: " + e.getMessage());
        }
    }
}
