# EquipmentCare Final Submission Report

**Audit date:** 2027-01-01  
**Repository:** https://github.com/THOMASthomas2026/EquipmentCare-Development  
**Audited branch:** `main`

## 1. Project overview

EquipmentCare is a JavaFX desktop application for managing institutional equipment, maintenance requests, technician assignments, repair history and preventive maintenance. It supports Administrator, Technician and Student workflows with role and ownership checks.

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

The active Maven project is the repository root. The audit found an untracked duplicate `EquipmentCare/` tree and generated files outside the tracked project; these were not included in the submission package.

## 4. Documentation verification

Reviewed `README.md` and all five documents in `docs/` against the Java source, JavaFX resources, SQLite implementation and tests. The documentation accurately describes the implemented roles, local database location, supported workflows, security model and test scope. Existing documentation was preserved except for this report, which was refreshed with the current audit evidence.

The presentation record states exactly that the presentation was completed, instructor and audience questions were received, no specific code modification requests were provided, and no presentation-related code modifications were required.

## 5. Testing commands executed and actual results

Executed from the repository root with JDK 25:

```text
mvn clean test
mvn package
```

Results for both commands:

```text
BUILD SUCCESS
Tests run: 25, Failures: 0, Errors: 0, Skipped: 0
```

The tests exercised authentication, all three roles, SQLite initialization and migration, equipment and maintenance workflows, technician assignment, preventive maintenance, settings, role/ownership enforcement, and JavaFX FXML/CSS loading. The JavaFX smoke test successfully loaded the packaged views. No separate manual GUI session was left running; automated UI/resource coverage was used for this audit.

## 6. Build results

Compilation succeeded with Java release 25. Maven packaging succeeded and created:

```text
target/EquipmentCare-1.0-SNAPSHOT.jar
```

The build emitted non-failing runtime warnings for SQLite native access and JavaFX classes loaded from the unnamed module.

## 7. Security audit findings

- No committed OAuth credentials, API keys, access tokens, private keys or database files were found.
- `oauth.properties.example` contains blank placeholders; `.gitignore` excludes local `oauth.properties`.
- Passwords are stored as salted PBKDF2-HMAC-SHA256 hashes.
- Remember-Me and password-reset tokens are stored and validated as hashes with expiry/revocation behavior.
- Demo passwords are intentionally present as classroom-only constants and are documented in `README.md`; they must not be used for real data.
- `.gitignore` excludes `target/`, local databases, IDE metadata, Maven local cache and generated submission artifacts.

## 8. Issues discovered and fixes implemented

No application-code defect was identified by the source/resource audit or the executed test suite. No unnecessary code, architecture or interface changes were made. The only finalization change in this pass is the evidence-based refresh of this report; generated submission artifacts remain excluded from Git tracking.

## 9. Presentation status and feedback record

The presentation was completed. Instructor and audience questions were received. No specific code modification requests were provided, so no presentation-related code modifications were required.

## 10. Final GitHub commit hash

The final release-correction commit is `0b66f7711dfa1cba65b5444ac820f8ccd51a2861`. This report update is the final report-finalization commit in the same release sequence; its resulting `HEAD` is recorded in the completion response. No force-push is permitted or used.

## 11. GitHub repository link

https://github.com/THOMASthomas2026/EquipmentCare-Development

## 12. Submission ZIP location

`EquipmentCare-Final-Submission.zip` at the repository root. It contains the active source, resources, Maven configuration, README, documentation and tests, and excludes `target/`, `.maven-local/`, IDE caches, generated build output, the duplicate nested tree and prior ZIP files.

## 13. Remaining limitations or unresolved issues

- OAuth sign-in and email delivery require locally configured provider credentials/services and were not verified against live providers.
- Data is stored locally per operating-system user; there is no shared server database.
- The project requires JDK 25 and Maven with dependency-download access; it does not bundle a Java runtime.
- The final submission ZIP and generated submission directory are ignored artifacts and are not committed to GitHub.
