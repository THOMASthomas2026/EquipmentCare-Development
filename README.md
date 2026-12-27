# EquipmentCare

### Equipment Management and Maintenance System — Shaggar Institute of Technology

EquipmentCare is a JavaFX desktop application being built to make equipment records and maintenance work easier to manage. It gives administrators, technicians, and students one place to record equipment, follow maintenance activity, schedule preventive work, and review the history of each asset.

The project is being developed as an academic software project at Shaggar Institute of Technology (SIT). The application is currently in active development, with the core navigation, authentication, dashboards, database layer, and main maintenance workflows already in place.

## Current progress

This is the current state of the codebase:

| Area | Current state |
|---|---|
| Application startup | Implemented through `MainApp` with login-first navigation |
| Authentication | Implemented with login, remembered sessions, logout, password recovery, and OAuth entry points |
| Access control | Implemented for administrator, technician, and student roles |
| Dashboards | Administrator, technician, and student dashboard views are present |
| Equipment management | Implemented with database access and controller workflow |
| Maintenance management | Implemented for maintenance records and requests |
| Preventive maintenance | Implemented as a dedicated module and view |
| Technician management | Implemented for technician records and workflows |
| User and profile management | Implemented through dedicated views and controllers |
| Reports and settings | Views and controllers are present and being refined |
| Interface design | Green-and-white reference palette applied while retaining the existing 3D login experience |
| Automated verification | The repository's latest recorded baseline had 23 passing tests and no reported failures |

The remaining work is mainly refinement: completing deeper workflow checks, improving accessibility and reporting details, expanding integration coverage, and preparing the application for a final demonstration.

## Exact project distribution

The following distribution describes the source currently stored in the active `src/` tree. It is a file-count snapshot, not an estimate.

### Java source distribution

| Package or area | Java files | Responsibility |
|---|---:|---|
| `controller` | 14 | Screens, navigation, and user actions |
| `database` | 7 | SQLite connection and DAO operations |
| `model` | 1 | Consolidated domain models and roles |
| `service` | 2 | Authentication and access-control logic |
| `util` | 0 Java files | Reserved for shared UI and utility classes currently represented by resources/placeholders |
| Application entry point | 1 | JavaFX startup and scene navigation |
| **Total Java source files** | **25** | |

### Interface and test distribution

| Area | Files or cases | Current contents |
|---|---:|---|
| FXML views | 14 | Login, registration, dashboards, equipment, maintenance, reports, settings, and supporting screens |
| Shared stylesheet | 1 | JavaFX CSS theme, responsive surfaces, visual states, and 3D-compatible login styling |
| Test source files | 1 in the active root test tree | JUnit suite entry point |
| Recorded test cases | 23 | Authentication, RBAC, maintenance, equipment, and FXML smoke coverage |

### Functional module distribution

EquipmentCare is divided into these user-facing modules:

1. Authentication and session management
2. Administrator dashboard
3. Student dashboard
4. Technician dashboard
5. Equipment records
6. Maintenance requests and records
7. Preventive maintenance
8. Technician records
9. User and profile management
10. Reports
11. Settings

## UI and UX direction

The interface now follows the visual direction shown in the supplied reference images:

- **Primary brand green:** `#087A34`
- **Action green:** `#0A8F3D`
- **Bright hover green:** `#12A94B`
- **Deep green gradient:** `#045523`
- **Workspace background:** `#F5FBF7`
- **Panel white:** `#FFFFFF`
- **Soft mint surface:** `#EAF8EE`
- **Borders:** `#D6EBDD` and `#B9DCC5`
- **Primary text:** `#163B27`
- **Muted text:** `#648171`

The green sidebar and brand panel provide the strong visual identity from the reference UI. White cards, rounded inputs, subtle green borders, and layered shadows keep the dashboard clean and readable. The existing 3D orbital illustration stage on the login screen remains part of the experience; the palette change affects its surrounding UI surfaces without removing its gradients, depth, or spatial presentation.

## Technology stack

| Technology | Use |
|---|---|
| Java 25 | Application code |
| JavaFX 25 | Desktop interface |
| FXML | View layouts |
| CSS | UI theme and visual states |
| SQLite | Local data storage |
| SQLite JDBC | Database connectivity |
| Maven | Build and dependency management |
| JUnit 5 | Automated tests |
| Git and GitHub | Version control and collaboration |

## Architecture

```text
JavaFX / FXML views
        |
Controllers
        |
Services and access control
        |
DAO classes
        |
SQLite database
```

The controller layer handles interface events, the service layer owns application rules, and the database layer isolates SQLite operations. This separation keeps the application easier to test and extend.

## Repository structure

```text
EquipmentCare-Development/
├── src/
│   ├── main/
│   │   ├── java/com/equipmentcare/
│   │   │   ├── controller/
│   │   │   ├── database/
│   │   │   ├── model/
│   │   │   ├── service/
│   │   │   ├── util/
│   │   │   └── MainApp.java
│   │   └── resources/com/equipmentcare/
│   │       ├── styles/styles.css
│   │       └── view/*.fxml
│   └── test/java/com/equipmentcare/
├── oauth.properties.example
├── pom.xml
└── README.md
```

## Setup and running

### Requirements

- JDK 25
- Apache Maven
- Git
- Visual Studio Code or another Java-compatible IDE

### Clone and enter the project

```bash
git clone https://github.com/THOMASthomas2026/EquipmentCare-Development.git
cd EquipmentCare-Development
```

### Build and test

```bash
mvn clean test
mvn clean package
```

### Run the application

```bash
mvn javafx:run
```

The Maven configuration in `pom.xml` manages JavaFX, SQLite, and test dependencies.

## Database and authentication

EquipmentCare uses a local SQLite database. The main data-access classes are:

- `Database.java` — database initialization and connections
- `UserDAO.java` — user records
- `AuthTokenDAO.java` — remembered-login tokens
- `EquipmentDAO.java` — equipment records
- `MaintenanceDAO.java` — maintenance records
- `PreventiveMaintenanceDAO.java` — preventive maintenance records
- `TechnicianDAO.java` — technician records

The application starts at login unless a valid remembered session is found. After authentication, the user is routed to the dashboard that matches their role. Secrets and OAuth credentials must remain local and must not be committed.

## Team

| Team member | Main contribution |
|---|---|
| Thomas Tadege Eshibel | Project leadership and integration |
| Rekik Fekadu Sime | Authentication and login development |
| Tesifaeyesus Habitamu Mihirete | Branding and visual assets |
| Alazar Teshome Beyene | User-interface support |
| Ebisa Mokonnen Dibaba | Visual development and 3D graphics |

## Repository

[EquipmentCare-Development on GitHub](https://github.com/THOMASthomas2026/EquipmentCare-Development)

## License

No open-source license has been specified yet. EquipmentCare is currently maintained as an academic software project at Shaggar Institute of Technology.

---

**EquipmentCare brings equipment records, maintenance work, and service history into one clear workspace.**

## Product goals

EquipmentCare is designed around three practical goals: keep equipment information reliable, make maintenance work visible, and give every role only the tools it needs. These goals guide both the application workflows and the visual design.

## Role responsibilities

- **Administrators** maintain users, equipment, technicians, system settings, and reports.
- **Technicians** work from assigned maintenance activity and update service progress.
- **Students** submit or follow equipment-related maintenance requests through the student portal.

## Navigation flow

The normal journey is simple: start the application, authenticate, enter the dashboard for the current role, complete a task, and return to the shared workspace. A remembered session can skip the login form when its token is still valid; logout always returns the user to secure sign-in.

## Roadmap priorities

The next priorities are workflow refinement, stronger reporting, broader integration checks, accessibility review, and preparation for the academic demonstration.

## Known limitations

The project is still in development. Manual usability review, complete OAuth setup, and full end-to-end validation remain before a final release should be considered.

## Local workflow

A normal local workflow is: inspect the task, update the relevant controller/service/view, run tests, review the diff, and commit a focused change.

## Release checklist

Before a demonstration build, confirm that the application starts, authentication routes correctly, role restrictions hold, database initialization succeeds, and the main FXML views load.

## Collaboration conventions

Keep commits focused, avoid committing credentials or local databases, and explain behavior changes in the commit message or pull request description.

## Branching strategy

Feature work should be developed on a short-lived branch and merged into `main` only after the relevant tests and review checks are complete.

## Commit messages

Commit messages use a clear imperative subject with a scope where useful, such as `docs(readme): ...` or `style(theme): ...`.

## Support matrix

The current supported development baseline is JDK 25, JavaFX 25, Maven, SQLite, and JUnit 5. Changes to that baseline should be documented before adoption.

## Change review

A useful review should check behavior, access control, persistence, FXML loading, visual consistency, and whether documentation still describes the application accurately.

## UI states

Interactive controls should communicate normal, hover, focus, selected, disabled, success, and error states consistently across the application.

## Visual depth

The 3D login experience is supported by layered gradients, rounded panels, orbital illustration space, and soft shadows. The green palette is applied around that depth instead of flattening it.

## Documentation maintenance

This README should be updated when the architecture, supported tools, module ownership, verification baseline, or visual system changes.

## Accessibility intent

Labels, focus states, readable contrast, clear role-based navigation, and predictable form behavior are part of the UI refinement work.

## Visual hierarchy

The interface uses green for identity and primary actions, white for working surfaces, mint for supporting surfaces, and muted green-gray for secondary text.

## Security notes

Credentials, OAuth client secrets, and local database files are environment-specific. Keep them outside commits and use `oauth.properties.example` only as a configuration reference.

## Testing scope

The test baseline focuses on authentication, role-based access, equipment workflows, maintenance behavior, and FXML loading. New features should add coverage at the service or controller boundary.

## Data ownership

Each module keeps ownership of its data clear: controllers coordinate screens, services apply rules, and DAOs handle persistence. This boundary makes changes safer and keeps database details out of the interface.
