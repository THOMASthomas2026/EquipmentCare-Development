# Testing Documentation

## Commands executed for final audit

The following commands were executed from the repository root using JDK 25. Maven used a project-local dependency cache because the machine-level Maven repository location was not writable in the audit environment:

```text
mvn clean test
mvn package
```

## Results

Both commands completed with `BUILD SUCCESS`. Each test execution ran **25 tests** with **0 failures, 0 errors and 0 skipped tests**.

The consolidated test source contains coverage for:

- authentication, registration, disabled accounts and all three demo roles;
- Remember-Me and password reset token behavior;
- profile-photo validation and authorization;
- OAuth configuration/provisioning safety behavior;
- SQLite initialization, equipment CRUD and migration;
- JavaFX FXML/CSS resource loading and role dashboards;
- maintenance requests, technician assignment and repair history;
- preventive maintenance, settings and end-to-end workflow;
- student and technician scope enforcement.

The test run emitted two non-failing runtime warnings: SQLite native access is restricted unless explicitly enabled, and JavaFX classes were loaded from the unnamed module. No test failed because of either warning.

## Package result

`mvn package` created `target/EquipmentCare-1.0-SNAPSHOT.jar` after rerunning the test suite.
