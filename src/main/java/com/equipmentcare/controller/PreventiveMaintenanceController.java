package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.Models.Equipment;
import com.equipmentcare.model.Models.PreventiveMaintenanceLog;
import com.equipmentcare.model.Models.Technician;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.EquipmentService;
import com.equipmentcare.service.PreventiveMaintenanceService;
import com.equipmentcare.service.TechnicianService;
import com.equipmentcare.util.BrandAssets;
import com.equipmentcare.util.IconSystem;
import com.equipmentcare.util.UiHelper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Administrator controller for preventive maintenance scheduling, due tracking, and completion logs.
 */
public class PreventiveMaintenanceController {

    @FXML private Label feedbackBanner;
    @FXML private Label scheduledCountLabel;
    @FXML private Label dueSoonCountLabel;
    @FXML private Label overdueCountLabel;
    @FXML private Label completedCountLabel;
    @FXML private Label kpiSchedLabel;
    @FXML private Label kpiDueSoonLabel;
    @FXML private Label kpiOverdueLabel;
    @FXML private Label kpiCompletedLabel;
    @FXML private Label schedTitleLabel;
    @FXML private Label logsTitleLabel;
    @FXML private Label formTitleLabel;
    @FXML private Button refreshBtn;
    @FXML private Button scheduleBtn;
    @FXML private Button completeBtn;
    @FXML private Button deleteBtn;
    @FXML private Button clearBtn;

    @FXML private TableView<Equipment> equipmentScheduleTable;
    @FXML private TableColumn<Equipment, Number> eqIdCol;
    @FXML private TableColumn<Equipment, String> eqNameCol;
    @FXML private TableColumn<Equipment, String> eqLocationCol;
    @FXML private TableColumn<Equipment, String> eqIntervalCol;
    @FXML private TableColumn<Equipment, LocalDate> eqLastPmCol;
    @FXML private TableColumn<Equipment, LocalDate> eqNextPmCol;
    @FXML private TableColumn<Equipment, String> eqHealthCol;

    @FXML private TableView<PreventiveMaintenanceLog> pmLogsTable;
    @FXML private TableColumn<PreventiveMaintenanceLog, Number> pmIdCol;
    @FXML private TableColumn<PreventiveMaintenanceLog, String> pmEquipCol;
    @FXML private TableColumn<PreventiveMaintenanceLog, String> pmTechCol;
    @FXML private TableColumn<PreventiveMaintenanceLog, LocalDate> pmSchedCol;
    @FXML private TableColumn<PreventiveMaintenanceLog, LocalDate> pmCompCol;
    @FXML private TableColumn<PreventiveMaintenanceLog, String> pmSummaryCol;
    @FXML private TableColumn<PreventiveMaintenanceLog, String> pmStatusCol;
    @FXML private TableColumn<PreventiveMaintenanceLog, Void> pmActionsCol;

    @FXML private ComboBox<Equipment> equipmentCombo;
    @FXML private ComboBox<Technician> technicianCombo;
    @FXML private DatePicker scheduledDatePicker;
    @FXML private DatePicker completedDatePicker;
    @FXML private TextField summaryField;
    @FXML private TextArea notesArea;
    @FXML private TextField costField;

    private final PreventiveMaintenanceService pmService = new PreventiveMaintenanceService();
    private final EquipmentService equipmentService = new EquipmentService();
    private final TechnicianService technicianService = new TechnicianService();

    @FXML
    public void initialize() {
        AccessControlService.requireAdmin();
        UiHelper.clearBanner(feedbackBanner);
        configureTables();
        configureCombos();

        equipmentScheduleTable.getSelectionModel().selectedItemProperty().addListener((obs, o, eq) -> {
            if (eq != null) {
                equipmentCombo.setValue(eq);
                if (summaryField.getText() == null || summaryField.getText().isBlank()) {
                    summaryField.setText("Routine preventive inspection & servicing");
                }
            }
        });

        pmLogsTable.getSelectionModel().selectedItemProperty().addListener((obs, o, log) -> {
            if (log != null) {
                equipmentCombo.getItems().stream()
                        .filter(e -> e.getId() == log.getEquipmentId())
                        .findFirst()
                        .ifPresent(equipmentCombo::setValue);
                if (log.getTechnicianId() != null) {
                    technicianCombo.getItems().stream()
                            .filter(t -> t != null && t.getId() == log.getTechnicianId())
                            .findFirst()
                            .ifPresent(technicianCombo::setValue);
                } else {
                    technicianCombo.setValue(null);
                }
                scheduledDatePicker.setValue(log.getScheduledDate());
                completedDatePicker.setValue(log.getCompletedDate() != null ? log.getCompletedDate() : LocalDate.now());
                summaryField.setText(log.getSummary());
                notesArea.setText(log.getNotes());
                costField.setText(log.getCost() > 0 ? String.valueOf(log.getCost()) : "");
            }
        });

        handleRefresh();
        resetFormDefaults();
        applyIcons();
    }

    private void applyIcons() {
        IconSystem.applyToButton(refreshBtn, IconSystem.Icon.REFRESH_CW, 15, IconSystem.COLOR_DEFAULT);
        IconSystem.applyToButton(scheduleBtn, IconSystem.Icon.CALENDAR_CLOCK, 15, IconSystem.COLOR_ON_PRIMARY);
        IconSystem.applyToButton(completeBtn, IconSystem.Icon.CHECK_CIRCLE, 15, IconSystem.COLOR_ON_SUCCESS);
        IconSystem.applyToButton(deleteBtn, IconSystem.Icon.TRASH_2, 15, IconSystem.COLOR_DANGER);
        IconSystem.applyToButton(clearBtn, IconSystem.Icon.X, 15, IconSystem.COLOR_DEFAULT);

        IconSystem.applyToLabel(kpiSchedLabel, IconSystem.Icon.CALENDAR_CLOCK, 13, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(kpiDueSoonLabel, IconSystem.Icon.CLOCK, 13, IconSystem.COLOR_WARNING);
        IconSystem.applyToLabel(kpiOverdueLabel, IconSystem.Icon.ALERT_TRIANGLE, 13, IconSystem.COLOR_DANGER);
        IconSystem.applyToLabel(kpiCompletedLabel, IconSystem.Icon.CHECK_CIRCLE, 13, IconSystem.COLOR_SUCCESS);

        IconSystem.applyToLabel(schedTitleLabel, IconSystem.Icon.MONITOR, 16, IconSystem.COLOR_ACCENT);
        IconSystem.applyToLabel(logsTitleLabel, IconSystem.Icon.CALENDAR_CLOCK, 16, IconSystem.COLOR_SOFT_BLUE);
        IconSystem.applyToLabel(formTitleLabel, IconSystem.Icon.WRENCH, 16, IconSystem.COLOR_SUCCESS);
    }

    @FXML
    public void handleRefresh() {
        AccessControlService.requireAdmin();
        try {
            List<Equipment> allEq = equipmentService.getAllEquipment();
            equipmentCombo.setItems(FXCollections.observableArrayList(allEq));

            List<Technician> techs = new ArrayList<>();
            techs.add(null);
            techs.addAll(technicianService.getAllTechnicians());
            technicianCombo.setItems(FXCollections.observableArrayList(techs));

            List<Equipment> scheduledEq = equipmentService.getEquipmentWithPreventiveSchedule();
            equipmentScheduleTable.setItems(FXCollections.observableArrayList(scheduledEq));

            List<PreventiveMaintenanceLog> logs = pmService.getAllLogs();
            pmLogsTable.setItems(FXCollections.observableArrayList(logs));

            long scheduledLogs = logs.stream().filter(l -> "Scheduled".equalsIgnoreCase(l.getStatus())).count();
            long completedLogs = logs.stream().filter(l -> "Completed".equalsIgnoreCase(l.getStatus())).count();
            int dueSoon = pmService.getUpcomingEquipmentMaintenance(14).size();
            int overdue = pmService.getOverdueEquipmentMaintenance().size();

            scheduledCountLabel.setText(String.valueOf(scheduledLogs));
            dueSoonCountLabel.setText(String.valueOf(dueSoon));
            overdueCountLabel.setText(String.valueOf(overdue));
            completedCountLabel.setText(String.valueOf(completedLogs));
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Could not load preventive maintenance data: " + e.getMessage());
        }
    }

    @FXML
    public void handleSchedule() {
        UiHelper.clearBanner(feedbackBanner);
        try {
            Equipment eq = equipmentCombo.getValue();
            if (eq == null) {
                throw new IllegalArgumentException("Please select an equipment item.");
            }
            Technician tech = technicianCombo.getValue();
            PreventiveMaintenanceLog log = new PreventiveMaintenanceLog();
            log.setEquipmentId(eq.getId());
            log.setTechnicianId(tech != null ? tech.getId() : null);
            log.setScheduledDate(scheduledDatePicker.getValue());
            log.setSummary(summaryField.getText());
            log.setNotes(notesArea.getText());
            log.setCost(parseCost(costField.getText()));

            pmService.schedulePreventiveMaintenance(log);
            handleRefresh();
            handleClear();
            UiHelper.showSuccessBanner(feedbackBanner, "Preventive maintenance #" + log.getId() + " scheduled for " + eq.getName() + ".");
        } catch (IllegalArgumentException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }

    @FXML
    public void handleMarkCompleted() {
        UiHelper.clearBanner(feedbackBanner);
        try {
            Equipment eq = equipmentCombo.getValue();
            if (eq == null) {
                throw new IllegalArgumentException("Please select an equipment item or scheduled task to complete.");
            }
            PreventiveMaintenanceLog selectedLog = pmLogsTable.getSelectionModel().getSelectedItem();
            Integer logId = (selectedLog != null && "Scheduled".equalsIgnoreCase(selectedLog.getStatus())
                    && selectedLog.getEquipmentId() == eq.getId()) ? selectedLog.getId() : null;
            Technician tech = technicianCombo.getValue();

            pmService.markPreventiveCompleted(
                    logId,
                    eq.getId(),
                    tech != null ? tech.getId() : null,
                    summaryField.getText(),
                    notesArea.getText(),
                    parseCost(costField.getText()),
                    completedDatePicker.getValue()
            );
            handleRefresh();
            handleClear();
            UiHelper.showSuccessBanner(feedbackBanner, "Preventive maintenance recorded as completed for " + eq.getName() + ".");
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelper.showErrorBanner(feedbackBanner, e.getMessage());
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }

    @FXML
    public void handleDeleteSchedule() {
        UiHelper.clearBanner(feedbackBanner);
        PreventiveMaintenanceLog selected = pmLogsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.showErrorBanner(feedbackBanner, "Select a preventive maintenance log entry to delete.");
            return;
        }
        if (!MainApp.showConfirmation("Confirm Deletion",
                "Delete preventive maintenance record #" + selected.getId() + " for " + selected.getEquipmentName() + "?")) {
            return;
        }
        try {
            pmService.deleteSchedule(selected.getId());
            handleRefresh();
            handleClear();
            UiHelper.showSuccessBanner(feedbackBanner, "Preventive maintenance log #" + selected.getId() + " removed.");
        } catch (SQLException e) {
            UiHelper.showErrorBanner(feedbackBanner, "Database error: " + e.getMessage());
        }
    }

    @FXML
    public void handleClear() {
        equipmentScheduleTable.getSelectionModel().clearSelection();
        pmLogsTable.getSelectionModel().clearSelection();
        equipmentCombo.setValue(null);
        technicianCombo.setValue(null);
        summaryField.clear();
        notesArea.clear();
        costField.clear();
        resetFormDefaults();
    }

    private void configureTables() {
        eqIdCol.setCellValueFactory(c -> c.getValue().idProperty());
        eqNameCol.setCellValueFactory(c -> c.getValue().nameProperty());
        eqLocationCol.setCellValueFactory(c -> c.getValue().locationProperty());
        eqIntervalCol.setCellValueFactory(c -> {
            Integer days = c.getValue().getMaintenanceIntervalDays();
            return new SimpleStringProperty(days != null ? days + "d" : "-");
        });
        eqLastPmCol.setCellValueFactory(c -> c.getValue().lastMaintenanceDateProperty());
        eqNextPmCol.setCellValueFactory(c -> c.getValue().nextMaintenanceDateProperty());
        eqHealthCol.setCellValueFactory(c -> {
            Equipment e = c.getValue();
            if (e.isPreventiveOverdue()) {
                return new SimpleStringProperty("Overdue");
            }
            if (e.isPreventiveDueWithin(14)) {
                return new SimpleStringProperty("Due Soon");
            }
            return new SimpleStringProperty("On Track");
        });
        eqHealthCol.setCellFactory(UiHelper.badgeCellFactory());
        equipmentScheduleTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        equipmentScheduleTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.CALENDAR_CLOCK,
                "No Preventive Schedules", "Set a PM interval on equipment to track upcoming & overdue services."));

        pmIdCol.setCellValueFactory(c -> c.getValue().idProperty());
        pmEquipCol.setCellValueFactory(c -> c.getValue().equipmentNameProperty());
        pmTechCol.setCellValueFactory(c -> c.getValue().technicianNameProperty());
        pmSchedCol.setCellValueFactory(c -> c.getValue().scheduledDateProperty());
        pmCompCol.setCellValueFactory(c -> c.getValue().completedDateProperty());
        pmSummaryCol.setCellValueFactory(c -> c.getValue().summaryProperty());
        pmStatusCol.setCellValueFactory(c -> c.getValue().statusProperty());
        pmStatusCol.setCellFactory(UiHelper.badgeCellFactory());
        if (pmActionsCol != null) {
            pmActionsCol.setCellFactory(col -> new TableCell<>() {
                private final Button doneBtn = IconSystem.createIconActionButton(
                        IconSystem.Icon.CHECK_CIRCLE, "Mark Service Completed", "table-action-btn-success", () -> {
                            PreventiveMaintenanceLog log = getTableRow() != null ? getTableRow().getItem() : null;
                            if (log != null) {
                                pmLogsTable.getSelectionModel().select(log);
                                handleMarkCompleted();
                            }
                        });
                private final Button delBtn = IconSystem.createIconActionButton(
                        IconSystem.Icon.TRASH_2, "Delete Schedule Log", "table-action-btn-danger", () -> {
                            PreventiveMaintenanceLog log = getTableRow() != null ? getTableRow().getItem() : null;
                            if (log != null) {
                                pmLogsTable.getSelectionModel().select(log);
                                handleDeleteSchedule();
                            }
                        });
                private final HBox box = new HBox(5, doneBtn, delBtn);

                {
                    box.setAlignment(Pos.CENTER);
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                        setGraphic(null);
                    } else {
                        PreventiveMaintenanceLog log = getTableRow().getItem();
                        boolean scheduled = "Scheduled".equalsIgnoreCase(log.getStatus());
                        doneBtn.setVisible(scheduled);
                        doneBtn.setManaged(scheduled);
                        setGraphic(box);
                    }
                }
            });
        }
        pmLogsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        pmLogsTable.setPlaceholder(BrandAssets.createEmptyState(
                IconSystem.Icon.CLIPBOARD_LIST,
                "No Preventive Logs Yet", "Schedule a preventive task or mark an equipment service completed."));
    }

    private void configureCombos() {
        equipmentCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Equipment eq) {
                return eq == null ? "" : eq.getName() + " (" + eq.getSerialNumber() + ")";
            }

            @Override
            public Equipment fromString(String s) {
                return null;
            }
        });
        technicianCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Technician t) {
                return t == null ? "Unassigned" : t.getFullName() + " [" + t.getAvailabilityStatus() + "]";
            }

            @Override
            public Technician fromString(String s) {
                return null;
            }
        });
    }

    private double parseCost(String text) {
        if (text == null || text.isBlank()) {
            return 0.0;
        }
        try {
            double cost = Double.parseDouble(text.trim());
            if (!Double.isFinite(cost) || cost < 0) {
                throw new IllegalArgumentException("Cost must be a non-negative finite number.");
            }
            return cost;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid numeric cost.");
        }
    }

    private void resetFormDefaults() {
        scheduledDatePicker.setValue(LocalDate.now().plusDays(7));
        completedDatePicker.setValue(LocalDate.now());
    }
}
