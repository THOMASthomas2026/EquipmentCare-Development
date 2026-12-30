# EquipmentCare

**Equipment Management and Maintenance System | Shaggar Institute of Technology**

We built EquipmentCare for a common problem in campus labs: when a piece of equipment breaks, the person who reports it needs to know what happens next. EquipmentCare keeps the original report, the technician's updates and the repair history together so nobody has to piece the story together from separate messages.

This is our completed academic project. This development copy also includes preventive maintenance, profile settings and password recovery. It runs as a JavaFX desktop application and stores records locally in SQLite.

## Run the project

Install JDK 25 and Apache Maven 3.9 or later. Extract the ZIP, then open a terminal in the folder that contains `pom.xml`. Run:

```sh
mvn -version
mvn javafx:run
```

Check that Maven reports Java 25. If it lists another version, set `JAVA_HOME` to your JDK 25 installation and reopen the terminal. Maven downloads JavaFX and the SQLite driver on the first run, so you will need an internet connection for setup. There is no separate database server or SQL script to install.

## Demo accounts

EquipmentCare creates these accounts on first use. They are for classroom demonstrations only. Use sample data, not personal or confidential records.

| Role | Username | Password | What you can do |
| --- | --- | --- | --- |
| Administrator | `admin` | `admin123` | Manage equipment, users and technicians, assign repairs and review reports. |
| Student | `student` | `student123` | Find equipment, report a fault and follow your requests. |
| Technician | `tech` | `tech123` | Review assigned tasks, record progress and check repair history. |

## Try a repair from start to finish

Use the same computer and operating system account throughout. Sign out of EquipmentCare each time you switch roles.

1. **Administrator:** Add a projector to the equipment list. Give it a unique asset code and a location you will recognize.
2. **Student:** Find the projector and submit a request describing the fault, for example, "The projector powers on but shows no image."
3. **Administrator:** Open Maintenance, select the request and assign it to the technician linked to the `tech` account. Save the update.
4. **Technician:** Open the assigned task, mark it in progress and save. After the repair, record what you did, such as "Replaced the faulty HDMI cable and tested the display," and mark it resolved.
5. **Student:** Open My Requests and select the projector report to see the updated status and repair history.

## Where records are saved

The default database is `.equipmentcare/equipmentcare.db` under your home directory. On Windows, the folder is `%USERPROFILE%\.equipmentcare`. Records remain there when you close the application. Separate computers do not share updates automatically. To back up your records, close EquipmentCare and copy the database to a safe location.

## Build and test

Run `mvn clean test` to run the JUnit tests, or `mvn clean package` to run them and build the project. The tests cover sign-in, role permissions, database migrations, equipment records, maintenance, technician management and JavaFX view loading. Run them in a desktop environment so JavaFX can initialize.

Use `mvn javafx:run` to launch the application. The build does not include a bundled Java runtime.

## Source guide

- [MainApp.java](src/main/java/com/equipmentcare/MainApp.java) starts the application and opens the dashboard for the signed-in user.
- [Java packages](src/main/java/com/equipmentcare/) contain the screen controllers, business rules, data models and SQLite queries.
- [Resources](src/main/resources/com/equipmentcare/) contain the FXML screens, stylesheet and images.
- [Tests](src/test/java/com/equipmentcare/) contain the JUnit test suite.

## Team

| Team member | Main contribution |
|---|---|
| Thomas Tadege Eshibel | Project leadership and integration |
| Rekik Fekadu Sime | Authentication and login development |
| Tesifaeyesus Habitamu Mihirete | Branding and visual assets |
| Alazar Teshome Beyene | User-interface support |
| Ebisa Mokonnen Dibaba | Visual development and 3D graphics |
