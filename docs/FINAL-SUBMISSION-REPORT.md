# EquipmentCare Final Submission Report

**Audit date:** 2027-01-01  
**Repository:** https://github.com/THOMASthomas2026/EquipmentCare-Development  
**Audited branch:** `main`

## 1. Project overview

EquipmentCare is a JavaFX desktop application for managing institutional equipment, maintenance requests, technician assignments, repair history and preventive maintenance. It supports Administrator, Technician and Student workflows with role and ownership checks.

## 2. Technologies used

- Java 25
- JavaFX 25 and FXML
- Apache Maven 3.9+
- SQLite through Xerial SQLite JDBC
- JDBC
- JUnit 5

## 3. Documentation and repository structure

The active Maven project is the repository root. It contains the application source, JavaFX resources, tests, `pom.xml`, `README.md`, `oauth.properties.example`, and six documentation files in `docs/`:

- `PROJECT-DOCUMENTATION.md`
- `SOURCE-CODE-DOCUMENTATION.md`
- `DATABASE-DOCUMENTATION.md`
- `TESTING-DOCUMENTATION.md`
- `PRESENTATION-FEEDBACK.md`
- `FINAL-SUBMISSION-REPORT.md`

The presentation record states only that instructor and audience questions were received. No specific code modification or correction requests were provided, and no presentation-related code modifications were claimed.

## 4. Testing and build verification

The following commands were executed from the repository root using JDK 25 and the project-local Maven cache:

```text
mvn clean test
mvn package
```

Both commands completed successfully. The test suite reported:

```text
Tests run: 25, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

The tests cover authentication, all three roles, SQLite initialization and migration, equipment and maintenance workflows, technician assignment, preventive maintenance, settings, role/ownership enforcement, and JavaFX FXML/CSS loading. OAuth provider sign-in and SMTP email delivery require local provider credentials and were not verified against live external services.

## 5. Security and data storage

- The default database is stored at `<user home>/.equipmentcare/equipmentcare.db`.
- Passwords use salted PBKDF2-HMAC-SHA256 hashes.
- Remember-Me and password-reset tokens use hashed, expiring and revocable records.
- `oauth.properties.example` contains configuration placeholders only; local `oauth.properties` is ignored.
- No committed database files, private keys, API keys or provider credentials were found.

## 6. Final submission package

The authoritative final package is the local ignored file `EquipmentCare-Final-Submission.zip`, generated from the matching `EquipmentCare-Final-Submission/` directory. It contains:

- all active Java source files;
- JavaFX FXML, CSS and image resources;
- `pom.xml` and `oauth.properties.example`;
- the synchronized `README.md`;
- all six files in `docs/`; and
- the JUnit test source.

The package excludes `target/`, `.git/`, IDE metadata, temporary files, and unrelated nested repositories. The duplicate root-level `FINAL-SUBMISSION-REPORT.md` was removed; the authoritative copy is `docs/FINAL-SUBMISSION-REPORT.md`.

`EquipmentCare-Final.zip` was an outdated tracked duplicate containing an older nested project tree and stale README. It was removed from Git tracking and added to `.gitignore`; its local copy was not deleted. `EquipmentCare-Final-Submission.zip` remains ignored and is intentionally not committed to GitHub.

## 7. Nested repository status

The untracked `EquipmentCare/` directory is a separate Git repository with its own history and earlier implementation. It was inspected and preserved unchanged. It is not part of the active project or final submission package.

## 8. GitHub synchronization

The README, documentation corrections, `.gitignore` update and removal of the outdated tracked archive were committed on `main` in correction commit `db07986213d2d97cc2a98c213ccd7357bfdaed84`. This report update is committed immediately afterward without rewriting history; the resulting final commit hash is reported in the completion response.

## 9. Remaining limitations

- OAuth sign-in and SMTP email delivery require local provider configuration and were not tested against live services.
- Data is stored locally per operating-system user; there is no shared server database.
- The project requires JDK 25 and Maven dependency-download access and does not bundle a Java runtime.
