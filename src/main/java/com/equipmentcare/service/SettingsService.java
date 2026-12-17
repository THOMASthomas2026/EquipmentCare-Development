package com.equipmentcare.service;

import com.equipmentcare.database.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Service for reading and updating persistent application preferences.
 */
public class SettingsService {

    public static final String KEY_INSTITUTION_NAME = "institution.name";
    public static final String KEY_OVERDUE_DAYS = "maintenance.overdue_days";
    public static final String KEY_HIGH_WORKLOAD = "technician.high_workload_threshold";
    public static final String KEY_DEFAULT_PM_INTERVAL = "preventive.default_interval_days";
    public static final String KEY_CATEGORIES = "equipment.categories";
    public static final String KEY_REDUCED_MOTION = "ui.reduced_motion";

    private static final List<String> DEFAULT_CATEGORIES = List.of(
            "IT & Computing",
            "Laboratory",
            "Medical",
            "Audio / Visual",
            "HVAC & Facilities",
            "Workshop / Tools",
            "Office Equipment"
    );

    private final SettingsDAO settingsDAO;

    public SettingsService() {
        this(new SettingsDAO());
    }

    public SettingsService(SettingsDAO settingsDAO) {
        this.settingsDAO = settingsDAO;
    }

    public Map<String, String> getAllSettings() throws SQLException {
        AccessControlService.requireAdmin();
        return settingsDAO.findAll();
    }

    public String getInstitutionName() {
        try {
            return settingsDAO.getValue(KEY_INSTITUTION_NAME, "EquipmentCare Institution");
        } catch (SQLException e) {
            return "EquipmentCare Institution";
        }
    }

    public int getOverdueDaysThreshold() {
        return getIntSetting(KEY_OVERDUE_DAYS, 7);
    }

    public int getHighWorkloadThreshold() {
        return getIntSetting(KEY_HIGH_WORKLOAD, 3);
    }

    public int getDefaultPreventiveIntervalDays() {
        return getIntSetting(KEY_DEFAULT_PM_INTERVAL, 90);
    }

    public boolean isReducedMotionEnabled() {
        try {
            return Boolean.parseBoolean(settingsDAO.getValue(KEY_REDUCED_MOTION, "false").trim());
        } catch (Exception e) {
            return false;
        }
    }

    public List<String> getEquipmentCategories() {
        try {
            String raw = settingsDAO.getValue(KEY_CATEGORIES, "");
            if (raw == null || raw.isBlank()) {
                return DEFAULT_CATEGORIES;
            }
            List<String> parsed = Arrays.stream(raw.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isBlank())
                    .distinct()
                    .toList();
            return parsed.isEmpty() ? DEFAULT_CATEGORIES : parsed;
        } catch (SQLException e) {
            return DEFAULT_CATEGORIES;
        }
    }

    public void saveSettings(String institutionName, int overdueDays, int highWorkloadThreshold,
                             int defaultPmInterval, String categoriesCsv) throws SQLException {
        saveSettings(institutionName, overdueDays, highWorkloadThreshold, defaultPmInterval, categoriesCsv, isReducedMotionEnabled());
    }

    public void saveSettings(String institutionName, int overdueDays, int highWorkloadThreshold,
                             int defaultPmInterval, String categoriesCsv, boolean reducedMotion) throws SQLException {
        AccessControlService.requireAdmin();
        if (institutionName == null || institutionName.isBlank()) {
            throw new IllegalArgumentException("Institution name cannot be empty.");
        }
        if (overdueDays < 1 || overdueDays > 365) {
            throw new IllegalArgumentException("Overdue threshold must be between 1 and 365 days.");
        }
        if (highWorkloadThreshold < 1 || highWorkloadThreshold > 50) {
            throw new IllegalArgumentException("High workload threshold must be between 1 and 50 tasks.");
        }
        if (defaultPmInterval < 7 || defaultPmInterval > 1825) {
            throw new IllegalArgumentException("Default preventive interval must be between 7 and 1825 days.");
        }
        if (categoriesCsv == null || categoriesCsv.isBlank()) {
            throw new IllegalArgumentException("At least one equipment category is required.");
        }

        settingsDAO.saveAll(Map.of(
                KEY_INSTITUTION_NAME, institutionName.trim(),
                KEY_OVERDUE_DAYS, String.valueOf(overdueDays),
                KEY_HIGH_WORKLOAD, String.valueOf(highWorkloadThreshold),
                KEY_DEFAULT_PM_INTERVAL, String.valueOf(defaultPmInterval),
                KEY_CATEGORIES, categoriesCsv.trim(),
                KEY_REDUCED_MOTION, String.valueOf(reducedMotion)
        ));
    }

    private int getIntSetting(String key, int fallback) {
        try {
            String value = settingsDAO.getValue(key, String.valueOf(fallback));
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    /** SQLite persistence for the settings owned by this service. */
    public static class SettingsDAO {
        public Map<String, String> findAll() throws SQLException {
            String sql = "SELECT setting_key, setting_value FROM app_settings ORDER BY setting_key ASC;";
            Map<String, String> map = new LinkedHashMap<>();
            try (Connection conn = Database.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString("setting_key"), rs.getString("setting_value"));
                }
            }
            return map;
        }

        public String getValue(String key, String defaultValue) throws SQLException {
            String sql = "SELECT setting_value FROM app_settings WHERE setting_key = ?;";
            try (Connection conn = Database.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, key);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getString("setting_value") : defaultValue;
                }
            }
        }

        public void saveAll(Map<String, String> settings) throws SQLException {
            String sql = "INSERT INTO app_settings (setting_key, setting_value) VALUES (?, ?) "
                    + "ON CONFLICT(setting_key) DO UPDATE SET setting_value = excluded.setting_value;";
            try (Connection conn = Database.getConnection()) {
                conn.setAutoCommit(false);
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    for (Map.Entry<String, String> entry : settings.entrySet()) {
                        ps.setString(1, entry.getKey());
                        ps.setString(2, entry.getValue() == null ? "" : entry.getValue().trim());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                    conn.commit();
                } catch (SQLException e) {
                    conn.rollback();
                    throw e;
                }
            }
        }
    }
}
