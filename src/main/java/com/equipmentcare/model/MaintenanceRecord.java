import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Scanner;

/**
 * Entry point and console user interface of the System for Integrated Teamwork (SIT).
 *
 * <p>SIT is a text-based teamwork manager for student groups. It lets a team keep track of
 * students, projects, project teams, tasks, check-ins/milestones, project updates (a log),
 * deadline notifications, and an import from a simulated SIT portal file.</p>
 *
 * <p>This class does not store any data itself. It only does three things:</p>
 * <ul>
 *   <li>It creates the helper objects ({@code SystemManager}, {@code PortalSync},
 *       {@code Notifications}) and loads saved data.</li>
 *   <li>It shows a numbered menu and reads what the user types.</li>
 *   <li>It checks the role of the signed-in user (Team Lead, Coordinator, or Member) and
 *       then calls the correct "flow" method that talks to the user and to the manager.</li>
 * </ul>
 *
 * <p><b>Roles and permissions</b></p>
 * <ul>
 *   <li><b>Team Lead</b>: can do everything, including adding tasks.</li>
 *   <li><b>Coordinator</b>: can manage students, projects, members, check-ins, and the
 *       portal sync, but cannot add tasks.</li>
 *   <li><b>Member</b>: can view information, post updates, change the status of tasks
 *       assigned to them, and change their own notification settings.</li>
 * </ul>
 *
 * <p><b>Menu options</b></p>
 * <ul>
 *   <li>1 - My dashboard</li>
 *   <li>2 - View all projects</li>
 *   <li>3 - Open project dashboard</li>
 *   <li>4 - Calendar of all deadlines</li>
 *   <li>5 - Add a student (Lead/Coordinator)</li>
 *   <li>6 - View all students</li>
 *   <li>7 - Create a project (Lead/Coordinator)</li>
 *   <li>8 - Add a member to a project (Lead/Coordinator)</li>
 *   <li>9 - Add a task to a project (Team Lead)</li>
 *   <li>10 - Add a progress check-in or milestone (Lead/Coordinator)</li>
 *   <li>11 - Post a project update</li>
 *   <li>12 - Change a task status</li>
 *   <li>13 - View all tasks</li>
 *   <li>14 - My notifications</li>
 *   <li>15 - Notification settings</li>
 *   <li>16 - Sync with SIT portal (Lead/Coordinator)</li>
 *   <li>17 - Save data</li>
 *   <li>18 - Switch user</li>
 *   <li>0 - Save and exit</li>
 * </ul>
 *
 * <p><b>Files used</b>: {@code data.txt} (saved system data) and {@code sit_portal.txt}
 * (the sample portal file that can be imported).</p>
 *
 * <p>Dates are always written as text in the format {@code yyyy-mm-dd}, so they can be
 * compared with {@code compareTo} (for example {@code "2026-12-15"} comes before
 * {@code "2027-01-01"}).</p>
 */
public class Main {
    /** Name of the text file where the system saves and loads its data. */
    private static final String DATA_FILE = "data.txt";

    /** Name of the text file that simulates the SIT portal and is read by the sync option. */
    private static final String PORTAL_FILE = "sit_portal.txt";

    /**
     * Starts the app.
     *
     * <p>The method works in these steps:</p>
     * <ol>
     *   <li>Creates the {@code SystemManager} and tries to load {@link #DATA_FILE}.</li>
     *   <li>Creates the {@code PortalSync} helper and creates a sample portal file if one
     *       does not exist yet.</li>
     *   <li>If there are no students at all, forces the creation of the first account, which
     *       always gets the Team Lead role.</li>
     *   <li>Asks the user to log in and prints a quick status line.</li>
     *   <li>Repeats: shows the menu, reads the option, checks the user's permission, and runs
     *       the matching flow, until the user chooses 0 or the input is closed.</li>
     *   <li>Closes the scanner.</li>
     * </ol>
     *
     * <p>When the input stream is closed (the option value -99 is returned by
     * {@link #readMenuOption(Scanner)}), the data is saved and the loop ends so the program
     * never crashes or loops forever.</p>
     *
     * @param args the app start values
     */
    public static void main(String[] args) {
        SystemManager manager = new SystemManager(DATA_FILE);
        boolean loaded = manager.loadFromFile();
        if (loaded) {
            System.out.println("Saved data was loaded.");
        } else {
            System.out.println("No saved data found. Starting with an empty system.");
        }

        PortalSync portal = new PortalSync(PORTAL_FILE, manager);
        boolean sampleCreated = portal.createSampleIfMissing();
        if (sampleCreated) {
            System.out.println("A sample SIT portal file was created: " + PORTAL_FILE);
        }

        Scanner scanner = new Scanner(System.in);

        if (manager.getStudents().size() == 0) {
            System.out.println("No users yet. Create the first account (Team Lead).");
            addStudentFlow(scanner, manager, Student.ROLE_LEAD);
        }

        Student currentUser = login(scanner, manager);
        printQuickStatus(currentUser, manager);
        boolean running = true;

        while (running) {
            printMenu(currentUser);
            int option = readMenuOption(scanner);

            if (option == -99) {
                System.out.println();
                System.out.println("Input closed. Saving and exiting.");
                manager.saveToFile();
                running = false;
            } else if (option == 1) {
                printMyDashboard(currentUser, manager);
            } else if (option == 2) {
                printProjects(manager);
            } else if (option == 3) {
                projectDashboardFlow(scanner, manager, currentUser);
            } else if (option == 4) {
                printCalendar(manager);
            } else if (option == 5) {
                if (canManage(currentUser)) {
                    addStudentFlow(scanner, manager, "");
                } else {
                    printDenied(currentUser);
                }
            } else if (option == 6) {
                printStudents(manager);
            } else if (option == 7) {
                if (canManage(currentUser)) {
                    addProjectFlow(scanner, manager, currentUser);
                } else {
                    printDenied(currentUser);
                }
            } else if (option == 8) {
                if (canManage(currentUser)) {
                    addMemberFlow(scanner, manager, currentUser);
                } else {
                    printDenied(currentUser);
                }
            } else if (option == 9) {
                if (canAssign(currentUser)) {
                    addTaskFlow(scanner, manager, currentUser);
                } else {
                    printDenied(currentUser);
                }
            } else if (option == 10) {
                if (canManage(currentUser)) {
                    addMilestoneFlow(scanner, manager, currentUser);
                } else {
                    printDenied(currentUser);
                }
            } else if (option == 11) {
                postUpdateFlow(scanner, manager, currentUser);
            } else if (option == 12) {
                changeStatusFlow(scanner, manager, currentUser);
            } else if (option == 13) {
                printAllTasks(manager);
            } else if (option == 14) {
                printNotifications(currentUser, manager);
            } else if (option == 15) {
                notificationSettingsFlow(scanner, currentUser);
            } else if (option == 16) {
                if (canManage(currentUser)) {
                    portalSyncFlow(portal);
                } else {
                    printDenied(currentUser);
                }
            } else if (option == 17) {
                boolean saved = manager.saveToFile();
                if (saved) {
                    System.out.println("Data saved to " + DATA_FILE);
                }
            } else if (option == 18) {
                currentUser = login(scanner, manager);
            } else if (option == 0) {
                boolean saved = manager.saveToFile();
                if (saved) {
                    System.out.println("Data saved. Goodbye from SIT " + LEVEL + "!");
                }
                running = false;
            } else {
                System.out.println("That is not a menu option. Type a number from 0 to 18.");
            }
        }

        scanner.close();
    }

    /**
     * Prints a one-line summary right after login, showing the user's name and how many
     * projects they belong to.
     *
     * @param user the student who is signed in
     * @param manager the system manager used to find the projects of this student
     */
    private static void printQuickStatus(Student user, SystemManager manager) {
        System.out.println("Quick status for " + user.getName() + ": "
                + manager.findProjectsForStudent(user.getId()).size() + " project(s).");
    }

    /**
     * Prints the main menu with all numbered options, the name and role of the signed-in
     * user, and the build level, then shows the input prompt.
     *
     * @param user the student who is signed in (shown in the menu header)
     */
    private static void printMenu(Student user) {
        System.out.println();
        System.out.println("===== SYSTEM FOR INTEGRATED TEAMWORK (SIT) =====");
        System.out.println("Signed in as " + user.getName() + " | Role: " + user.getRole());
        System.out.println("Build level: " + LEVEL);
        System.out.println("1. My dashboard");
        System.out.println("2. View all projects");
        System.out.println("3. Open project dashboard");
        System.out.println("4. Calendar of all deadlines");
        System.out.println("5. Add a student (Lead/Coordinator)");
        System.out.println("6. View all students");
        System.out.println("7. Create a project (Lead/Coordinator)");
        System.out.println("8. Add a member to a project (Lead/Coordinator)");
        System.out.println("9. Add a task to a project (Team Lead)");
        System.out.println("10. Add a progress check-in (Lead/Coordinator)");
        System.out.println("11. Post a project update");
        System.out.println("12. Change a task status");
        System.out.println("13. View all tasks");
        System.out.println("14. My notifications");
        System.out.println("15. Notification settings");
        System.out.println("16. Sync with SIT portal (Lead/Coordinator)");
        System.out.println("17. Save data");
        System.out.println("18. Switch user");
        System.out.println("0. Save and exit");
        printPrompt("Choose an option: ");
    }

    /**
     * Reads one menu choice from the keyboard.
     *
     * <p>The text is trimmed, and any dots at the end are removed (so "3." works like "3").
     * The words "q", "quit", and "exit" (in any letter case) are treated as option 0.
     * Anything that is not a whole number gives -1.</p>
     *
     * @param scanner the scanner that reads the keyboard input
     * @return the chosen option number; 0 for q/quit/exit; -1 if the text is not a number;
     *         -99 if there is no more input (the input stream was closed)
     */
    private static int readMenuOption(Scanner scanner) {
        int option = -1;

        if (scanner.hasNextLine()) {
            String choice = scanner.nextLine().trim();
            while (choice.length() > 0 && choice.charAt(choice.length() - 1) == '.') {
                choice = choice.substring(0, choice.length() - 1).trim();
            }
            String lower = choice.toLowerCase();
            if (lower.equals("q") || lower.equals("quit") || lower.equals("exit")) {
                option = 0;
            } else {
                try {
                    option = Integer.parseInt(choice);
                } catch (Exception error) {
                    option = -1;
                }
            }
        } else {
            option = -99;
        }

        return option;
    }

    /**
     * Prints a prompt on the same line (without a new line) and flushes the output so the
     * user sees the question before typing.
     *
     * @param prompt the question or instruction to show
     */
    private static void printPrompt(String prompt) {
        System.out.print(prompt);
        System.out.flush();
    }

    /**
     * Prints a section title with a blank line before it, in the form {@code --- title ---}.
     *
     * @param title the title text to show
     */
    private static void printSectionHeader(String title) {
        System.out.println();
        System.out.println("--- " + title + " ---");
    }

    /**
     * Tells the user that their role is not allowed to use the option they chose.
     *
     * @param user the student who tried to use the option
     */
    private static void printDenied(Student user) {
        System.out.println("Your role (" + user.getRole() + ") cannot use that option.");
    }

    /**
     * Checks whether the user may use management options (add students, create projects,
     * add members, add check-ins, sync with the portal, and change any task status).
     *
     * @param user the student whose role is checked
     * @return {@code true} if the role is Team Lead or Coordinator; {@code false} otherwise
     */
    private static boolean canManage(Student user) {
        boolean allowed = false;
        if (user.getRole().equals(Student.ROLE_LEAD)
                || user.getRole().equals(Student.ROLE_COORDINATOR)) {
            allowed = true;
        }
        return allowed;
    }

    /**
     * Checks whether the user may assign (add) tasks to a project.
     * Only the Team Lead has this permission.
     *
     * @param user the student whose role is checked
     * @return {@code true} if the role is Team Lead; {@code false} otherwise
     */
    private static boolean canAssign(Student user) {
        boolean allowed = false;
        if (user.getRole().equals(Student.ROLE_LEAD)) {
            allowed = true;
        }
        return allowed;
    }

    /**
     * Shows the list of students and asks for a student ID or student number until a
     * matching student is found. After a successful login, it greets the user and prints
     * their notifications.
     *
     * <p>This method is used at start-up and again when the user chooses "Switch user".</p>
     *
     * @param scanner the scanner that reads the keyboard input
     * @param manager the system manager used to look up the student
     * @return the student who logged in (never {@code null})
     */
    private static Student login(Scanner scanner, SystemManager manager) {
        System.out.println();
        System.out.println("===== LOGIN =====");
        printStudents(manager);
        Student chosen = null;

        while (chosen == null) {
            String id = readText(scanner, "Your student ID (or student number): ");
            chosen = manager.findStudentByIdOrNumber(id);
            if (chosen == null) {
                System.out.println("No student with that ID. Try again.");
            }
        }

        System.out.println("Welcome, " + chosen.getName() + " (" + chosen.getRole() + ")");
        printNotifications(chosen, manager);
        return chosen;
    }

    /**
     * Guides the user through adding a new student.
     *
     * <p>It asks for a unique student ID, a name, a unique student number, an email, and a
     * role. If {@code forcedRole} is not empty (for example for the very first account), the
     * role question is skipped and that role is used.</p>
     *
     * @param scanner the scanner that reads the keyboard input
     * @param manager the system manager that stores the new student
     * @param forcedRole the role to give the student, or an empty string to let the user
     *                   choose from the Team Lead, Coordinator, and Member roles
     */
    private static void addStudentFlow(Scanner scanner, SystemManager manager, String forcedRole) {
        System.out.println();
        System.out.println("--- Add a student ---");
        String id = "";
        boolean uniqueId = false;
        while (uniqueId == false) {
            id = readText(scanner, "Student ID (letters and/or numbers, e.g. S100): ");
            if (manager.findStudentById(id) == null) {
                uniqueId = true;
            } else {
                System.out.println("That student ID is already in use.");
            }
        }

        String name = readText(scanner, "Name: ");
        String number = "";
        boolean uniqueNumber = false;
        while (uniqueNumber == false) {
            number = readText(scanner, "Student number: ");
            if (manager.findStudentByNumber(number) == null) {
                uniqueNumber = true;
            } else {
                System.out.println("That student number is already in use.");
            }
        }
        String email = readText(scanner, "Email: ");
        String role = forcedRole;

        if (role.equals("")) {
            boolean roleChosen = false;
            while (roleChosen == false) {
                System.out.println("1. " + Student.ROLE_LEAD);
                System.out.println("2. " + Student.ROLE_COORDINATOR);
                System.out.println("3. " + Student.ROLE_MEMBER);
                int roleChoice = readNumber(scanner, "Choose a role: ");
                if (roleChoice == 1) {
                    role = Student.ROLE_LEAD;
                    roleChosen = true;
                } else if (roleChoice == 2) {
                    role = Student.ROLE_COORDINATOR;
                    roleChosen = true;
                } else if (roleChoice == 3) {
                    role = Student.ROLE_MEMBER;
                    roleChosen = true;
                } else {
                    System.out.println("Choose 1, 2, or 3.");
                }
            }
        }

        Student student = manager.addStudent(id, name, number, email, role);
        System.out.println("Student added. Their ID is " + student.getId());
    }

    /**
     * Guides the user through creating a new project.
     *
     * <p>It asks for a name, a description, and a deadline. The user who creates the project
     * is added to the team automatically, and a first entry is written in the project log.</p>
     *
     * @param scanner the scanner that reads the keyboard input
     * @param manager the system manager that stores the new project
     * @param user the signed-in student who creates the project (becomes a team member)
     */
    private static void addProjectFlow(Scanner scanner, SystemManager manager, Student user) {
        System.out.println();
        System.out.println("--- Create a project ---");
        String name = readText(scanner, "Project name: ");
        String description = readText(scanner, "Description: ");
        String deadline = readDate(scanner, "Deadline (yyyy-mm-dd): ");
        Project project = manager.addProject(name, description, deadline);
        project.addTeamMember(user);
        project.addLog(user.getName(), "Project created by " + user.getName() + ".");
        System.out.println("Project created. Its ID is " + project.getId());
        System.out.println("You were added to the team automatically.");
    }

    /**
     * Guides the user through adding an existing student to an existing project team.
     *
     * <p>It shows all students and projects, asks for a project ID and a student ID, and
     * tries to add the student. On success, a "joined the team" entry is added to the
     * project log. On failure (wrong ID), an error message is printed.</p>
     *
     * @param scanner the scanner that reads the keyboard input
     * @param manager the system manager that finds the project and the student
     * @param user the signed-in student who is adding the member (written in the log)
     */
    private static void addMemberFlow(Scanner scanner, SystemManager manager, Student user) {
        System.out.println();
        System.out.println("--- Add a member to a project ---");
        printStudents(manager);
        printProjects(manager);
        int projectId = readNumber(scanner, "Project ID: ");
        String studentId = readText(scanner, "Student ID: ");
        boolean added = manager.addStudentToProject(projectId, studentId);

        if (added) {
            Project project = manager.findProjectById(projectId);
            Student member = manager.findStudentById(studentId);
            project.addLog(user.getName(), member.getName() + " joined the team.");
            System.out.println("Student " + studentId + " was added to project " + projectId);
        } else {
            System.out.println("Could not add that student. Check both IDs and try again.");
        }
    }

    /**
     * Guides the user through adding a task to a project.
     *
     * <p>It asks for the project, then for a title, a description, a deadline, and the ID of
     * the student who will do the task (use -1 for nobody). The student must be on the
     * project team, otherwise the task is not added. When the task is added, an entry is
     * written in the project log.</p>
     *
     * @param scanner the scanner that reads the keyboard input
     * @param manager the system manager that finds the project and stores the task
     * @param user the signed-in student who adds the task (written in the log)
     */
    private static void addTaskFlow(Scanner scanner, SystemManager manager, Student user) {
        System.out.println();
        System.out.println("--- Add a task ---");
        printProjects(manager);
        int projectId = readNumber(scanner, "Project ID: ");
        Project project = manager.findProjectById(projectId);

        if (project == null) {
            System.out.println("No project with that ID.");
        } else {
            printTeam(project);
            String title = readText(scanner, "Task title: ");
            String description = readText(scanner, "Task description: ");
            String deadline = readDate(scanner, "Task deadline (yyyy-mm-dd): ");
            String studentId = readText(scanner, "Assign to student ID (-1 for nobody): ");
            Task task = manager.addTaskToProject(projectId, title, description, deadline, studentId);

            if (task == null) {
                System.out.println("That student is not on the project team. Task was not added.");
            } else {
                String assignedName = "nobody";
                Student assigned = manager.findStudentById(studentId);
                if (assigned != null) {
                    assignedName = assigned.getName();
                }
                project.addLog(user.getName(), "Task '" + title + "' was assigned to "
                        + assignedName + ".");
                System.out.println("Task " + task.getId() + " was added.");
            }
        }
    }

    /**
     * Guides the user through adding a progress check-in or a milestone to a project.
     *
     * <p>It asks for the project, a title, a date, and the type (check-in or milestone).
     * Any choice other than 2 is treated as a check-in. A matching entry is written in the
     * project log.</p>
     *
     * @param scanner the scanner that reads the keyboard input
     * @param manager the system manager that finds the project and stores the milestone
     * @param user the signed-in student who adds the item (written in the log)
     */
    private static void addMilestoneFlow(Scanner scanner, SystemManager manager, Student user) {
        System.out.println();
        System.out.println("--- Add a progress check-in or milestone ---");
        printProjects(manager);
        int projectId = readNumber(scanner, "Project ID: ");
        Project project = manager.findProjectById(projectId);

        if (project == null) {
            System.out.println("No project with that ID.");
        } else {
            String title = readText(scanner, "Title: ");
            String date = readDate(scanner, "Date (yyyy-mm-dd): ");
            System.out.println("1. " + Milestone.KIND_CHECKIN);
            System.out.println("2. " + Milestone.KIND_MILESTONE);
            int kindChoice = readNumber(scanner, "Choose a type: ");
            String kind = Milestone.KIND_CHECKIN;
            if (kindChoice == 2) {
                kind = Milestone.KIND_MILESTONE;
            }
            manager.addMilestone(projectId, title, date, kind);
            project.addLog(user.getName(), kind + " '" + title + "' was added for " + date + ".");
            System.out.println("Added: " + date + " | " + kind + ": " + title);
        }
    }

    /**
     * Guides the user through posting a free-text update to a project log.
     *
     * <p>Only students who are on the team of the chosen project can post an update.</p>
     *
     * @param scanner the scanner that reads the keyboard input
     * @param manager the system manager that finds the project
     * @param user the signed-in student who writes the update (must be on the team)
     */
    private static void postUpdateFlow(Scanner scanner, SystemManager manager, Student user) {
        System.out.println();
        System.out.println("--- Post a project update ---");
        printProjects(manager);
        int projectId = readNumber(scanner, "Project ID: ");
        Project project = manager.findProjectById(projectId);

        if (project == null) {
            System.out.println("No project with that ID.");
        } else if (project.isStudentOnTeam(user.getId()) == false) {
            System.out.println("You are not on that project's team.");
        } else {
            String message = readText(scanner, "Your update: ");
            project.addLog(user.getName(), message);
            System.out.println("Your update was added to the project log.");
        }
    }

    /**
     * Guides the user through changing the status of a task (To Do, Doing, or Done).
     *
     * <p>Team Leads and Coordinators can change any task. A Member can change only the tasks
     * that are assigned to them. If the status really changes, an entry showing the old and
     * new status is added to the project log.</p>
     *
     * @param scanner the scanner that reads the keyboard input
     * @param manager the system manager that finds the project
     * @param user the signed-in student who changes the status (permission is checked)
     */
    private static void changeStatusFlow(Scanner scanner, SystemManager manager, Student user) {
        System.out.println();
        System.out.println("--- Change a task status ---");
        printProjects(manager);
        int projectId = readNumber(scanner, "Project ID: ");
        Project project = manager.findProjectById(projectId);

        if (project == null) {
            System.out.println("No project with that ID.");
        } else {
            printTasks(project);
            if (project.getTasks().size() == 0) {
                System.out.println("This project has no tasks yet.");
            } else {
                int taskId = readNumber(scanner, "Task ID: ");
                Task task = project.findTaskById(taskId);
                if (task == null) {
                    System.out.println("No task with that ID in this project.");
                } else {
                    boolean allowed = canManage(user)
                            || task.getAssignedStudentId().equals(user.getId());
                    if (allowed == false) {
                        System.out.println("That task is not assigned to you.");
                    } else {
                        System.out.println("1. " + Task.STATUS_TO_DO);
                        System.out.println("2. " + Task.STATUS_DOING);
                        System.out.println("3. " + Task.STATUS_DONE);
                        int statusChoice = readNumber(scanner, "Choose a status: ");
                        String oldStatus = task.getStatus();
                        if (statusChoice == 1) {
                            task.setStatus(Task.STATUS_TO_DO);
                        } else if (statusChoice == 2) {
                            task.setStatus(Task.STATUS_DOING);
                        } else if (statusChoice == 3) {
                            task.setStatus(Task.STATUS_DONE);
                        } else {
                            System.out.println("Unknown status. Nothing was changed.");
                        }
                        if (task.getStatus().equals(oldStatus) == false) {
                            project.addLog(user.getName(), "Task '" + task.getTitle()
                                    + "' changed from " + oldStatus + " to " + task.getStatus() + ".");
                            System.out.println("Task is now: " + task.getStatus());
                        }
                    }
                }
            }
        }
    }

    /**
     * Guides the user through changing their own deadline-notification settings.
     *
     * <p>The user chooses whether notifications are on. If they are on, the user also
     * chooses how many days (1 to 30) before a deadline they want to be notified. The
     * settings are kept in memory and are written to disk only when the data is saved.</p>
     *
     * @param scanner the scanner that reads the keyboard input
     * @param user the signed-in student whose settings are changed
     */
    private static void notificationSettingsFlow(Scanner scanner, Student user) {
        System.out.println();
        System.out.println("--- Notification settings ---");
        boolean answer = readYesNo(scanner, "Turn on deadline notifications? (yes/no): ");
        user.setNotifyEnabled(answer);

        if (answer) {
            int days = 0;
            while (days < 1 || days > 30) {
                days = readNumber(scanner, "Notify me this many days before a deadline (1-30): ");
                if (days < 1 || days > 30) {
                    System.out.println("Please choose a number from 1 to 30.");
                }
            }
            user.setNotifyDays(days);
        }

        System.out.println("Settings saved for this session. Use Save data to keep them.");
    }

    /**
     * Runs the synchronization with the SIT portal file and reports how many students and
     * milestones were imported.
     *
     * @param portal the helper object that reads the portal file and updates the system
     */
    private static void portalSyncFlow(PortalSync portal) {
        System.out.println();
        System.out.println("--- SIT portal sync ---");
        boolean worked = portal.sync();
        if (worked) {
            System.out.println("Students imported: " + portal.getStudentsAdded());
            System.out.println("Milestones imported: " + portal.getMilestonesAdded());
        }
        System.out.println("The portal file used is " + PORTAL_FILE + ".");
    }

    /**
     * Prints the personal dashboard of the user.
     *
     * <p>For every project the user belongs to, it shows the project summary, the tasks
     * assigned to this user (marking late unfinished tasks as OVERDUE), the next check-in,
     * and the two most recent log entries.</p>
     *
     * @param user the signed-in student whose dashboard is shown
     * @param manager the system manager used to find the user's projects
     */
    private static void printMyDashboard(Student user, SystemManager manager) {
        System.out.println();
        System.out.println("===== MY DASHBOARD: " + user.getName() + " =====");
        ArrayList<Project> myProjects = manager.findProjectsForStudent(user.getId());

        if (myProjects.size() == 0) {
            System.out.println("You are not on any project teams yet.");
        } else {
            int i = 0;
            while (i < myProjects.size()) {
                Project project = myProjects.get(i);
                System.out.println();
                System.out.println(project.toString());
                System.out.println("My tasks:");
                int j = 0;
                int myTaskCount = 0;
                while (j < project.getTasks().size()) {
                    Task task = project.getTasks().get(j);
                    if (task.getAssignedStudentId().equals(user.getId())) {
                        String line = "  " + task.toString();
                        if (isOverdue(task.getDeadline()) && task.isDone() == false) {
                            line = line + " (OVERDUE)";
                        }
                        System.out.println(line);
                        myTaskCount = myTaskCount + 1;
                    }
                    j = j + 1;
                }
                if (myTaskCount == 0) {
                    System.out.println("  No tasks assigned to you.");
                }
                printNextMilestone(project);
                printRecentLog(project, 2);
                i = i + 1;
            }
        }
    }

    /**
     * Asks the user which project to open and then prints its full dashboard.
     *
     * @param scanner the scanner that reads the keyboard input
     * @param manager the system manager that finds the project
     * @param user the signed-in student (used to show whether they are on the team)
     */
    private static void projectDashboardFlow(Scanner scanner, SystemManager manager, Student user) {
        System.out.println();
        System.out.println("--- Project dashboard ---");
        printProjects(manager);
        int projectId = readNumber(scanner, "Project ID: ");
        Project project = manager.findProjectById(projectId);

        if (project == null) {
            System.out.println("No project with that ID.");
        } else {
            printProjectDashboard(project, user);
        }
    }

    /**
     * Prints the complete dashboard of one project: its ID, description, deadline, progress
     * percentage, team, tasks, calendar of check-ins and milestones, and the whole log.
     *
     * @param project the project to show
     * @param user the signed-in student (a message is printed if they are on the team)
     */
    private static void printProjectDashboard(Project project, Student user) {
        System.out.println();
        System.out.println("===== " + project.getName().toUpperCase() + " =====");
        System.out.println("ID: " + project.getId());
        System.out.println("Description: " + project.getDescription());
        System.out.println("Deadline: " + project.getDeadline());
        System.out.println("Progress: " + project.getProgressPercent() + "% ("
                + project.getDoneTaskCount() + " of " + project.getTasks().size() + " tasks done)");
        if (project.isStudentOnTeam(user.getId())) {
            System.out.println("You are on this team.");
        }

        printTeam(project);
        printTasks(project);
        System.out.println();
        System.out.println("Calendar for this project:");
        int i = 0;
        while (i < project.getMilestones().size()) {
            System.out.println("  " + project.getMilestones().get(i).toString());
            i = i + 1;
        }
        if (project.getMilestones().size() == 0) {
            System.out.println("  No check-ins or milestones yet.");
        }
        printRecentLog(project, project.getLog().size());
    }

    /**
     * Finds and prints the earliest check-in or milestone of a project (the one with the
     * smallest date). If the project has none, it prints that no check-in is planned.
     *
     * <p>Note that the search compares the dates as text and does not skip dates that are
     * already in the past.</p>
     *
     * @param project the project whose milestones are searched
     */
    private static void printNextMilestone(Project project) {
        Milestone next = null;
        int i = 0;
        while (i < project.getMilestones().size()) {
            Milestone current = project.getMilestones().get(i);
            if (next == null || current.getDate().compareTo(next.getDate()) < 0) {
                next = current;
            }
            i = i + 1;
        }
        if (next == null) {
            System.out.println("Next check-in: none planned.");
        } else {
            System.out.println("Next check-in: " + next.toString());
        }
    }

    /**
     * Prints the last entries of a project's log, in the order they were written.
     *
     * @param project the project whose log is printed
     * @param howMany the number of most recent entries to show; if it is larger than the
     *                size of the log, the whole log is shown
     */
    private static void printRecentLog(Project project, int howMany) {
        System.out.println();
        System.out.println("Project log:");
        int start = project.getLog().size() - howMany;
        if (start < 0) {
            start = 0;
        }
        int i = start;
        while (i < project.getLog().size()) {
            System.out.println("  " + project.getLog().get(i).toString());
            i = i + 1;
        }
        if (project.getLog().size() == 0) {
            System.out.println("  No updates yet.");
        }
    }

    /**
     * Prints one calendar that mixes every project deadline, milestone/check-in, and task
     * deadline of all projects, sorted from the earliest date to the latest.
     *
     * <p>Each entry is first stored as text in the form {@code date|description}. The list is
     * then sorted with a selection sort on the first ten characters (the date). Entries whose
     * date is before today are marked as OVERDUE.</p>
     *
     * @param manager the system manager that gives access to all projects
     */
    private static void printCalendar(SystemManager manager) {
        System.out.println();
        System.out.println("===== CALENDAR: ALL MILESTONES AND DEADLINES =====");
        ArrayList<String> entries = new ArrayList<String>();
        ArrayList<Project> projects = manager.getProjects();

        int i = 0;
        while (i < projects.size()) {
            Project project = projects.get(i);
            entries.add(project.getDeadline() + "|Project deadline: " + project.getName());

            int j = 0;
            while (j < project.getMilestones().size()) {
                Milestone milestone = project.getMilestones().get(j);
                entries.add(milestone.getDate() + "|" + milestone.getKind() + ": "
                        + milestone.getTitle() + " (" + project.getName() + ")");
                j = j + 1;
            }

            int k = 0;
            while (k < project.getTasks().size()) {
                Task task = project.getTasks().get(k);
                entries.add(task.getDeadline() + "|Task: " + task.getTitle()
                        + " (" + project.getName() + ") - " + task.getStatus());
                k = k + 1;
            }
            i = i + 1;
        }

        int a = 0;
        while (a < entries.size() - 1) {
            int smallest = a;
            int b = a + 1;
            while (b < entries.size()) {
                if (getEntryDate(entries.get(b)).compareTo(getEntryDate(entries.get(smallest))) < 0) {
                    smallest = b;
                }
                b = b + 1;
            }
            String temporary = entries.get(a);
            entries.set(a, entries.get(smallest));
            entries.set(smallest, temporary);
            a = a + 1;
        }

        int c = 0;
        while (c < entries.size()) {
            String entry = entries.get(c);
            String line = entry.substring(0, 10) + " | " + entry.substring(11);
            if (isOverdue(entry.substring(0, 10))) {
                line = line + " (OVERDUE)";
            }
            System.out.println(line);
            c = c + 1;
        }

        if (entries.size() == 0) {
            System.out.println("There are no deadlines yet.");
        }
    }

    /**
     * Gets the date part (the first ten characters) of a calendar entry, so entries can be
     * sorted by date.
     *
     * @param entry a calendar entry in the form {@code yyyy-mm-dd|description}
     * @return the date text, for example {@code "2026-12-15"}
     */
    private static String getEntryDate(String entry) {
        return entry.substring(0, 10);
    }

    /**
     * Builds and prints the notifications of one user (for example deadlines that are near,
     * based on the user's notification settings).
     *
     * @param user the student whose notifications are shown
     * @param manager the system manager that gives the {@code Notifications} helper access to
     *                the projects and tasks
     */
    private static void printNotifications(Student user, SystemManager manager) {
        System.out.println();
        System.out.println("===== NOTIFICATIONS FOR " + user.getName().toUpperCase() + " =====");
        Notifications notifications = new Notifications(manager);
        ArrayList<String> messages = notifications.buildFor(user);
        int i = 0;
        while (i < messages.size()) {
            System.out.println("  " + messages.get(i));
            i = i + 1;
        }
    }

    /**
     * Prints every student in the system, one per line. If there are no students, a short
     * message is shown instead.
     *
     * @param manager the system manager that holds the list of students
     */
    private static void printStudents(SystemManager manager) {
        System.out.println();
        System.out.println("--- Students ---");
        ArrayList<Student> allStudents = manager.getStudents();

        if (allStudents.size() == 0) {
            System.out.println("There are no students yet.");
        } else {
            int i = 0;
            while (i < allStudents.size()) {
                System.out.println(allStudents.get(i).toString());
                i = i + 1;
            }
        }
    }

    /**
     * Prints every project in the system, one per line. If there are no projects, a short
     * message is shown instead.
     *
     * @param manager the system manager that holds the list of projects
     */
    private static void printProjects(SystemManager manager) {
        System.out.println();
        System.out.println("--- Projects ---");
        ArrayList<Project> allProjects = manager.getProjects();

        if (allProjects.size() == 0) {
            System.out.println("There are no projects yet.");
        } else {
            int i = 0;
            while (i < allProjects.size()) {
                System.out.println(allProjects.get(i).toString());
                i = i + 1;
            }
        }
    }

    /**
     * Prints the members of one project team. If the team is empty, a short message is shown.
     *
     * @param project the project whose team is printed
     */
    private static void printTeam(Project project) {
        System.out.println();
        System.out.println("Team for " + project.getName() + ":");
        ArrayList<Student> team = project.getTeam();

        if (team.size() == 0) {
            System.out.println("No members yet.");
        } else {
            int i = 0;
            while (i < team.size()) {
                System.out.println("  " + team.get(i).toString());
                i = i + 1;
            }
        }
    }

    /**
     * Prints all tasks of one project. A task that is past its deadline and not done is
     * marked with (OVERDUE). If there are no tasks, a short message is shown.
     *
     * @param project the project whose tasks are printed
     */
    private static void printTasks(Project project) {
        System.out.println();
        System.out.println("Tasks for " + project.getName() + ":");
        ArrayList<Task> tasks = project.getTasks();

        if (tasks.size() == 0) {
            System.out.println("No tasks yet.");
        } else {
            int i = 0;
            while (i < tasks.size()) {
                Task task = tasks.get(i);
                String line = "  " + task.toString();
                if (isOverdue(task.getDeadline()) && task.isDone() == false) {
                    line = line + " (OVERDUE)";
                }
                System.out.println(line);
                i = i + 1;
            }
        }
    }

    /**
     * Prints the tasks of every project, each line starting with the project name. Late
     * unfinished tasks are marked as OVERDUE. If no project has a task, a short message is
     * shown.
     *
     * @param manager the system manager that gives access to all projects
     */
    private static void printAllTasks(SystemManager manager) {
        System.out.println();
        System.out.println("--- All tasks in every project ---");
        ArrayList<Project> allProjects = manager.getProjects();
        int totalTasks = 0;

        int i = 0;
        while (i < allProjects.size()) {
            Project project = allProjects.get(i);
            ArrayList<Task> tasks = project.getTasks();
            int j = 0;
            while (j < tasks.size()) {
                Task task = tasks.get(j);
                String line = "Project: " + project.getName() + " -> " + task.toString();
                if (isOverdue(task.getDeadline()) && task.isDone() == false) {
                    line = line + " (OVERDUE)";
                }
                System.out.println(line);
                totalTasks = totalTasks + 1;
                j = j + 1;
            }
            i = i + 1;
        }

        if (totalTasks == 0) {
            System.out.println("There are no tasks yet.");
        }
    }

    /**
     * Checks whether a deadline is already in the past compared with today's date.
     *
     * <p>Both dates are in the format {@code yyyy-mm-dd}, so a text comparison gives the
     * same result as a date comparison. A deadline that is today is not overdue.</p>
     *
     * @param deadline the date to check, in the format {@code yyyy-mm-dd}
     * @return {@code true} if the deadline is before today; {@code false} otherwise
     */
    private static boolean isOverdue(String deadline) {
        String today = LocalDate.now().toString();
        boolean overdue = false;
        if (deadline.compareTo(today) < 0) {
            overdue = true;
        }
        return overdue;
    }

    /**
     * Asks a question and keeps asking until the user types some text that is not empty.
     * Spaces at the start and the end of the text are removed.
     *
     * @param scanner the scanner that reads the keyboard input
     * @param prompt the question shown to the user
     * @return the trimmed, non-empty text typed by the user
     */
    private static String readText(Scanner scanner, String prompt) {
        String text = "";
        boolean valid = false;
        while (valid == false) {
            printPrompt(prompt);
            text = scanner.nextLine().trim();
            if (text.length() > 0) {
                valid = true;
            } else {
                System.out.println("Please type something.");
            }
        }
        return text;
    }

    /**
     * Asks a question and keeps asking until the user types a whole number.
     *
     * @param scanner the scanner that reads the keyboard input
     * @param prompt the question shown to the user
     * @return the whole number typed by the user
     */
    private static int readNumber(Scanner scanner, String prompt) {
        int number = -1;
        boolean valid = false;
        while (valid == false) {
            printPrompt(prompt);
            String text = scanner.nextLine().trim();
            try {
                number = Integer.parseInt(text);
                valid = true;
            } catch (Exception error) {
                System.out.println("Please type a whole number.");
            }
        }
        return number;
    }

    /**
     * Asks a yes/no question and keeps asking until the user types yes, y, no, or n (in any
     * letter case).
     *
     * @param scanner the scanner that reads the keyboard input
     * @param prompt the question shown to the user
     * @return {@code true} for yes or y; {@code false} for no or n
     */
    private static boolean readYesNo(Scanner scanner, String prompt) {
        boolean answer = false;
        boolean valid = false;
        while (valid == false) {
            String text = readText(scanner, prompt).toLowerCase();
            if (text.equals("yes") || text.equals("y")) {
                answer = true;
                valid = true;
            } else if (text.equals("no") || text.equals("n")) {
                answer = false;
                valid = true;
            } else {
                System.out.println("Please type yes or no.");
            }
        }
        return answer;
    }

    /**
     * Asks for a date and keeps asking until the text has a valid {@code yyyy-mm-dd} shape.
     *
     * @param scanner the scanner that reads the keyboard input
     * @param prompt the question shown to the user
     * @return the valid date text typed by the user, for example {@code "2026-12-15"}
     * @see #isDateValid(String)
     */
    private static String readDate(Scanner scanner, String prompt) {
        String date = "";
        boolean valid = false;
        while (valid == false) {
            date = readText(scanner, prompt);
            if (isDateValid(date)) {
                valid = true;
            } else {
                System.out.println("Use the format yyyy-mm-dd, for example 2026-12-15.");
            }
        }
        return date;
    }

    /**
     * Checks whether a text looks like a valid date in the format {@code yyyy-mm-dd}.
     *
     * <p>The text must be exactly ten characters long, with digits everywhere except the
     * dashes at positions 4 and 7. The year must be 2000 or later, the month must be 1 to
     * 12, and the day must be 1 to 31. The check does not look at how many days each month
     * really has, so a date such as 2026-02-31 is accepted.</p>
     *
     * @param text the text to check
     * @return {@code true} if the text has a valid shape and valid ranges; {@code false}
     *         otherwise
     */
    private static boolean isDateValid(String text) {
        boolean valid = false;

        if (text.length() == 10) {
            boolean shapeIsGood = true;
            int i = 0;
            while (i < text.length()) {
                if (i == 4 || i == 7) {
                    if (text.charAt(i) != '-') {
                        shapeIsGood = false;
                    }
                } else {
                    if (Character.isDigit(text.charAt(i)) == false) {
                        shapeIsGood = false;
                    }
                }
                i = i + 1;
            }

            if (shapeIsGood) {
                int year = Integer.parseInt(text.substring(0, 4));
                int month = Integer.parseInt(text.substring(5, 7));
                int day = Integer.parseInt(text.substring(8, 10));
                if (year >= 2000 && month >= 1 && month <= 12 && day >= 1 && day <= 31) {
                    valid = true;
                }
            }
        }

        return valid;
    }
}
