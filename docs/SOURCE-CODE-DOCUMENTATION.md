# Source-Code Documentation

## Structure

- `src/main/java/com/equipmentcare/MainApp.java` — JavaFX application entry point, initialization and role-based navigation.
- `controller/` — JavaFX screen controllers for authentication, dashboards, equipment, maintenance, users, technicians, reports, profiles and settings.
- `service/` — authentication, authorization, equipment, maintenance, preventive-maintenance, user, profile, settings, OAuth and password-reset business logic.
- `database/` — SQLite connection/bootstrap code and DAO classes.
- `model/Models.java` — domain records/enums, including equipment, users, roles, technicians and maintenance entities.
- `util/` — brand assets, icons, UI helpers and palette/theme support.
- `src/main/resources/com/equipmentcare/view/` — FXML screens.
- `src/main/resources/com/equipmentcare/styles/styles.css` — dark/brass visual theme.
- `src/main/resources/com/equipmentcare/assets/portraits/` — packaged portrait assets and source attribution.

## Navigation and authorization

`MainApp` initializes SQLite, restores an optional Remember-Me session, and selects the dashboard based on `ADMIN`, `TECHNICIAN` or `STUDENT`. `AccessControlService` and service-layer checks enforce role and ownership boundaries; the test suite verifies that students and technicians cannot access out-of-scope records.

## Security-relevant implementation

Passwords are stored as salted PBKDF2-HMAC-SHA256 hashes. Remember-Me and password-reset values are stored as hashes or revocable records rather than plaintext passwords. OAuth credentials are read from environment variables, system properties or an untracked local `oauth.properties` file; `oauth.properties.example` contains blank placeholders only.
