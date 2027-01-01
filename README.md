# EquipmentCare

**Equipment Management and Maintenance System | Shaggar Institute of Technology**

EquipmentCare is a JavaFX desktop application that centralizes equipment records, fault reports, technician assignments, repair updates and maintenance history for campus laboratories. It helps students report problems, technicians manage assigned work, and administrators coordinate equipment and maintenance operations from one local system.

## Purpose and problem statement

When laboratory equipment fails, the original report, assignment details and repair progress can become separated across informal messages or paper records. EquipmentCare keeps that information together so users can follow the status of a request and administrators can maintain a reliable equipment and repair history.

## Main features

- Equipment registration, search, status tracking and maintenance-date management.
- Maintenance-request submission, prioritization, assignment and status updates.
- Technician profiles, assigned-work views and repair-history records.
- Preventive-maintenance scheduling and completion logging.
- Role-based dashboards and authorization checks for Administrator, Technician and Student users.
- User registration, account enable/disable controls, profile management and password changes.
- Password recovery with expiring single-use reset tokens.
- Remember-Me sessions with revocable tokens.
- Optional GitHub and Google sign-in configuration without committed credentials.
- Local SQLite persistence with schema initialization and migration support.
- Dark/brass technical-luxury visual design using JavaFX FXML and CSS.

## Technologies used

- **Java 25**
- **JavaFX 25** and FXML
- **Apache Maven 3.9+**
- **SQLite** with the Xerial SQLite JDBC driver
- **JDBC** for database access
- **JUnit 5** for automated tests

## System architecture

EquipmentCare follows a layered desktop-application structure:

```text
JavaFX views (FXML + CSS)
        ↓
Controllers (screen events and navigation)
        ↓
Services (business rules, authentication and authorization)
        ↓
DAOs (SQL queries and persistence)
        ↓
SQLite database (.equipmentcare/equipmentcare.db)
```

The `model` package contains domain records and enums. `AccessControlService` and service-layer checks enforce role and ownership boundaries. `MainApp` initializes the database and opens the appropriate role dashboard after sign-in.

## User roles

| Role | Responsibilities |
| --- | --- |
| **Administrator** | Manage equipment, users and technicians; assign maintenance requests; review reports and maintenance history. |
| **Technician** | View assigned work, update request progress, record repair actions and review repair history. |
| **Student** | Search equipment, submit fault reports and follow the status and history of personal requests. |

## Installation requirements

Install the following before running the project:

1. JDK 25.
2. Apache Maven 3.9 or later.
3. A desktop environment capable of initializing JavaFX.
4. Internet access on the first build so Maven can download JavaFX, SQLite JDBC and test dependencies.

Verify the Java installation with:

```sh
java -version
mvn -version
```

Maven should report Java 25. If it reports another version, set `JAVA_HOME` to the JDK 25 installation and reopen the terminal.

## Setup and execution

Open a terminal in the directory containing `pom.xml`:

```sh
mvn clean test
mvn javafx:run
```

To build the packaged JAR:

```sh
mvn clean package
```

No separate database server or SQL installation script is required. Maven downloads the declared dependencies during the first build. The build does not bundle a Java runtime.

## Demo accounts

The application creates these classroom demonstration accounts on first use. Do not use them with personal or confidential data.

| Role | Username | Password | Typical actions |
| --- | --- | --- | --- |
| Administrator | `admin` | `admin123` | Manage equipment, users and technicians; assign repairs; review reports. |
| Student | `student` | `student123` | Find equipment, report faults and follow requests. |
| Technician | `tech` | `tech123` | Review assigned tasks, record progress and check repair history. |

## Example end-to-end workflow

1. Sign in as **Administrator** and add a projector with a unique asset code and location.
2. Sign in as **Student**, find the projector and submit a fault report.
3. Return to **Administrator**, open Maintenance and assign the request to the technician linked to `tech`.
4. Sign in as **Technician**, mark the task in progress, record the repair action and resolve it.
5. Sign in as **Student** and review the updated status and repair history.

## Database storage

The default database is stored at:

```text
<user home>/.equipmentcare/equipmentcare.db
```

On Windows this is `%USERPROFILE%\.equipmentcare\equipmentcare.db`. Records are local to the operating-system user and are not synchronized between computers. Close the application before copying the database for backup. Tests use isolated temporary databases.

## Testing

Run the complete automated test suite with:

```sh
mvn clean test
```

The tests cover authentication, registration, demo roles, token behavior, SQLite initialization and migration, equipment records, maintenance and preventive-maintenance workflows, technician management, settings, role/ownership access control, and JavaFX FXML/CSS resource loading.

## Source code structure

```text
src/main/java/com/equipmentcare/
├── MainApp.java                 Application entry point and navigation
├── controller/                  JavaFX screen controllers
├── database/                    SQLite bootstrap and DAO classes
├── model/                       Domain records and enums
├── service/                     Business, auth and authorization services
└── util/                        Branding, icons and UI helpers

src/main/resources/com/equipmentcare/
├── view/                        FXML screens
├── styles/                      JavaFX CSS theme
└── assets/                      Packaged portrait and brand assets

src/test/java/com/equipmentcare/
└── AllTests.java                JUnit 5 test suite
```

## Documentation

The project documentation is maintained in [`docs/`](docs/):

- [Project Documentation](docs/PROJECT-DOCUMENTATION.md)
- [Source-Code Documentation](docs/SOURCE-CODE-DOCUMENTATION.md)
- [Database Documentation](docs/DATABASE-DOCUMENTATION.md)
- [Testing Documentation](docs/TESTING-DOCUMENTATION.md)
- [Presentation Feedback Record](docs/PRESENTATION-FEEDBACK.md)
- [Final Submission Report](docs/FINAL-SUBMISSION-REPORT.md)

## Team

| Team member | Main contribution |
| --- | --- |
| Thomas Tadege Eshibel | Project leadership and integration |
| Rekik Fekadu Sime | Authentication and login development |
| Tesifaeyesus Habitamu Mihirete | Branding and visual assets |
| Alazar Teshome Beyene | User-interface support |
| Ebisa Mokonnen Dibaba | Visual development and 3D graphics |

## GitHub Repository

[https://github.com/THOMASthomas2026/EquipmentCare-Development](https://github.com/THOMASthomas2026/EquipmentCare-Development)
