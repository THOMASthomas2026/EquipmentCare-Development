# EquipmentCare

### Equipment Management and Maintenance System | SIT

**An Academic Software Development Project at Shaggar Institute of Technology (SIT)**

---

## 1. Project Overview

EquipmentCare is a JavaFX desktop application developed to support equipment management and maintenance operations at Shaggar Institute of Technology (SIT).

The system is designed to organize equipment records, manage maintenance activities, coordinate technicians, support preventive maintenance, and maintain equipment-related information in a centralized application.

The project focuses on providing a structured and user-friendly platform for managing equipment throughout its operational lifecycle.

**Project Status:** In Development

---

## 2. Project Objectives

The main objectives of EquipmentCare are to:

- Centralize equipment information and records.
- Organize equipment maintenance activities.
- Support preventive maintenance scheduling.
- Improve coordination between administrators, technicians, and students.
- Maintain user accounts and role-based access.
- Generate reports related to equipment and maintenance activities.
- Provide a consistent desktop interface for system users.
- Reduce reliance on disconnected manual equipment records.

---

## 3. Technologies and Development Tools

The project uses the following technologies and tools:

| Technology | Purpose |
|---|---|
| Java 25 | Core application development |
| JavaFX 25 | Desktop graphical user interface |
| FXML | Interface layout and view definitions |
| CSS | Application styling |
| SQLite | Local database management |
| SQLite JDBC | Database connectivity |
| Maven | Dependency and project management |
| JUnit 5 | Automated testing |
| Git | Version control |
| GitHub | Source code hosting |
| VS Code | Development environment |

---

## 4. System Architecture

EquipmentCare follows a layered architecture to separate interface management, business logic, data access, and database operations.

### Architecture Overview

```text
                 EquipmentCare Application
                            |
                 Presentation Layer
                            |
                       Controllers
                            |
                     Service Layer
                    (Business Logic)
                            |
                  Data Access Layer
                            |
                       DAO Classes
                            |
                    SQLite Database
```

### Package Responsibilities

**Controller Layer**

Handles user interactions, interface events, navigation, and communication between the presentation layer and application services.

**Service Layer**

Contains application logic and coordinates operations between controllers and data access components.

**Database Layer**

Manages database connectivity and data access operations.

**Model Layer**

Contains the application's data structures, organized in the consolidated `Models.java` file.

**Utility Layer**

Provides shared functionality, including interface helpers, branding assets, icons, and other reusable components.

This structure helps keep responsibilities organized and makes the application easier to maintain and extend.

---

## 5. Project Directory Structure

The project uses a consolidated structure that keeps related functionality together while preserving separate components where independent responsibilities are necessary.

```text
EquipmentCare-Development/
│
├── src/
│   ├── main/
│   │   ├── java/com/equipmentcare/
│   │   │   ├── controller/
│   │   │   ├── database/
│   │   │   ├── model/
│   │   │   │   └── Models.java
│   │   │   ├── service/
│   │   │   ├── util/
│   │   │   │   ├── BrandAssets.java
│   │   │   │   ├── IconSystem.java
│   │   │   │   └── UiHelper.java
│   │   │   └── MainApp.java
│   │   │
│   │   └── resources/com/equipmentcare/
│   │       ├── styles/
│   │       │   └── styles.css
│   │       └── view/
│   │           ├── dashboard.fxml
│   │           ├── equipment.fxml
│   │           ├── forgot_password.fxml
│   │           ├── login.fxml
│   │           ├── maintenance.fxml
│   │           ├── preventive.fxml
│   │           ├── profile.fxml
│   │           ├── register.fxml
│   │           ├── reports.fxml
│   │           ├── settings.fxml
│   │           ├── student_dashboard.fxml
│   │           ├── technician_dashboard.fxml
│   │           ├── technicians.fxml
│   │           └── users.fxml
│   │
│   └── test/
│       └── java/com/equipmentcare/
│           └── AllTests.java
│
├── oauth.properties.example
├── pom.xml
└── README.md
```

The directory tree shows the main organization of the application. Some packages contain additional classes that are not individually listed here.

---

## 6. Current Development Progress

The application includes the following development components:

- User authentication and login.
- Role-based navigation.
- Administrator, technician, and student dashboards.
- Equipment management.
- Maintenance management.
- Preventive maintenance functionality.
- Technician management.
- User and profile management.
- Reports.
- Application settings.
- Password recovery components.
- Database integration.
- Shared interface utilities and styling.

The application supports three main user roles:

| User Role | Main Responsibility |
|---|---|
| Administrator | Manages users, equipment, technicians, and system operations |
| Technician | Handles assigned maintenance activities and equipment-related tasks |
| Student | Accesses the student-facing application features |

The implementation of individual modules continues as the project develops.

---

## 7. Installation and Setup

### Prerequisites

Before running the project, ensure that the following are installed:

- Java Development Kit (JDK) 25
- Apache Maven
- Git
- Visual Studio Code or another Java-compatible IDE

### Clone the Repository

```bash
git clone https://github.com/THOMASthomas2026/EquipmentCare-Development.git
```

### Navigate to the Project

```bash
cd EquipmentCare-Development
```

### Build the Project

```bash
mvn clean package
```

### Run Tests

```bash
mvn clean test
```

### Run the Application

```bash
mvn javafx:run
```

The Maven configuration in `pom.xml` manages the project's dependencies and JavaFX execution.

---

## 8. Database Management

EquipmentCare uses SQLite as its database management system.

SQLite provides local database storage without requiring a separately hosted database server.

The database layer is responsible for managing connections and data access operations.

### Main Database Components

- `Database.java` — Database initialization and connection management.
- `UserDAO.java` — User-related database operations.
- `AuthTokenDAO.java` — Authentication token operations.
- `EquipmentDAO.java` — Equipment records.
- `MaintenanceDAO.java` — Maintenance records.
- `PreventiveMaintenanceDAO.java` — Preventive maintenance records.
- `TechnicianDAO.java` — Technician-related records.

The application uses DAO components to separate database operations from interface and business logic.

---

## 9. Authentication and OAuth Configuration

The application includes authentication functionality and role-based access.

### Login and Session Flow

The application follows a login-first startup process:

1. The application checks for a valid remembered session.
2. If the session is valid, the user is directed to the appropriate dashboard.
3. If no valid session exists, the login screen is displayed directly.
4. After successful authentication, the application routes the user according to their role.
5. Logging out clears the authenticated session and returns the user to the login screen.

The application no longer uses a separate landing page.

### OAuth Configuration

An example configuration file is provided:

```text
oauth.properties.example
```

It serves as a template for OAuth-related configuration. Actual credentials and secrets should be kept private and should not be committed to the public repository.

OAuth setup guidance is maintained in this README.

---

## 10. Testing and Quality Assurance

JUnit 5 is used for automated testing.

Testing helps verify application functionality and reduce errors during development.

### Latest Verification Results

| Verification | Result |
|---|---|
| Maven clean test package | Passed |
| Automated tests | 23 passed |
| Test failures | 0 |
| Test errors | 0 |
| Skipped tests | 0 |
| FXML smoke test | Passed |
| JavaFX startup check | Application launched and remained active |

The latest automated verification completed successfully.

The JavaFX startup check did not report a startup exception. However, a complete manual inspection of the desktop interface and interaction with every application workflow remains part of further testing.

---

## 11. Future Development Roadmap

The project will continue to improve through additional implementation, testing, and refinement.

Planned development areas include:

- Completing and refining existing application modules.
- Improving equipment and maintenance workflows.
- Strengthening preventive maintenance functionality.
- Improving report generation.
- Refining the user interface and accessibility.
- Expanding automated test coverage.
- Improving application security and session handling.
- Conducting broader integration and usability testing.
- Preparing the application for final academic demonstration.

---

## 12. Version Control and Collaboration

Git and GitHub are used to manage the source code and coordinate development.

The repository provides a shared location for project files, development updates, and collaboration.

### GitHub Repository

[EquipmentCare-Development](https://github.com/THOMASthomas2026/EquipmentCare-Development)

### Common Git Commands

Check repository status:

```bash
git status
```

Stage changes:

```bash
git add .
```

Commit changes:

```bash
git commit -m "Describe your changes"
```

Push changes:

```bash
git push
```

Team members are encouraged to coordinate their changes and communicate before integrating modifications into the main project.

---

## 13. Project Team

EquipmentCare is developed collaboratively by five students from Shaggar Institute of Technology.

| Team Member | Responsibility |
|---|---|
| Thomas Tadege Eshibel | Project Lead and Integration Coordinator |
| Rekik Fekadu Sime | Authentication and Login Development |
| Tesifaeyesus Habitamu Mihirete | Branding and Visual Assets |
| Alazar Teshome Beyene | User Interface Support |
| Ebisa Mokonnen Dibaba | Visual Development and 3D Graphics |

### Project Lead and Integration Coordinator

**Thomas Tadege Eshibel**

Responsible for coordinating project development, maintaining the GitHub repository, guiding application architecture, integrating team contributions, and overseeing the overall direction of the project.

Each team member contributes to the development process through their assigned responsibilities and collaboration with the rest of the team.

---

## 14. Project Information

| Item | Details |
|---|---|
| Project Name | EquipmentCare |
| Project Type | Academic Software Development Project |
| Institution | Shaggar Institute of Technology (SIT) |
| Application Type | Desktop Application |
| Programming Language | Java |
| User Interface | JavaFX and FXML |
| Database | SQLite |
| Build Tool | Maven |
| Version Control | Git and GitHub |
| Development Status | In Development |
| Team Size | 5 Members |

---

## 15. Application Screenshots

Application screenshots will be added as development progresses.

This section will provide visual documentation of the application's main screens, including:

- Login interface.
- Administrator dashboard.
- Technician dashboard.
- Student dashboard.
- Equipment management.
- Maintenance management.
- Reports and settings.

---

## 16. License

No open-source license has currently been specified for this project.

The project is maintained as an academic software development project at Shaggar Institute of Technology.

---

**EquipmentCare — Bringing equipment management and maintenance operations into one organized desktop platform.**