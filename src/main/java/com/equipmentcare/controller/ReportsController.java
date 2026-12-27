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
            equipmentBreakdownLabel.setText(operationalEq + " Operational • " + underMaintEq + " Under Maintenance");

            requestsTotalLabel.setText(String.valueOf(totalReq));
            requestsBreakdownLabel.setText(openReq + " Open • " + resolvedReq + " Resolved");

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

    @FXML
    public void handleExportRepairRecordsCsv() {
        AccessControlService.requireAdmin();
        UiHelper.clearBanner(feedbackBanner);

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Repair History CSV");
        chooser.setInitialFileName("equipmentcare-repair-history-" + LocalDate.now() + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files (*.csv)", "*.csv"));

        File file = chooser.showSaveDialog(recordsTable.getScene() != null ? recordsTable.getScene().getWindow() : null);
        if (file == null) {
            return;
        }

        try (BufferedWriter writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            writer.write("Record ID,Request ID,Equipment,Technician,Inspection Findings,Fault Diagnosis,Action Taken,Parts Used,Completion Date,Cost");
            writer.newLine();
            for (MaintenanceRecord r : recordsTable.getItems()) {
                writer.write(String.join(",",
                        String.valueOf(r.getId()),
                        String.valueOf(r.getRequestId()),
                        UiHelper.csvEscape(r.getEquipmentName()),
                        UiHelper.csvEscape(r.getTechnicianName()),
                        UiHelper.csvEscape(r.getInspectionFindings()),
                        UiHelper.csvEscape(r.getFaultDiagnosis()),
                        UiHelper.csvEscape(r.getActionTaken()),
                        UiHelper.csvEscape(r.getPartsUsed()),
                        UiHelper.csvEscape(r.getCompletionDate() != null ? r.getCompletionDate().toString() : ""),
                        String.format(Locale.US, "%.2f", r.getCost())
                ));
                writer.newLine();
            }
            UiHelper.showSuccessBanner(feedbackBanner, "Exported " + recordsTable.getItems().size() + " record(s) to " + file.getName());
        } catch (IOException e) {
            UiHelper.showErrorBanner(feedbackBanner, "CSV export failed: " + e.getMessage());
        }
    }

    private void applyRecordFilter() {
        String q = recordSearchField == null || recordSearchField.getText() == null
                ? "" : recordSearchField.getText().trim().toLowerCase(Locale.ROOT);
        List<MaintenanceRecord> filtered = cachedRecords.stream()
                .filter(r -> q.isEmpty()
                        || String.valueOf(r.getRequestId()).contains(q)
                        || safeLower(r.getEquipmentName()).contains(q)
                        || safeLower(r.getTechnicianName()).contains(q)
                        || safeLower(r.getActionTaken()).contains(q)
                        || safeLower(r.getPartsUsed()).contains(q))
                .toList();
        recordsTable.setItems(FXCollections.observableArrayList(filtered));
    }

    private static String safeLower(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }

    private void configureTables() {
        idCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        requestIdCol.setCellValueFactory(cell -> cell.getValue().requestIdProperty());
        equipmentCol.setCellValueFactory(cell -> cell.getValue().equipmentNameProperty());
        technicianCol.setCellValueFactory(cell -> cell.getValue().technicianNameProperty());
        actionCol.setCellValueFactory(cell -> cell.getValue().actionTakenProperty());
        partsCol.setCellValueFactory(cell -> cell.getValue().partsUsedProperty());
        dateCol.setCellValueFactory(cell -> cell.getValue().completionDateProperty());
        costCol.setCellValueFactory(cell -> cell.getValue().costProperty());
        recordsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        recordsTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.FILE_TEXT,
                "No Repair Records", "Completed maintenance logs will appear here for export and audit."));

        catNameCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getKey()));
        catCountCol.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().getValue()));
        categorySummaryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        categorySummaryTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.TAG, "No Equipment Registered", "Category distribution will appear here."));

        condNameCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getKey()));
        condNameCol.setCellFactory(UiHelper.badgeCellFactory());
        condCountCol.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().getValue()));
        conditionSummaryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        conditionSummaryTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.SHIELD, "No Equipment Registered", "Condition breakdown will appear here."));

        bdEquipCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().equipmentName()));
        bdSerialCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().serialNumber()));
        bdCategoryCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().category()));
        bdTotalCol.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().totalRequests()));
        bdOpenCol.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().openRequests()));
        breakdownTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        breakdownTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.ALERT_TRIANGLE, "No Breakdown History", "Assets with recurring faults appear here."));

        wlTechCol.setCellValueFactory(cell -> cell.getValue().fullNameProperty());
        wlSpecCol.setCellValueFactory(cell -> cell.getValue().specializationProperty());
        wlAvailCol.setCellValueFactory(cell -> cell.getValue().availabilityStatusProperty());
        wlAvailCol.setCellFactory(UiHelper.badgeCellFactory());
        wlActiveCol.setCellValueFactory(cell -> cell.getValue().activeTaskCountProperty());
        workloadTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        workloadTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.USERS, "No Technicians Registered", "Technician active loads will appear here."));

        odIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        odEquipCol.setCellValueFactory(cell -> cell.getValue().equipmentNameProperty());
        odPriorityCol.setCellValueFactory(cell -> cell.getValue().priorityProperty());
        odPriorityCol.setCellFactory(UiHelper.badgeCellFactory());
        odReqDateCol.setCellValueFactory(cell -> cell.getValue().requestDateProperty());
        odDueDateCol.setCellValueFactory(cell -> cell.getValue().dueDateProperty());
        odTechCol.setCellValueFactory(cell -> cell.getValue().technicianNameProperty());
        odStatusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        odStatusCol.setCellFactory(UiHelper.badgeCellFactory());
        overdueTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        overdueTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.CHECK_CIRCLE, "No Overdue Requests", "All active requests are within SLA."));
    }
}
