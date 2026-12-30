# EquipmentCare Project Documentation

## Overview

EquipmentCare is a JavaFX desktop equipment-management and maintenance system for the Shaggar Institute of Technology. It keeps equipment records, maintenance requests, technician assignments, repair history and preventive-maintenance records in one local application.

The application provides three roles:

- **Administrator:** manages equipment, users and technicians, assigns requests, and reviews reports.
- **Technician:** views assigned work, records progress and completion details, and maintains repair history.
- **Student:** searches equipment, submits maintenance requests, and follows request status and history.

The application also includes registration, password recovery, profile-photo validation, settings, Remember-Me sessions, and optional OAuth sign-in configuration.

## Running

Use JDK 25 and Maven 3.9 or later from the directory containing `pom.xml`:

```text
mvn javafx:run
```

The first run downloads Maven dependencies. No separate database server is required.

## Repository scope

The submission source is the repository root. The untracked nested `EquipmentCare/` directory is not part of the active Maven project and is excluded from the final submission package.
