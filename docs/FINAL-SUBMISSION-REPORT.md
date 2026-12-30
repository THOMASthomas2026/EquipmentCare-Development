# EquipmentCare Final Submission Report

**Audit date:** 2026-12-30  
**Repository:** https://github.com/THOMASthomas2026/EquipmentCare-Development

## 1. Project overview

EquipmentCare is a JavaFX desktop application for managing institutional equipment, maintenance requests, technician assignments, repair history and preventive maintenance. It supports Administrator, Technician and Student workflows with role and ownership enforcement.

## 2. Technologies used

- Java 25
- JavaFX 25 and FXML
- Apache Maven
- SQLite through Xerial SQLite JDBC
- JDBC
- JUnit 5

## 3. Final repository structure

```text
pom.xml
README.md
oauth.properties.example
src/main/java/com/equipmentcare/
src/main/resources/com/equipmentcare/
src/test/java/com/equipmentcare/AllTests.java
docs/
```

The active root contains 40 Java source files, 26 packaged resources and one consolidated test source containing nested test classes. The untracked nested `EquipmentCare/` duplicate tree and Maven/build caches are not submission content.

## 4. Documentation verification

`README.md` was checked against the Java 25/Maven/JavaFX/SQLite implementation, runtime database location, roles, demo workflow and test scope. The following focused documents were added because no root `docs/` directory was present during the audit:

- `PROJECT-DOCUMENTATION.md`
- `SOURCE-CODE-DOCUMENTATION.md`
- `DATABASE-DOCUMENTATION.md`
- `TESTING-DOCUMENTATION.md`
- `PRESENTATION-FEEDBACK.md`

## 5. Testing commands and actual results

Executed:

```text
mvn clean test
mvn package
```

Both commands passed. Each run reported **25 tests, 0 failures, 0 errors, 0 skipped**. The tests verified SQLite initialization/operations, authentication, all three roles, FXML/CSS loading, maintenance and preventive-maintenance workflows, migrations and role/ownership access control.

## 6. Build results

Compilation succeeded with Java release 25. Packaging succeeded and produced `target/EquipmentCare-1.0-SNAPSHOT.jar`. JavaFX resource loading passed through the FXML smoke/workflow tests.

## 7. Security audit findings

- No committed OAuth credentials, API keys or tokens were found.
- `oauth.properties.example` contains blank placeholders and `.gitignore` excludes `oauth.properties`.
- Passwords are hashed with salted PBKDF2-HMAC-SHA256 before database storage.
- Remember-Me and password-reset tokens are stored/validated using hashes and revocation/expiry rules.
- Demo passwords are intentionally present as classroom demo constants and are documented in `README.md`; they must not be used for real data.
- The tracked root file named `database` was an incorrectly named duplicate of `AuthTokenDAO.java`, not a SQLite database. It was removed from the submission source.
- Generated `target/` output and temporary Maven cache are excluded from submission content; no sensitive user database is included.

## 8. Issues discovered and fixes

The only repository defect requiring correction was the stray, incorrectly named root `database` source duplicate. It was removed. No application-code defect was found by the executed tests or resource audit, so no unnecessary redesign or code rewrite was made.

## 9. Presentation status and feedback

The presentation was completed and instructor/audience questions were received. No specific code modification requests were provided, and no presentation-related code modifications were required.

## 10. Final GitHub commit hash

The final audited application/documentation commit is `a7beb9c59caad6724efbcc90f3514b211fc15c34`. The report-finalization commit is created immediately after this report update; the exact resulting `HEAD` is also provided in the completion response.

## 11. GitHub repository link

https://github.com/THOMASthomas2026/EquipmentCare-Development

## 12. Submission ZIP location

`EquipmentCare-Final-Submission.zip` at the repository root. It contains the active project source, resources, tests, Maven configuration, README and `docs/`, while excluding `target/`, `.maven-local/`, IDE caches and the untracked duplicate tree.

## 13. Remaining limitations

- OAuth sign-in and email delivery require locally configured credentials/services and were therefore verified for safe unconfigured behavior, not against live providers.
- The application stores data locally per operating-system user; it has no shared server database or bundled JRE.
- The normal JavaFX launcher was not left running during the audit; automated FXML/toolkit tests verified view loading and role dashboard behavior.
- Maven emitted non-failing Java 25 warnings for SQLite native access and JavaFX unnamed-module loading.
