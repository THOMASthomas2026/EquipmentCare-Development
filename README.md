# EquipmentCare
### Equipment Management and Maintenance System | SIT
**An Academic Software Development Project at Shaggar Institute of Technology (SIT)**
A JavaFX desktop application designed to support equipment management, maintenance operations, technician coordination, and maintenance record tracking through a centralized platform.

**Project Status:** In Development

---

## 1. Project Overview

EquipmentCare is an academic software development project undertaken at Shaggar Institute of Technology (SIT). It is a desktop-based equipment management and maintenance system designed to help organizations manage equipment information, coordinate maintenance activities, monitor maintenance requests, and organize equipment-related records.

The system includes different user roles, allowing administrators, technicians, and other authorized users to interact with the application according to their responsibilities.

Built with Java, JavaFX, SQLite, and Maven, EquipmentCare follows a layered architecture that separates the user interface, business logic, data-access operations, and application models.

## 2. Project Objectives

- Centralize equipment information and management.
- Simplify equipment maintenance request handling.
- Organize maintenance activities and service records.
- Support technician management and coordination.
- Provide preventive maintenance tracking.
- Implement role-based access to system functionality.
- Support user account and profile management.
- Provide reporting capabilities.
- Maintain structured and persistent application data.

## 3. Technologies and Development Tools

| Technology / Tool | Purpose |
|---|---|
| Java 25 | Core programming language |
| JavaFX 25 | Desktop graphical user interface |
| FXML | Interface layout design |
| CSS | User interface styling |
| SQLite | Relational database |
| SQLite JDBC | Database connectivity |
| Maven | Dependency and build management |
| JUnit 5 | Automated testing |
| Git | Version control |
| GitHub | Source code hosting and collaboration |
| Visual Studio Code | Development environment |

## 4. System Architecture

EquipmentCare follows a layered architecture that separates application responsibilities into distinct components.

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

| Package | Responsibility |
|---|---|
| `controller` | Handles user interactions and coordinates application views |
| `database` | Manages database connections and data-access operations |
| `model` | Defines application entities and data structures |
| `service` | Contains business logic and application operations |
| `util` | Provides reusable application and interface utilities |

### Project Directory Structure

The following directory tree reflects the actual project files and folders.

``text
EquipmentCare-Official/
|
+-- src/
|   +---main
|   |   +---java
|   |   |   \---com
|   |   |       \---equipmentcare
|   |   |           |   MainApp.java
|   |   |           |   
|   |   |           +---controller
|   |   |           |       DashboardController.java
|   |   |           |       EquipmentController.java
|   |   |           |       ForgotPasswordController.java
|   |   |           |       LoginController.java
|   |   |           |       MaintenanceController.java
|   |   |           |       PreventiveMaintenanceController.java
|   |   |           |       ProfileController.java
|   |   |           |       RegisterController.java
|   |   |           |       ReportsController.java
|   |   |           |       SettingsController.java
|   |   |           |       StudentDashboardController.java
|   |   |           |       TechnicianController.java
|   |   |           |       TechnicianDashboardController.java
|   |   |           |       UserController.java
|   |   |           |       
|   |   |           +---database
|   |   |           |       AuthTokenDAO.java
|   |   |           |       Database.java
|   |   |           |       EquipmentDAO.java
|   |   |           |       MaintenanceDAO.java
|   |   |           |       PreventiveMaintenanceDAO.java
|   |   |           |       SettingsDAO.java
|   |   |           |       TechnicianDAO.java
|   |   |           |       UserDAO.java
|   |   |           |       
|   |   |           +---model
|   |   |           |       Equipment.java
|   |   |           |       MaintenanceRecord.java
|   |   |           |       MaintenanceRequest.java
|   |   |           |       PreventiveMaintenanceLog.java
|   |   |           |       Role.java
|   |   |           |       Technician.java
|   |   |           |       User.java
|   |   |           |       
|   |   |           +---service
|   |   |           |       AccessControlService.java
|   |   |           |       AuthService.java
|   |   |           |       EmailService.java
|   |   |           |       EquipmentService.java
|   |   |           |       MaintenanceService.java
|   |   |           |       OAuthService.java
|   |   |           |       PasswordResetService.java
|   |   |           |       PreventiveMaintenanceService.java
|   |   |           |       ProfilePhotoService.java
|   |   |           |       SettingsService.java
|   |   |           |       TechnicianService.java
|   |   |           |       UserService.java
|   |   |           |       
|   |   |           \---util
|   |   |                   BrandAssets.java
|   |   |                   IconSystem.java
|   |   |                   OrbitalSpacecraft3D.java
|   |   |                   UiHelper.java
|   |   |                   
|   |   \---resources
|   |       \---com
|   |           \---equipmentcare
|   |               +---styles
|   |               |       styles.css
|   |               |       
|   |               \---view
|   |                       dashboard.fxml
|   |                       equipment.fxml
|   |                       forgot_password.fxml
|   |                       login.fxml
|   |                       maintenance.fxml
|   |                       preventive.fxml
|   |                       profile.fxml
|   |                       register.fxml
|   |                       reports.fxml
|   |                       settings.fxml
|   |                       student_dashboard.fxml
|   |                       technicians.fxml
|   |                       technician_dashboard.fxml
|   |                       users.fxml
|   |                       
|   \---test
|       \---java
|           \---com
|               \---equipmentcare
|                       AuthProfileAndPhotoTest.java
|                       AuthServiceTest.java
|                       EquipmentServiceTest.java
|                       FxmlSmokeTest.java
|                       MaintenanceAndTechnicianServiceTest.java
|                       PreventiveSettingsAndWorkflowTest.java
|                       RbacAndMigrationTest.java
|                       
|
+-- .gitignore
+-- oauth.properties.example
+-- OAUTH_SETUP.md
+-- pom.xml
+-- README.md
``
## 5. Core System Modules

### 5.1 Authentication and User Management

- User registration and login components.
- User profile management.
- Role-based access control.
- Authentication services.
- Password recovery components.
- Google and GitHub OAuth integration components, subject to provider configuration.

### 5.2 Equipment Management

- Equipment information management.
- Equipment records and data-access operations.
- Equipment-related service logic.
- Equipment interface and dashboard integration.

### 5.3 Maintenance Management

- Maintenance request management.
- Maintenance records and history.
- Maintenance workflow components.
- Maintenance service operations.
- Technician-related maintenance coordination.

### 5.4 Preventive Maintenance

- Preventive maintenance management.
- Preventive maintenance records.
- Preventive maintenance logs.
- Dedicated preventive maintenance interface and service components.

### 5.5 Technician Management

- Technician information management.
- Technician-related services.
- Technician dashboard components.
- Maintenance coordination support.

### 5.6 Dashboard and Reporting

- Main application dashboard.
- Student and technician dashboard interfaces.
- Reports interface.
- Equipment and maintenance information presentation.

### 5.7 Profile and Application Settings

- User profile interface.
- Profile photo service components.
- Application settings.
- Settings data-access and service components.

## 6. Current Development Progress

The project source code includes the following foundational components:

- JavaFX application entry point.
- Maven project configuration.
- Controller, model, service, database, and utility packages.
- FXML-based application views.
- CSS-based interface styling.
- SQLite JDBC dependency.
- Equipment and maintenance data models.
- Authentication and user-management components.
- Technician and preventive maintenance components.
- Reporting and dashboard components.
- OAuth configuration template and setup documentation.
- JUnit-based automated test classes.

**Development Note:** The existence of these components does not mean every feature is fully implemented or verified. The application remains under development, including source-code completion, integration, testing, and refinement.

## 7. Development Environment Setup

### Prerequisites

- JDK 25.
- Apache Maven.
- Git.
- A compatible Java IDE such as Visual Studio Code, IntelliJ IDEA, or Eclipse.

### Clone the Repository

```bash
git clone https://github.com/THOMASthomas2026/EquipmentCare-Development.git
```

### Open the Project

1. Open your preferred Java development environment.
2. Select Open Folder or Import Existing Maven Project.
3. Select the cloned EquipmentCare directory.
4. Allow Maven to resolve project dependencies.
5. Verify that the configured JDK is compatible with Java 25.

### Build the Project

```bash
mvn clean compile
```

### Run Automated Tests

```bash
mvn test
```

### Run the JavaFX Application

```bash
mvn javafx:run
```

**Note:** These are the configured Maven development commands. Successful execution depends on the current source code and project configuration.

## 8. Database Management

EquipmentCare uses SQLite as its relational database technology.

SQLite provides a lightweight database solution suitable for desktop applications without requiring a separate database server.

The project includes dedicated data-access classes:

- `UserDAO`
- `EquipmentDAO`
- `MaintenanceDAO`
- `TechnicianDAO`
- `PreventiveMaintenanceDAO`
- `SettingsDAO`
- `AuthTokenDAO`

These classes are organized within the database package and support the application's data-access layer.

## 9. Authentication and OAuth Configuration

The project includes authentication-related services and OAuth integration components.

Configuration documentation is provided in:

- `OAUTH_SETUP.md`
- `oauth.properties.example`

Developers should follow the setup documentation and configure their own provider credentials where required.

**Security Reminder:** Never commit real OAuth client secrets, passwords, API keys, or other private credentials to GitHub.

## 10. Testing and Quality Assurance

EquipmentCare includes automated tests using JUnit 5.

The test suite contains the following test classes:

| Test Class | Testing Area |
|---|---|
| `AuthServiceTest` | Authentication service |
| `AuthProfileAndPhotoTest` | Authentication, profiles, and profile photos |
| `EquipmentServiceTest` | Equipment service operations |
| `MaintenanceAndTechnicianServiceTest` | Maintenance and technician services |
| `PreventiveSettingsAndWorkflowTest` | Preventive maintenance, settings, and workflows |
| `RbacAndMigrationTest` | Role-based access control and migration |
| `FxmlSmokeTest` | FXML interface loading checks |

Run the test suite:

```bash
mvn test
```

Test coverage and successful execution should be verified as development continues.

## 11. Future Development Roadmap

Planned areas for continued development include:

- Completing and refining application workflows.
- Improving authentication and account security.
- Completing equipment management operations.
- Refining maintenance request and assignment workflows.
- Expanding preventive maintenance capabilities.
- Improving technician coordination.
- Enhancing reports and dashboard functionality.
- Expanding automated test coverage.
- Improving application performance and error handling.
- Refining the overall user interface and user experience.

## 12. Version Control and Collaboration

The project uses Git and GitHub for source-code management and collaboration.

**Repository:**  
https://github.com/THOMASthomas2026/EquipmentCare-Development

### Recommended Development Workflow

Update the main branch:

```bash
git checkout main
git pull origin main
```

Create a feature branch:

```bash
git checkout -b feature-your-name
```

After completing your changes:

```bash
git add .
git commit -m "Describe your changes"
git push -u origin feature-your-name
```

Submit a Pull Request on GitHub for review and integration.

### Collaboration Guidelines

- Keep changes focused on assigned functionality.
- Use separate branches for new features and fixes.
- Avoid committing private credentials or generated build files.
- Review changes before merging.
- Communicate before modifying shared application components.
- Keep the main branch synchronized with approved contributions.

## 13. Project Team Members

EquipmentCare is developed collaboratively by five Space Science and Engineering students at Shaggar Institute of Technology (SIT), as an academic software development project.

| **No.** | **Full Name** | **Position / Responsibilities** |
|---|---|---|
| 1 | **Thomas Tadege Eshibel** | Project Lead and Integration Coordinator – Project coordination, system architecture, GitHub repository management, development integration, and overall project direction. |
| 2 | **Rekik Fekadu Sime** | Authentication and Login Development – Login interface, authentication workflows, and related application components. |
| 3 | **Tesifaeyesus Habitamu Mihirete** | Branding and Visual Assets – Application branding, visual assets, icon system, and graphical presentation components. |
| 4 | **Alazar Teshome Beyene** | User Interface Support – Reusable interface utilities and UI helper components. |
| 5 | **Ebisa Mokonnen Dibaba** | Visual Development and 3D Graphics – 3D visual components and spacecraft visualization integration. |

### Team Collaboration

All team members contribute to the development, integration, testing, and improvement of EquipmentCare. The team uses Git and GitHub for version control, source-code management, and collaboration.

Each member contributes to assigned development areas while coordinating changes to shared application components to maintain consistency and integration across the system.

---
## 14. Project Information

| Property | Details |
|---|---|
| Project Name | EquipmentCare |
| Project Type | Academic Desktop Application |
| Academic Institution | Shaggar Institute of Technology (SIT) |
| Primary Language | Java |
| Java Version | 25 |
| GUI Framework | JavaFX |
| Interface Design | FXML and CSS |
| Database | SQLite |
| Database Connectivity | SQLite JDBC |
| Build Tool | Apache Maven |
| Testing Framework | JUnit 5 |
| Version Control | Git |
| Source Code Hosting | GitHub |
| Project Status | In Development |

## 15. Screenshots and Application Preview

Application screenshots will be added as development progresses.

Planned previews include:

- Login and registration interface.
- Main dashboard.
- Equipment management.
- Maintenance management.
- Preventive maintenance.
- Technician dashboard.
- Reports and settings.

## 16. License

No license has currently been specified for this repository. Usage and redistribution permissions should be established by adding an appropriate license file.

---

**EquipmentCare — Bringing equipment management and maintenance operations into one organized desktop platform.**



