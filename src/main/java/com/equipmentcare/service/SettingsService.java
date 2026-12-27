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

    /** Creates the service with the standard settings data access object. */
    public SettingsService() {
        this(new SettingsDAO());
    }

    /**
     * Creates the service with an injected settings data access object.
     *
     * @param settingsDAO data access object used to read and persist settings
     */
    public SettingsService(final SettingsDAO settingsDAO) {
        this.settingsDAO = settingsDAO;
    }

    /**
     * Retrieves all persisted application settings for an administrator.
     *
     * @return settings keyed by setting name
     * @throws SQLException if settings cannot be read
     * @throws SecurityException if the current user is not an administrator
     */
    public Map<String, String> getAllSettings() throws SQLException {
        AccessControlService.requireAdmin();
        return settingsDAO.findAll();
    }

    /**
     * Returns the configured institution name, or the built-in name if reading the setting fails.
     *
     * @return configured institution name or {@code "EquipmentCare Institution"}
     */
    public String getInstitutionName() {
        try {
            return settingsDAO.getValue(KEY_INSTITUTION_NAME, "EquipmentCare Institution");
        } catch (SQLException e) {
            return "EquipmentCare Institution";
        }
    }

    /**
     * Returns the configured overdue threshold, falling back to seven days if it is unavailable or invalid.
     *
     * @return overdue threshold in days
     */
    public int getOverdueDaysThreshold() {
        return getIntSetting(KEY_OVERDUE_DAYS, 7);
    }

    /**
     * Returns the configured high-workload threshold, falling back to three tasks if unavailable or invalid.
     *
     * @return high-workload task count
     */
    public int getHighWorkloadThreshold() {
        return getIntSetting(KEY_HIGH_WORKLOAD, 3);
    }

    /**
     * Returns the configured preventive maintenance interval, falling back to 90 days if unavailable or invalid.
     *
     * @return default preventive maintenance interval in days
     */
    public int getDefaultPreventiveIntervalDays() {
        return getIntSetting(KEY_DEFAULT_PM_INTERVAL, 90);
    }

    /**
     * Reports whether reduced-motion preference is enabled, defaulting to {@code false} if unreadable.
     *
     * @return {@code true} when reduced motion is enabled
     */
    public boolean isReducedMotionEnabled() {
        try {
            return Boolean.parseBoolean(settingsDAO.getValue(KEY_REDUCED_MOTION, "false").trim());
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Returns configured equipment categories or the built-in category list when no usable setting exists.
     *
     * @return equipment categories in configured order
     */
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

    /**
     * Saves validated settings while retaining the current reduced-motion preference.
     *
     * @param institutionName institution name to store
     * @param overdueDays overdue threshold in days
     * @param highWorkloadThreshold task count marking a high workload
     * @param defaultPmInterval default preventive maintenance interval in days
     * @param categoriesCsv comma-separated equipment categories
     * @throws IllegalArgumentException if a supplied value is outside its accepted range or blank
     * @throws SQLException if persistence fails
     * @throws SecurityException if the current user is not an administrator
     */
    public void saveSettings(
            final String institutionName, final int overdueDays, final int highWorkloadThreshold,
            final int defaultPmInterval, final String categoriesCsv) throws SQLException {
        saveSettings(institutionName, overdueDays, highWorkloadThreshold, defaultPmInterval, categoriesCsv, isReducedMotionEnabled());
    }

    /**
     * Validates and persists application settings, including the reduced-motion preference.
     *
     * @param institutionName institution name to store
     * @param overdueDays overdue threshold in days
     * @param highWorkloadThreshold task count marking a high workload
     * @param defaultPmInterval default preventive maintenance interval in days
     * @param categoriesCsv comma-separated equipment categories
     * @param reducedMotion whether reduced-motion effects are enabled
     * @throws IllegalArgumentException if a supplied value is outside its accepted range or blank
     * @throws SQLException if persistence fails
     * @throws SecurityException if the current user is not an administrator
     */
    public void saveSettings(
            final String institutionName, final int overdueDays, final int highWorkloadThreshold,
            final int defaultPmInterval, final String categoriesCsv, final boolean reducedMotion)
            throws SQLException {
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

    private int getIntSetting(final String key, final int fallback) {
        try {
            String value = settingsDAO.getValue(key, String.valueOf(fallback));
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    /**
     * SQLite persistence for the settings owned by {@link SettingsService}.
     *
     * <p>Each operation uses a short-lived connection obtained from {@link Database}.</p>
     */
    public static class SettingsDAO {
        /**
         * Retrieves all settings in key order.
         *
         * @return settings keyed by setting name
         * @throws SQLException if the query fails
         */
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

        /**
         * Retrieves one setting, returning the supplied default when the key is absent.
         *
         * @param key setting key to retrieve
         * @param defaultValue value to return when the key is not stored
         * @return stored value or the default value
         * @throws SQLException if the query fails
         */
        public String getValue(final String key, final String defaultValue) throws SQLException {
            String sql = "SELECT setting_value FROM app_settings WHERE setting_key = ?;";
            try (Connection conn = Database.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, key);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getString("setting_value") : defaultValue;
                }
            }
        }

        /**
         * Inserts or updates all supplied settings in a single database transaction.
         *
         * @param settings setting names and values to persist
         * @throws SQLException if a statement fails or the transaction cannot be committed
         */
        public void saveAll(final Map<String, String> settings) throws SQLException {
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
