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
 * Looks after the application's SQLite database: where the file is, how to connect to it, and how to
 * set it up.
 *
 * <p>Call {@link #initialize()} once when the application starts, before anything else uses the
 * database. After that, {@link #getConnection()} gives a new connection every time. Close each
 * connection when you have finished with it, ideally with try-with-resources.</p>
 *
 * <p>Unless you choose another place, the database is the file
 * {@code .equipmentcare/equipmentcare.db} in the user's home folder. You do not create objects of this
 * class; call its methods directly.</p>
 */
public final class Database {

    /** Where the database file is kept unless another place is chosen. */
    private static final Path DEFAULT_DB_PATH =
            Path.of(System.getProperty("user.home"), ".equipmentcare", "equipmentcare.db");

    /** The database file being used now. A change is seen by the whole application at once. */
    private static volatile Path databasePath = DEFAULT_DB_PATH;

    /**
     * Stops other code from creating objects of this class.
     */
    private Database() {
    }

    /**
     * Tells you which database file is being used.
     *
     * @return the location of the file
     */
    public static Path getDatabasePath() {
        return databasePath;
    }

    /**
     * Switches to a different database file. Connections that are already open keep using the old one.
     *
     * <p>If the new file is empty, call {@link #initialize()} to set it up.</p>
     *
     * @param path the new location; cannot be {@code null}
     * @throws IllegalArgumentException if {@code path} is {@code null}
     */
    public static void setDatabasePath(Path path) {
        if (path == null) {
            throw new IllegalArgumentException("Database path cannot be null.");
        }
        databasePath = path;
    }

    /**
     * Switches back to the usual database file.
     */
    public static void resetDefaultDatabasePath() {
        databasePath = DEFAULT_DB_PATH;
    }

    /**
     * Opens a new connection to the database.
     *
     * <p>The folder for the database is created if needed. The connection does not allow links to records
     * that do not exist, and if the database is busy it waits up to 5 seconds before giving up.</p>
     *
     * @return an open connection, which you must close
     * @throws SQLException if the folder cannot be created or the database cannot be opened
     */
    public static Connection getConnection() throws SQLException {
        ensureParentDirectoryExists();
        String url = "jdbc:sqlite:" + databasePath.toAbsolutePath();
        Connection connection = DriverManager.getConnection(url);
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
            stmt.execute("PRAGMA busy_timeout = 5000;");
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
        return connection;
    }

    /**
     * Sets up the database so the application can use it. Existing data is kept.
     *
     * <p>It does these things in order:</p>
     * <ol>
     *   <li>Creates any missing tables.</li>
     *   <li>Adds any columns that are missing from older databases.</li>
     *   <li>Checks that no two users share an email address, Google account or GitHub account.</li>
     *   <li>Creates any missing indexes.</li>
     *   <li>Adds any missing default settings.</li>
     *   <li>If there are no users at all, creates the three demo accounts.</li>
     * </ol>
     *
     * <p>You can safely call this every time the application starts. If any step fails, all the changes
     * are undone, so the database is never left half set up.</p>
     *
     * @throws SQLException if the database cannot be set up, or if two users share an email address,
     *         Google account or GitHub account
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
            connection.setAutoCommit(false);
            try {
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
                checkNoDuplicateAccounts(connection);
                createIndexes(stmt);
                seedDefaultSettings(connection);
                seedDefaultUsers(connection);
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    /**
     * Brings a database made by an older version up to date by adding the missing columns. Nothing is
     * removed or changed.
     *
     * @param connection an open connection, which this method leaves open
     * @throws SQLException if a column cannot be added
     */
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

    /**
     * Adds a column to a table, unless the table already has it.
     *
     * <p>The values go straight into the SQL command, so only use names written in the code, never text
     * typed by a user.</p>
     *
     * @param connection an open connection, which this method leaves open
     * @param tableName the table to change
     * @param columnName the column to add
     * @param columnDefinition the type of the column and its rules
     * @throws SQLException if the column cannot be added
     */
    private static void addColumnIfMissing(Connection connection, String tableName,
                                           String columnName, String columnDefinition) throws SQLException {
        if (!hasColumn(connection, tableName, columnName)) {
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + columnDefinition + ";");
            }
        }
    }

    /**
     * Checks whether a table already has a column. Capital and small letters are treated the same.
     *
     * <p>Never pass text typed by a user as the table name.</p>
     *
     * @param connection an open connection, which this method leaves open
     * @param tableName the table to look in
     * @param columnName the column to look for
     * @return {@code true} if the table has the column
     * @throws SQLException if the table cannot be read
     */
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

    /**
     * Makes sure no two users share an email address, Google account or GitHub account.
     *
     * <p>Without this check, shared values would stop the application from starting with an error that
     * does not say which users are affected.</p>
     *
     * @param connection an open connection, which this method leaves open
     * @throws SQLException naming the users, if any of them share one of these values
     */
    private static void checkNoDuplicateAccounts(Connection connection) throws SQLException {
        requireUnique(connection, "LOWER(email)", "email", "email address");
        requireUnique(connection, "google_subject", "google_subject", "Google account");
        requireUnique(connection, "github_id", "github_id", "GitHub account");
    }

    /**
     * Reports an error if two users have the same value in a column. Empty values are ignored.
     *
     * <p>The values go straight into the SQL command, so only use text written in the code.</p>
     *
     * @param connection an open connection, which this method leaves open
     * @param expression what to compare, for example {@code LOWER(email)}
     * @param column the column that must not be empty
     * @param label the words used for this value in the error message
     * @throws SQLException if two users share a value, or if the table cannot be read
     */
    private static void requireUnique(Connection connection, String expression, String column, String label)
            throws SQLException {
        String sql = "SELECT GROUP_CONCAT(username, ', ') FROM users"
                + " WHERE " + column + " IS NOT NULL AND TRIM(" + column + ") <> ''"
                + " GROUP BY " + expression + " HAVING COUNT(*) > 1 LIMIT 1;";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                throw new SQLException("These users share the same " + label + ": " + rs.getString(1)
                        + ". Change or clear it for all but one of them, then start the application again.");
            }
        }
    }

    /**
     * Creates any missing indexes. Indexes make searching faster.
     *
     * <p>Three of them also stop two users from having the same email address, Google account or GitHub
     * account. Empty values are allowed any number of times.</p>
     *
     * @param stmt an open statement, which this method leaves open
     * @throws SQLException if an index cannot be created
     */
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

    /**
     * Adds the default settings. A setting that already exists is not changed.
     *
     * @param connection an open connection, which this method leaves open
     * @throws SQLException if the settings cannot be saved
     */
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

    /**
     * Creates the demo administrator, technician and student accounts, but only when the database has no
     * users. A demo account that you delete or rename is therefore not created again.
     *
     * <p>Their usernames and passwords are written in {@link AuthService}, so change the passwords before
     * real use.</p>
     *
     * <p>If there are already users, this only adds the email address to a demo account that has none.</p>
     *
     * @param connection an open connection, which this method leaves open
     * @throws SQLException if the accounts cannot be saved
     */
    private static void seedDefaultUsers(Connection connection) throws SQLException {
        if (!hasAnyUser(connection)) {
            insertSeedUser(
                    connection,
                    "System Administrator",
                    AuthService.DEMO_ADMIN_USERNAME,
                    "admin@equipmentcare.local",
                    AuthService.DEMO_ADMIN_PASSWORD,
                    Role.ADMIN,
                    null
            );
            insertSeedUser(
                    connection,
                    "Daniel Kiprop",
                    AuthService.DEMO_TECH_USERNAME,
                    "tech@equipmentcare.local",
                    AuthService.DEMO_TECH_PASSWORD,
                    Role.TECHNICIAN,
                    ensureDemoTechnicianRecord(connection)
            );
            insertSeedUser(
                    connection,
                    "Faith Njeri",
                    AuthService.DEMO_STUDENT_USERNAME,
                    "student@equipmentcare.local",
                    AuthService.DEMO_STUDENT_PASSWORD,
                    Role.STUDENT,
                    null
            );
            return;
        }

        backfillDemoEmailIfEmpty(connection, AuthService.DEMO_ADMIN_USERNAME, "admin@equipmentcare.local");
        backfillDemoEmailIfEmpty(connection, AuthService.DEMO_TECH_USERNAME, "tech@equipmentcare.local");
        backfillDemoEmailIfEmpty(connection, AuthService.DEMO_STUDENT_USERNAME, "student@equipmentcare.local");
    }

    /**
     * Gives a demo account its email address and marks the address as verified.
     *
     * <p>Nothing happens if the account already has an email address, or if another user is using this
     * one.</p>
     *
     * @param connection an open connection, which this method leaves open
     * @param username the demo account's username
     * @param defaultEmail the email address to add
     * @throws SQLException if the account cannot be updated
     */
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

    /**
     * Checks whether the database has at least one user.
     *
     * @param connection an open connection, which this method leaves open
     * @return {@code true} if there is a user
     * @throws SQLException if the users cannot be read
     */
    private static boolean hasAnyUser(Connection connection) throws SQLException {
        String sql = "SELECT 1 FROM users LIMIT 1;";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next();
        }
    }

    /**
     * Gets the technician profile for the demo technician account, creating it if needed.
     *
     * <p>A profile is reused only if it has the demo email address, so the demo account never takes over
     * a real technician's profile.</p>
     *
     * @param connection an open connection, which this method leaves open
     * @return the ID number of the profile
     * @throws SQLException if the profile cannot be read or created
     */
    private static int ensureDemoTechnicianRecord(Connection connection) throws SQLException {
        String findSql = """
                SELECT id FROM technicians
                WHERE LOWER(email) = 'tech@equipmentcare.local'
                ORDER BY id ASC LIMIT 1;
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
        try (PreparedStatement ps = connection.prepareStatement(insertTechSql)) {
            ps.setString(1, "Daniel Kiprop");
            ps.setString(2, "IT & Electrical Systems");
            ps.setString(3, "+254 712 345 678");
            ps.setString(4, "Available");
            ps.setString(5, "tech@equipmentcare.local");
            ps.executeUpdate();
        }
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid();")) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new SQLException("Failed to create demo technician record.");
    }

    /**
     * Saves a new active user whose email address is marked as verified. The password is scrambled
     * (hashed) first, so the real password is never saved.
     *
     * @param connection an open connection, which this method leaves open
     * @param fullName the user's full name
     * @param username the name used to sign in
     * @param email the user's email address
     * @param rawPassword the password as typed
     * @param role administrator, technician or student
     * @param technicianId the ID of the user's technician profile, or {@code null} if there is none
     * @throws SQLException if the user cannot be saved
     */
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

    /**
     * Creates the folder that holds the database file, if it does not exist yet.
     *
     * @throws SQLException if the folder cannot be created
     */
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
