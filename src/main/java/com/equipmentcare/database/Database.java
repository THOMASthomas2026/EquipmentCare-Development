package com.equipmentcare.database;

import com.equipmentcare.model.Models.Role;
import com.equipmentcare.model.Models.User;
import com.equipmentcare.service.AuthService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Manages SQLite database location, connections, safe schema migrations, and demo account seeding.
 */
public final class Database {

    private static final Path DEFAULT_DB_PATH =
            Path.of(System.getProperty("user.home"), ".equipmentcare", "equipmentcare.db");

    private static volatile Path databasePath = DEFAULT_DB_PATH;

    private Database() {
    }

    public static Path getDatabasePath() {
        return databasePath;
    }

    public static void setDatabasePath(Path path) {
        if (path == null) {
            throw new IllegalArgumentException("Database path cannot be null.");
        }
        databasePath = path;
    }

    public static void resetDefaultDatabasePath() {
        databasePath = DEFAULT_DB_PATH;
    }

    /**
     * Opens a new SQLite connection with foreign key constraints enabled.
     */
    public static Connection getConnection() throws SQLException {
        ensureParentDirectoryExists();
        String url = "jdbc:sqlite:" + databasePath.toAbsolutePath();
        Connection connection = DriverManager.getConnection(url);
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
            stmt.execute("PRAGMA busy_timeout = 5000;");
        }
        return connection;
    }

    /**
     * Creates or safely migrates the SQLite schema without losing existing data,
     * and seeds default demo accounts and system settings if absent.
     */
    public static void initialize() throws SQLException {
        String createEquipmentTable = """
                CREATE TABLE IF NOT EXISTS equipment (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    category TEXT NOT NULL,
                    serial_number TEXT NOT NULL UNIQUE,
                    location TEXT NOT NULL,
                    purchase_date TEXT,
                    condition TEXT NOT NULL,
                    status TEXT NOT NULL,
                    description TEXT DEFAULT '',
                    model TEXT DEFAULT '',
                    manufacturer TEXT DEFAULT '',
                    warranty_expiry TEXT,
                    assigned_department TEXT DEFAULT '',
                    maintenance_interval_days INTEGER,
                    last_maintenance_date TEXT,
                    next_maintenance_date TEXT
                );
                """;

        String createTechniciansTable = """
                CREATE TABLE IF NOT EXISTS technicians (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    full_name TEXT NOT NULL,
                    specialization TEXT NOT NULL,
                    phone_number TEXT NOT NULL,
                    availability_status TEXT NOT NULL,
                    email TEXT DEFAULT '',
                    active INTEGER NOT NULL DEFAULT 1
                );
                """;

        String createUsersTable = """
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    full_name TEXT NOT NULL,
                    username TEXT NOT NULL UNIQUE,
                    email TEXT DEFAULT '',
                    email_verified INTEGER NOT NULL DEFAULT 0,
                    password_hash TEXT NOT NULL,
                    role TEXT NOT NULL CHECK(role IN ('ADMIN', 'TECHNICIAN', 'STUDENT')),
                    status TEXT NOT NULL CHECK(status IN ('ACTIVE', 'DISABLED')),
                    technician_id INTEGER UNIQUE,
                    profile_photo_path TEXT DEFAULT '',
                    google_subject TEXT DEFAULT '',
                    github_id TEXT DEFAULT '',
                    FOREIGN KEY (technician_id) REFERENCES technicians(id) ON DELETE SET NULL
                );
                """;

        String createRememberTokensTable = """
                CREATE TABLE IF NOT EXISTS remember_tokens (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    selector TEXT NOT NULL UNIQUE,
                    validator_hash TEXT NOT NULL,
                    expires_at TEXT NOT NULL,
                    created_at TEXT NOT NULL,
                    revoked INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                );
                """;

        String createPasswordResetTokensTable = """
                CREATE TABLE IF NOT EXISTS password_reset_tokens (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    token_hash TEXT NOT NULL,
                    expires_at TEXT NOT NULL,
                    used INTEGER NOT NULL DEFAULT 0,
                    created_at TEXT NOT NULL,
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                );
                """;

        String createMaintenanceRequestsTable = """
                CREATE TABLE IF NOT EXISTS maintenance_requests (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    equipment_id INTEGER NOT NULL,
                    fault_title TEXT DEFAULT '',
                    problem_description TEXT NOT NULL,
                    location TEXT DEFAULT '',
                    priority TEXT NOT NULL,
                    request_date TEXT NOT NULL,
                    due_date TEXT,
                    assigned_date TEXT,
                    started_date TEXT,
                    resolved_date TEXT,
                    updated_at TEXT DEFAULT '',
                    technician_id INTEGER,
                    submitted_by_user_id INTEGER,
                    status TEXT NOT NULL,
                    resolution_summary TEXT DEFAULT '',
                    FOREIGN KEY (equipment_id) REFERENCES equipment(id) ON DELETE CASCADE,
                    FOREIGN KEY (technician_id) REFERENCES technicians(id) ON DELETE SET NULL,
                    FOREIGN KEY (submitted_by_user_id) REFERENCES users(id) ON DELETE SET NULL
                );
                """;

        String createMaintenanceRecordsTable = """
                CREATE TABLE IF NOT EXISTS maintenance_records (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    request_id INTEGER NOT NULL,
                    technician_id INTEGER,
                    inspection_findings TEXT DEFAULT '',
                    fault_diagnosis TEXT DEFAULT '',
                    action_taken TEXT NOT NULL,
                    parts_used TEXT DEFAULT '',
                    requester_notes TEXT DEFAULT '',
                    completion_date TEXT NOT NULL,
                    cost REAL NOT NULL DEFAULT 0.0,
                    FOREIGN KEY (request_id) REFERENCES maintenance_requests(id) ON DELETE CASCADE,
                    FOREIGN KEY (technician_id) REFERENCES technicians(id) ON DELETE SET NULL
                );
                """;

        String createPreventiveLogsTable = """
                CREATE TABLE IF NOT EXISTS preventive_maintenance_logs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    equipment_id INTEGER NOT NULL,
                    technician_id INTEGER,
                    scheduled_date TEXT NOT NULL,
                    completed_date TEXT,
                    summary TEXT NOT NULL,
                    notes TEXT DEFAULT '',
                    cost REAL NOT NULL DEFAULT 0.0,
                    status TEXT NOT NULL CHECK(status IN ('Scheduled', 'Completed', 'Cancelled')),
                    FOREIGN KEY (equipment_id) REFERENCES equipment(id) ON DELETE CASCADE,
                    FOREIGN KEY (technician_id) REFERENCES technicians(id) ON DELETE SET NULL
                );
                """;

        String createSettingsTable = """
                CREATE TABLE IF NOT EXISTS app_settings (
                    setting_key TEXT PRIMARY KEY,
                    setting_value TEXT NOT NULL
                );
                """;

        try (Connection connection = getConnection();
             Statement stmt = connection.createStatement()) {
            stmt.execute(createEquipmentTable);
            stmt.execute(createTechniciansTable);
            stmt.execute(createUsersTable);
            stmt.execute(createRememberTokensTable);
            stmt.execute(createPasswordResetTokensTable);
            stmt.execute(createMaintenanceRequestsTable);
            stmt.execute(createMaintenanceRecordsTable);
            stmt.execute(createPreventiveLogsTable);
            stmt.execute(createSettingsTable);

            migrateExistingTablesIfNeeded(connection);
            createIndexes(stmt);
            seedDefaultSettings(connection);
            seedDefaultUsers(connection);
        }
    }

    private static void migrateExistingTablesIfNeeded(Connection connection) throws SQLException {
        // Users profile, email, and OAuth provider ID upgrades
        addColumnIfMissing(connection, "users", "email", "TEXT DEFAULT ''");
        addColumnIfMissing(connection, "users", "email_verified", "INTEGER NOT NULL DEFAULT 0");
        addColumnIfMissing(connection, "users", "profile_photo_path", "TEXT DEFAULT ''");
        addColumnIfMissing(connection, "users", "google_subject", "TEXT DEFAULT ''");
        addColumnIfMissing(connection, "users", "github_id", "TEXT DEFAULT ''");

        // Equipment upgrades
        addColumnIfMissing(connection, "equipment", "description", "TEXT DEFAULT ''");
        addColumnIfMissing(connection, "equipment", "model", "TEXT DEFAULT ''");
        addColumnIfMissing(connection, "equipment", "manufacturer", "TEXT DEFAULT ''");
        addColumnIfMissing(connection, "equipment", "warranty_expiry", "TEXT");
        addColumnIfMissing(connection, "equipment", "assigned_department", "TEXT DEFAULT ''");
        addColumnIfMissing(connection, "equipment", "maintenance_interval_days", "INTEGER");
        addColumnIfMissing(connection, "equipment", "last_maintenance_date", "TEXT");
        addColumnIfMissing(connection, "equipment", "next_maintenance_date", "TEXT");

        // Technician upgrades
        addColumnIfMissing(connection, "technicians", "email", "TEXT DEFAULT ''");
        addColumnIfMissing(connection, "technicians", "active", "INTEGER NOT NULL DEFAULT 1");

        // Maintenance request upgrades
        addColumnIfMissing(connection, "maintenance_requests", "submitted_by_user_id",
                "INTEGER REFERENCES users(id) ON DELETE SET NULL");
        addColumnIfMissing(connection, "maintenance_requests", "fault_title", "TEXT DEFAULT ''");
        addColumnIfMissing(connection, "maintenance_requests", "location", "TEXT DEFAULT ''");
        addColumnIfMissing(connection, "maintenance_requests", "due_date", "TEXT");
        addColumnIfMissing(connection, "maintenance_requests", "assigned_date", "TEXT");
        addColumnIfMissing(connection, "maintenance_requests", "started_date", "TEXT");
        addColumnIfMissing(connection, "maintenance_requests", "resolved_date", "TEXT");
        addColumnIfMissing(connection, "maintenance_requests", "updated_at", "TEXT DEFAULT ''");
        addColumnIfMissing(connection, "maintenance_requests", "resolution_summary", "TEXT DEFAULT ''");

        // Maintenance record upgrades
        addColumnIfMissing(connection, "maintenance_records", "inspection_findings", "TEXT DEFAULT ''");
        addColumnIfMissing(connection, "maintenance_records", "fault_diagnosis", "TEXT DEFAULT ''");
        addColumnIfMissing(connection, "maintenance_records", "parts_used", "TEXT DEFAULT ''");
        addColumnIfMissing(connection, "maintenance_records", "requester_notes", "TEXT DEFAULT ''");
    }

    private static void addColumnIfMissing(Connection connection, String tableName,
                                           String columnName, String columnDefinition) throws SQLException {
        if (!hasColumn(connection, tableName, columnName)) {
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + columnDefinition + ";");
            }
        }
    }

    private static boolean hasColumn(Connection connection, String tableName, String columnName) throws SQLException {
        String sql = "PRAGMA table_info(" + tableName + ");";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                if (columnName.equalsIgnoreCase(rs.getString("name"))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void createIndexes(Statement stmt) throws SQLException {
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_equipment_category ON equipment(category);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_equipment_status ON equipment(status);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_equipment_next_pm ON equipment(next_maintenance_date);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_users_username ON users(username);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_users_role ON users(role);");
        stmt.execute("""
                CREATE UNIQUE INDEX IF NOT EXISTS idx_users_email_unique
                ON users(LOWER(email)) WHERE email IS NOT NULL AND TRIM(email) <> '';
                """);
        stmt.execute("""
                CREATE UNIQUE INDEX IF NOT EXISTS idx_users_google_unique
                ON users(google_subject) WHERE google_subject IS NOT NULL AND TRIM(google_subject) <> '';
                """);
        stmt.execute("""
                CREATE UNIQUE INDEX IF NOT EXISTS idx_users_github_unique
                ON users(github_id) WHERE github_id IS NOT NULL AND TRIM(github_id) <> '';
                """);
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_remember_selector ON remember_tokens(selector);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_reset_token_hash ON password_reset_tokens(token_hash);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_mr_equipment_id ON maintenance_requests(equipment_id);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_mr_technician_id ON maintenance_requests(technician_id);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_mr_submitted_by ON maintenance_requests(submitted_by_user_id);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_mr_status ON maintenance_requests(status);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_mr_priority ON maintenance_requests(priority);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_records_request_id ON maintenance_records(request_id);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_pm_equipment_id ON preventive_maintenance_logs(equipment_id);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_pm_status ON preventive_maintenance_logs(status);");
    }

    private static void seedDefaultSettings(Connection connection) throws SQLException {
        Map<String, String> defaults = new LinkedHashMap<>();
        defaults.put("institution.name", "EquipmentCare Institution");
        defaults.put("maintenance.overdue_days", "7");
        defaults.put("technician.high_workload_threshold", "3");
        defaults.put("preventive.default_interval_days", "90");
        defaults.put("equipment.categories",
                "IT & Computing,Laboratory,Medical,Audio / Visual,HVAC & Facilities,Workshop / Tools,Office Equipment");

        String sql = "INSERT OR IGNORE INTO app_settings (setting_key, setting_value) VALUES (?, ?);";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (Map.Entry<String, String> entry : defaults.entrySet()) {
                ps.setString(1, entry.getKey());
                ps.setString(2, entry.getValue());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void seedDefaultUsers(Connection connection) throws SQLException {
        if (!userExists(connection, AuthService.DEMO_ADMIN_USERNAME)) {
            insertSeedUser(
                    connection,
                    "System Administrator",
                    AuthService.DEMO_ADMIN_USERNAME,
                    "admin@equipmentcare.local",
                    AuthService.DEMO_ADMIN_PASSWORD,
                    Role.ADMIN,
                    null
            );
        } else {
            backfillDemoEmailIfEmpty(connection, AuthService.DEMO_ADMIN_USERNAME, "admin@equipmentcare.local");
        }

        if (!userExists(connection, AuthService.DEMO_TECH_USERNAME)) {
            int technicianId = ensureDemoTechnicianRecord(connection);
            insertSeedUser(
                    connection,
                    "Daniel Kiprop",
                    AuthService.DEMO_TECH_USERNAME,
                    "tech@equipmentcare.local",
                    AuthService.DEMO_TECH_PASSWORD,
                    Role.TECHNICIAN,
                    technicianId
            );
        } else {
            backfillDemoEmailIfEmpty(connection, AuthService.DEMO_TECH_USERNAME, "tech@equipmentcare.local");
        }

        if (!userExists(connection, AuthService.DEMO_STUDENT_USERNAME)) {
            insertSeedUser(
                    connection,
                    "Faith Njeri",
                    AuthService.DEMO_STUDENT_USERNAME,
                    "student@equipmentcare.local",
                    AuthService.DEMO_STUDENT_PASSWORD,
                    Role.STUDENT,
                    null
            );
        } else {
            backfillDemoEmailIfEmpty(connection, AuthService.DEMO_STUDENT_USERNAME, "student@equipmentcare.local");
        }
    }

    private static void backfillDemoEmailIfEmpty(Connection connection, String username, String defaultEmail)
            throws SQLException {
        String sql = """
                UPDATE users
                SET email = ?, email_verified = 1
                WHERE LOWER(username) = LOWER(?)
                  AND (email IS NULL OR TRIM(email) = '')
                  AND NOT EXISTS (SELECT 1 FROM users u2 WHERE LOWER(u2.email) = LOWER(?));
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, defaultEmail);
            ps.setString(2, username);
            ps.setString(3, defaultEmail);
            ps.executeUpdate();
        }
    }

    private static boolean userExists(Connection connection, String username) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE LOWER(username) = LOWER(?) LIMIT 1;";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static int ensureDemoTechnicianRecord(Connection connection) throws SQLException {
        String findSql = """
                SELECT t.id FROM technicians t
                WHERE t.id NOT IN (SELECT technician_id FROM users WHERE technician_id IS NOT NULL)
                ORDER BY t.id ASC LIMIT 1;
                """;
        try (PreparedStatement ps = connection.prepareStatement(findSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }

        String insertTechSql = """
                INSERT INTO technicians (full_name, specialization, phone_number, availability_status, email, active)
                VALUES (?, ?, ?, ?, ?, 1);
                """;
        try (PreparedStatement ps = connection.prepareStatement(insertTechSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, "Daniel Kiprop");
            ps.setString(2, "IT & Electrical Systems");
            ps.setString(3, "+254 712 345 678");
            ps.setString(4, "Available");
            ps.setString(5, "tech@equipmentcare.local");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Failed to create demo technician record.");
    }

    private static void insertSeedUser(Connection connection, String fullName, String username, String email,
                                       String rawPassword, Role role, Integer technicianId) throws SQLException {
        String sql = """
                INSERT INTO users (full_name, username, email, email_verified, password_hash, role, status, technician_id)
                VALUES (?, ?, ?, 1, ?, ?, ?, ?);
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, username);
            ps.setString(3, email);
            ps.setString(4, AuthService.hashPassword(rawPassword));
            ps.setString(5, role.name());
            ps.setString(6, User.STATUS_ACTIVE);
            if (technicianId != null) {
                ps.setInt(7, technicianId);
            } else {
                ps.setNull(7, Types.INTEGER);
            }
            ps.executeUpdate();
        }
    }

    private static void ensureParentDirectoryExists() throws SQLException {
        Path parent = databasePath.toAbsolutePath().getParent();
        if (parent != null) {
            try {
                Files.createDirectories(parent);
            } catch (IOException e) {
                throw new SQLException("Failed to create database directory: " + parent, e);
            }
        }
    }
}
