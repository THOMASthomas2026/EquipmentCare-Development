# EquipmentCare

### Equipment Management and Maintenance System
**Shaggar Institute of Technology**

EquipmentCare is a JavaFX desktop application developed to make equipment management and maintenance easier to organize in campus laboratories.

When equipment breaks down, reporting the problem is only the beginning. Someone needs to review the request, assign a technician, track the repair, and keep a record of what was done. When these steps are handled through separate messages or paper records, it becomes difficult to follow the progress of a repair.

EquipmentCare brings these activities together in one application. Students can report equipment problems and follow their requests, technicians can manage assigned maintenance tasks, and administrators can oversee equipment, users, technicians, and maintenance activities.

This project was developed as an academic software engineering project at Shaggar Institute of Technology. It uses JavaFX for the desktop interface and SQLite for local data storage.

---

## Table of Contents

- [Project Overview](#project-overview)
- [Key Features](#key-features)
- [Technologies Used](#technologies-used)
- [System Architecture](#system-architecture)
- [User Roles](#user-roles)
- [Getting Started](#getting-started)
- [Demo Accounts](#demo-accounts)
- [Example Workflow](#example-workflow)
- [Database and Data Storage](#database-and-data-storage)
- [Testing](#testing)
- [Project Structure](#project-structure)
- [Documentation](#documentation)
- [Development Team](#development-team)
- [GitHub Repository](#github-repository)

---

## Project Overview
The main goal of EquipmentCare is to provide a centralized way to manage laboratory equipment and its maintenance history.

Instead of keeping equipment records, fault reports, technician assignments, and repair updates in separate places, the application connects these activities through a shared local database.

The system is designed around three types of users, each with different responsibilities and access permissions.

## Key Features
EquipmentCare includes the following functionality:

**Equipment Management**

- Register and manage laboratory equipment.
- Search equipment and view its current status.
- Maintain equipment information and maintenance dates.
**Maintenance Management**

- Submit and manage equipment fault reports.
- Set request priorities and assign technicians.
- Track maintenance progress and repair status.
- Keep a history of completed maintenance activities.
**Technician Management**

- Maintain technician profiles.
- View assigned maintenance tasks.
- Record repair progress and completed work.
**Preventive Maintenance**

- Schedule preventive maintenance activities.
- Record maintenance completion.
**User and Account Management**

- Role-based dashboards and access permissions.
- User registration and account management.
- Profile settings and password changes.
- Password recovery using expiring, single-use reset tokens.
- Remember-Me sessions with revocable tokens.
**Additional Features**

- Optional GitHub and Google sign-in configuration.
- Local SQLite database with initialization and migration support.
- JavaFX interface with a dark and brass visual theme.

## Technologies Used
The application was built using the following technologies:

| Technology | Purpose |
| --- | --- |
| Java 25 | Main programming language |
| JavaFX 25 | Desktop user interface |
| FXML | Design and organization of application screens |
| CSS | Interface styling |
| Apache Maven 3.9+ | Dependency and build management |
| SQLite | Local database |
| JDBC | Communication between Java and SQLite |
| JUnit 5 | Automated software testing |

## System Architecture
EquipmentCare follows a layered architecture that separates the user interface, application logic, and database operations.

The main application flow is:

```
        JavaFX Views (FXML + CSS)
                  |
                  v
             Controllers
                  |
                  v
               Services
                  |
                  v
                 DAOs
                  |
                  v
             SQLite Database
```
Each layer has a specific responsibility:

- **Views:** Display application screens and collect user input.
- **Controllers:** Handle screen events, user interactions, and navigation.
- **Services:** Implement business rules, authentication, and authorization.
- **DAOs:** Handle database queries and data persistence.
- **Models:** Represent application entities, records, and enumerations.
The `AccessControlService` and service-layer authorization checks help enforce role-based permissions and ownership restrictions.

The `MainApp` class initializes the application and coordinates navigation to the appropriate dashboard after authentication.

This separation makes the application easier to understand, maintain, test, and extend.

## User Roles
EquipmentCare supports three main user roles.

| User Role | Main Responsibilities |
| --- | --- |
| **Administrator** | Manages equipment, users, and technicians; assigns maintenance requests and reviews reports and maintenance history. |
| **Technician** | Reviews assigned tasks, updates repair progress, records maintenance activities, and checks repair history. |
| **Student** | Searches for equipment, reports faults, and follows the progress of personal maintenance requests. |
Each role has access to the functions relevant to its responsibilities.

## Getting Started

### Prerequisites
Before running the application, make sure the following are installed:

1. JDK 25.
2. Apache Maven 3.9 or later.
3. A desktop environment that supports JavaFX.
4. Internet access for downloading project dependencies during the first build.
Verify your installations:

```
java -version
mvn -version
```
Maven should use Java 25. If another Java version is detected, configure `JAVA_HOME` to point to your JDK 25 installation and reopen the terminal.

### Getting the Source Code
Clone the GitHub repository:

```
git clone https://github.com/THOMASthomas2026/EquipmentCare-Development.git
```
Enter the project directory:

```
cd EquipmentCare-Development
```
Alternatively, download the repository as a ZIP file and extract it.

### Running the Application
Open a terminal in the directory containing `pom.xml`.

Run the application using:

```
mvn javafx:run
```
Maven downloads the required dependencies, including JavaFX and the SQLite JDBC driver, during the first build.

No separate database server or manual SQL installation is required.

### Building the Project
To compile the application, run the tests, and create the packaged JAR:

```
mvn clean package
```
The generated JAR is placed inside the `target/` directory.

**Note:** The packaged application does not include a bundled Java runtime. JDK 25 is required to run the project.

## Demo Accounts
EquipmentCare provides the following demonstration accounts for classroom testing.

| Role | Username | Password |
| --- | --- | --- |
| Administrator | `admin` | `admin123` |
| Student | `student` | `student123` |
| Technician | `tech` | `tech123` |
These accounts are intended for demonstration purposes only. Do not use them for confidential or real-world records.

## Example Workflow
The following example demonstrates how the three user roles work together to complete a maintenance request.

1. **Administrator:** Registers a projector in the equipment list and assigns it a unique asset code and location.
2. **Student:** Searches for the projector and submits a maintenance request describing the problem.
3. **Administrator:** Reviews the request and assigns it to the technician associated with the `tech` account.
4. **Technician:** Opens the assigned task, updates its status, records the repair performed, and marks the task as resolved.
5. **Student:** Returns to the application to check the updated request status and repair history.
This workflow demonstrates how EquipmentCare connects equipment management, fault reporting, technician assignment, and maintenance tracking.

## Database and Data Storage
EquipmentCare uses SQLite to store application data locally.

The default database location is:

```
<user-home>/.equipmentcare/equipmentcare.db
```
On Windows, this normally resolves to:

```
%USERPROFILE%\.equipmentcare\equipmentcare.db
```
The database stores the application's equipment records, user information, maintenance requests, and related operational data.

The application handles database initialization and schema migrations automatically.

Because the database is local, records are not automatically synchronized between different computers.

**Backup recommendation:** Close the application before copying the database file to another location.

## Testing
Automated tests are written using JUnit 5.

To execute the test suite:

```
mvn clean test
```
The tests cover important application areas, including:

- Authentication and registration.
- User roles and authorization.
- Session and token behavior.
- SQLite initialization and database migrations.
- Equipment management.
- Maintenance requests and preventive maintenance.
- Technician management.
- Role and ownership restrictions.
- JavaFX FXML and CSS resource loading.

### Latest Verification Results
The final project audit reported:

| Verification | Result |
| --- | --- |
| Automated tests | 25 passed |
| Test failures | 0 |
| Test errors | 0 |
| Maven clean test | BUILD SUCCESS |
| Maven package | BUILD SUCCESS |
| Security audit | No committed credentials or private keys detected |
These results reflect the final verification performed during submission preparation.

## Project Structure
The main project directories are organized as follows:

```
EquipmentCare/
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/equipmentcare/
│   │   │       ├── MainApp.java
│   │   │       ├── controller/
│   │   │       ├── database/
│   │   │       ├── model/
│   │   │       ├── service/
│   │   │       └── util/
│   │   │
│   │   └── resources/
│   │       └── com/equipmentcare/
│   │           ├── view/
│   │           ├── styles/
│   │           └── assets/
│   │
│   └── test/
│       └── java/
│           └── com/equipmentcare/
│
├── docs/
├── pom.xml
├── README.md
└── .gitignore
```
The `src/main` directory contains the application implementation and resources, while `src/test` contains the automated tests.

The `docs` directory contains the supporting project documentation.

## Documentation
Additional technical documentation is available in the `docs/` directory:

- [Project Documentation](docs/PROJECT-DOCUMENTATION.md)
- [Source Code Documentation](docs/SOURCE-CODE-DOCUMENTATION.md)
- [Database Documentation](docs/DATABASE-DOCUMENTATION.md)
- [Testing Documentation](docs/TESTING-DOCUMENTATION.md)
- [Presentation Feedback Record](docs/PRESENTATION-FEEDBACK.md)
- [Final Submission Report](docs/FINAL-SUBMISSION-REPORT.md)
These documents provide further details about the project design, implementation, database, testing, and final verification.

## Development Team
EquipmentCare was developed collaboratively by the following team members:

| Team Member | Main Contribution |
| --- | --- |
| Thomas Tadege Eshibel | Project leadership and integration |
| Rekik Fekadu Sime | Authentication and login development |
| Tesifaeyesus Habitamu Mihirete | Branding and visual assets |
| Alazar Teshome Beyene | User-interface support |
| Ebisa Mokonnen Dibaba | Visual development and 3D graphics |

## GitHub Repository
The complete project source code and development history are available on GitHub.

**Repository:** [EquipmentCare-Development](https://github.com/THOMASthomas2026/EquipmentCare-Development)

The repository contains the application source code, project configuration, documentation, and testing resources.

---

**EquipmentCare**

*Making equipment management and maintenance easier to organize.*

**Shaggar Institute of Technology | Academic Project | 2026/2027**
