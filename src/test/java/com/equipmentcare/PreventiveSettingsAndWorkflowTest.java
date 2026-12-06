package com.equipmentcare;

import com.equipmentcare.database.Database;
import com.equipmentcare.database.MaintenanceDAO;
import com.equipmentcare.model.Equipment;
import com.equipmentcare.model.MaintenanceRecord;
import com.equipmentcare.model.MaintenanceRequest;
import com.equipmentcare.model.PreventiveMaintenanceLog;
import com.equipmentcare.model.Role;
import com.equipmentcare.model.Technician;
import com.equipmentcare.model.User;
import com.equipmentcare.service.AuthService;
import com.equipmentcare.service.EquipmentService;
import com.equipmentcare.service.MaintenanceService;
import com.equipmentcare.service.PreventiveMaintenanceService;
import com.equipmentcare.service.SettingsService;
import com.equipmentcare.service.TechnicianService;
import com.equipmentcare.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreventiveSettingsAndWorkflowTest {

    @TempDir
    Path tempDir;

    private EquipmentService equipmentService;
    private TechnicianService technicianService;
    private MaintenanceService maintenanceService;
    private PreventiveMaintenanceService pmService;
    private UserService userService;
    private SettingsService settingsService;

    @BeforeEach
    void setUp() throws SQLException {
        AuthService.logout();
        Database.setDatabasePath(tempDir.resolve("workflow-test.db"));
        Database.initialize();
        equipmentService = new EquipmentService();
        technicianService = new TechnicianService();
        maintenanceService = new MaintenanceService();
        pmService = new PreventiveMaintenanceService();
        userService = new UserService();
        settingsService = new SettingsService();
    }

    @AfterEach
    void tearDown() {
        AuthService.logout();
        Database.resetDefaultDatabasePath();
    }

    @Test
    void preventiveMaintenanceScheduleAndTransactionalCompletionUpdatesEquipment() throws SQLException {
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));

        Equipment eq = new Equipment(
                "Autoclave Sterilizer", "Laboratory", "AUTO-77",
                "Microbiology Lab", LocalDate.of(2023, 4, 1), "Good", "Operational"
        );
        eq.setManufacturer("Tuttnauer");
        eq.setModel("3870EA");
        eq.setAssignedDepartment("Biology");
        eq.setMaintenanceIntervalDays(90);
        eq.setLastMaintenanceDate(LocalDate.now().minusDays(100));
        eq.setNextMaintenanceDate(LocalDate.now().minusDays(10));
        equipmentService.addEquipment(eq);

        assertEquals(1, pmService.getOverdueEquipmentMaintenance().size());

        User techUser = userService.getAllUsers().stream()
                .filter(u -> AuthService.DEMO_TECH_USERNAME.equals(u.getUsername()))
                .findFirst()
                .orElseThrow();

        PreventiveMaintenanceLog log = new PreventiveMaintenanceLog();
        log.setEquipmentId(eq.getId());
        log.setTechnicianId(techUser.getTechnicianId());
        log.setScheduledDate(LocalDate.now());
        log.setSummary("Pressure valve & gasket inspection");
        pmService.schedulePreventiveMaintenance(log);
        assertTrue(log.getId() > 0);
        AuthService.logout();

        // Technician completes their assigned preventive maintenance
        assertTrue(AuthService.login(AuthService.DEMO_TECH_USERNAME, AuthService.DEMO_TECH_PASSWORD));
        LocalDate completedDate = LocalDate.now();
        pmService.markPreventiveCompleted(
                log.getId(), eq.getId(), null,
                "Pressure valve calibrated and gasket replaced", "Passed 121C cycle", 35.0, completedDate
        );

        Equipment refreshed = equipmentService.findEquipmentById(eq.getId());
        assertEquals(completedDate, refreshed.getLastMaintenanceDate());
        assertEquals(completedDate.plusDays(90), refreshed.getNextMaintenanceDate());
        assertFalse(refreshed.isPreventiveOverdue());
    }

    @Test
    void studentCancellationAdminRejectionAndOverdueAnalyticsWorkEndToEnd() throws SQLException {
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        Equipment eq = equipmentService.addEquipment(new Equipment(
                "Epson EB-X51 Projector", "Audio / Visual", "PRJ-51",
                "Room 101", LocalDate.of(2024, 1, 15), "Fair", "Operational"
        ));
        AuthService.logout();

        // Student submits two requests
        assertTrue(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, AuthService.DEMO_STUDENT_PASSWORD));
        MaintenanceRequest r1 = new MaintenanceRequest(
                eq.getId(), "Lamp flickering after 10 minutes", "High", LocalDate.now(), null, "Pending");
        r1.setFaultTitle("Lamp Flickering");
        r1 = maintenanceService.createRequest(r1);

        MaintenanceRequest r2 = new MaintenanceRequest(
                eq.getId(), "Remote control batteries dead", "Low", LocalDate.now(), null, "Pending");
        r2.setFaultTitle("Remote Dead");
        r2 = maintenanceService.createRequest(r2);

        // Student can cancel Pending request r2
        assertTrue(maintenanceService.cancelMyRequest(r2.getId(), "Replaced batteries myself"));
        assertEquals("Cancelled", maintenanceService.getRequestById(r2.getId()).getStatus());
        AuthService.logout();

        // Admin assigns r1 (backdate request date via admin update to simulate an overdue task)
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        Technician tech = technicianService.getAllTechnicians().getFirst();
        MaintenanceRequest r1Admin = maintenanceService.getRequestById(r1.getId());
        r1Admin.setRequestDate(LocalDate.now().minusDays(10));
        r1Admin.setDueDate(LocalDate.now().minusDays(1));
        r1Admin.setTechnicianId(tech.getId());
        r1Admin.setPriority("Critical");
        assertTrue(maintenanceService.updateRequest(r1Admin));
        MaintenanceRequest assigned = maintenanceService.getRequestById(r1.getId());
        assertEquals("Assigned", assigned.getStatus());
        assertNotNull(assigned.getAssignedDate());
        assertEquals(1, maintenanceService.getOverdueRequests(7).size());

        List<MaintenanceDAO.EquipmentBreakdownStat> breakdowns = maintenanceService.getEquipmentBreakdownStats(5);
        assertEquals(1, breakdowns.size());
        assertEquals(2, breakdowns.getFirst().totalRequests());
        AuthService.logout();

        // Student can no longer cancel r1 once Assigned
        assertTrue(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, AuthService.DEMO_STUDENT_PASSWORD));
        int r1Id = r1.getId();
        assertThrows(IllegalArgumentException.class, () -> maintenanceService.cancelMyRequest(r1Id, "Too late"));
        AuthService.logout();

        // Technician records diagnostic repair and resolves r1
        assertTrue(AuthService.login(AuthService.DEMO_TECH_USERNAME, AuthService.DEMO_TECH_PASSWORD));
        assertTrue(maintenanceService.updateMyAssignedRequestStatus(r1Id, "In Progress", "Diagnosing lamp ballast"));
        assertTrue(maintenanceService.updateMyAssignedRequestStatus(r1Id, "Resolved", "Replaced projector lamp"));
        MaintenanceRecord rec = new MaintenanceRecord(r1Id, null, "Installed new ELPLP97 lamp", LocalDate.now(), 85.0);
        rec.setInspectionFindings("Lamp hours exceeded 4000h");
        rec.setFaultDiagnosis("End-of-life lamp bulb");
        rec.setPartsUsed("ELPLP97 Lamp Module");
        rec.setRequesterNotes("Ready for lecture hall use.");
        maintenanceService.addRepairRecord(rec);
        AuthService.logout();

        // Admin rejects another request
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        MaintenanceRequest r3 = maintenanceService.createRequest(new MaintenanceRequest(
                eq.getId(), "Duplicate report", "Low", LocalDate.now(), null, "Pending"));
        assertTrue(maintenanceService.rejectRequest(r3.getId(), "Duplicate of #" + r1Id));
        assertEquals("Rejected", maintenanceService.getRequestById(r3.getId()).getStatus());
    }

    @Test
    void settingsMultiFilterSearchPasswordResetAndLegacyHashCompatibilityWork() throws Exception {
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));

        settingsService.saveSettings("Engineering Faculty", 5, 4, 60, "IT & Computing, Laboratory");
        assertEquals("Engineering Faculty", settingsService.getInstitutionName());
        assertEquals(5, settingsService.getOverdueDaysThreshold());
        assertEquals(2, settingsService.getEquipmentCategories().size());

        Equipment eq = new Equipment(
                "Fluke 87V Multimeter", "Laboratory", "FLK-87V",
                "Electronics Lab", LocalDate.of(2024, 2, 1), "Excellent", "Operational"
        );
        eq.setManufacturer("Fluke");
        eq.setModel("87V");
        equipmentService.addEquipment(eq);

        assertEquals(1, equipmentService.searchEquipmentFiltered("fluke", "Laboratory", "Operational", "Excellent", null).size());
        assertEquals(0, equipmentService.searchEquipmentFiltered("fluke", "IT & Computing", "Operational", "All", null).size());

        // Admin resets student password
        User student = userService.searchUsers("student", Role.STUDENT, User.STATUS_ACTIVE).getFirst();
        assertTrue(userService.resetPassword(student.getId(), "newpass99"));
        AuthService.logout();

        assertFalse(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, AuthService.DEMO_STUDENT_PASSWORD));
        assertTrue(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, "newpass99"));
        AuthService.logout();

        // Legacy 5000-iteration salt:hash verification remains compatible
        byte[] salt = new byte[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16};
        PBEKeySpec spec = new PBEKeySpec("legacyPass".toCharArray(), salt, 5000, 256);
        byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        String legacyEncoded = Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
        assertTrue(AuthService.verifyPassword("legacyPass", legacyEncoded));
        assertFalse(AuthService.verifyPassword("wrong", legacyEncoded));
    }
}
