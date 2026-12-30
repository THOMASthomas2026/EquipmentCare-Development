# Database Documentation

EquipmentCare uses the Xerial SQLite JDBC driver. `Database.initialize()` creates the parent directory, opens a JDBC SQLite connection, creates or migrates the schema in a transaction, adds indexes and seeds safe demonstration data when needed.

## Runtime location

The default database is stored at:

```text
<user home>/.equipmentcare/equipmentcare.db
```

Tests override the path with temporary files, so test data is isolated from a user's normal database.

## Tables

- `equipment` — asset identity, location, condition, status and maintenance dates.
- `technicians` — technician profiles, specialization, contact and availability.
- `users` — accounts, role/status, password hashes, optional technician link and OAuth identities.
- `remember_tokens` — expiring, revocable Remember-Me sessions.
- `password_reset_tokens` — expiring, single-use password reset hashes.
- `maintenance_requests` — faults, priorities, dates, assignments, status and resolution summary.
- `maintenance_records` — technician findings, actions, parts, cost and completion history.
- `preventive_maintenance_logs` — scheduled/completed/cancelled preventive work.
- `app_settings` — persisted application settings.

Foreign keys use the relationships implemented in `Database.java`, including cascade deletion for equipment/request-owned records and `SET NULL` for optional assignments. Existing schemas are migrated by the application rather than requiring a separate SQL installation script.
