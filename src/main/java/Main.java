import java.io.IOException;
import java.time.LocalDate;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        EcoManager manager = new EcoManager();

        // 1. Load existing data from users.txt & records.txt (or seed sample data on first run)
        FileStorage.loadData(manager);
        if (manager.getUserCount() == 0) {
            FileStorage.seedInitialData(manager);
            FileStorage.saveData(manager);
        }

        System.out.println("====================================================");
        System.out.println("   EcoKolej — Campus Sustainability & Zero-Waste    ");
        System.out.println("====================================================");

        // Select active user for terminal actions
        User currentUser = selectActiveUser(scanner, manager);

        boolean running = true;
        while (running) {
            System.out.println("\n----------------------------------------------------");
            System.out.println("Active User: " + currentUser.getName() + " [" + currentUser.getUserId()
                    + " | " + currentUser.getDashboardBadge() + " | " + currentUser.getEcoPoints() + " pts]");
            System.out.println("----------------------------------------------------");
            System.out.println("1. Launch Web Dashboard (http://localhost:8080)");
            System.out.println("2. View All Community Records");
            System.out.println("3. Log Daily Eco-Habit (+EcoPoints)");
            System.out.println("4. Post Surplus Food / Item");
            System.out.println("5. Claim Available Surplus Item");
            System.out.println("6. Search Records by Keyword");
            System.out.println("7. Ask EcoAI Sustainability Assistant (ILMU)");
            System.out.println("8. Switch Active User");
            System.out.println("9. [Committee Only] Delete Record / Export Report");
            System.out.println("0. Save & Exit");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    launchWebMode(scanner, manager);
                    break;

                case "2":
                    displayAllRecords(manager);
                    break;

                case "3":
                    handleLogHabit(scanner, manager, currentUser);
                    break;

                case "4":
                    handlePostSurplus(scanner, manager, currentUser);
                    break;

                case "5":
                    handleClaimSurplus(scanner, manager, currentUser);
                    break;

                case "6":
                    handleSearchRecords(scanner, manager);
                    break;

                case "7":
                    handleAskAI(scanner);
                    break;

                case "8":
                    currentUser = selectActiveUser(scanner, manager);
                    break;

                case "9":
                    handleCommitteeMenu(scanner, manager, currentUser);
                    break;

                case "0":
                    FileStorage.saveData(manager);
                    System.out.println("All changes saved to users.txt and records.txt. Goodbye!");
                    running = false;
                    break;

                default:
                    System.out.println("Invalid option. Please enter 0 to 9.");
            }
        }
        scanner.close();
    }

    // ==================== MENU HANDLERS ====================

    private static User selectActiveUser(Scanner scanner, EcoManager manager) {
        System.out.println("\nRegistered Residents:");
        User[] users = manager.getUsers();
        for (int i = 0; i < manager.getUserCount(); i++) {
            User u = users[i];
            System.out.println("  [" + u.getUserId() + "] " + u.getName()
                    + " (" + u.getKolej() + " - " + u.getRole() + " - " + u.getEcoPoints() + " pts)");
        }
        System.out.print("Enter User ID to log in (default U001): ");
        String inputId = scanner.nextLine().trim();
        if (inputId.isEmpty()) inputId = "U001";

        User found = manager.findUserById(inputId);
        if (found == null) {
            System.out.println("User ID not found. Defaulting to " + users[0].getName() + ".");
            return users[0];
        }
        return found;
    }

    private static void launchWebMode(Scanner scanner, EcoManager manager) {
        WebServer webServer = new WebServer(manager);
        try {
            webServer.start();
            System.out.println("\n[WEB SERVER RUNNING] Open your browser and go to: http://localhost:8080");
            System.out.println("Press ENTER in this terminal anytime to stop the web server and return to menu...");
            scanner.nextLine();
            webServer.stop();
            System.out.println("[WEB SERVER STOPPED] Returned to console menu.");
        } catch (IOException e) {
            System.out.println("[Error] Could not start web server on port 8080: " + e.getMessage());
        }
    }

    private static void displayAllRecords(EcoManager manager) {
        System.out.println("\n=== ACTIVE COMMUNITY RECORDS (" + manager.getRecordCount() + ") ===");
        EcoRecord[] records = manager.getRecords();
        if (manager.getRecordCount() == 0) {
            System.out.println("No records found.");
            return;
        }
        for (int i = 0; i < manager.getRecordCount(); i++) {
            EcoRecord r = records[i];
            System.out.println(r.getRecordId() + " | " + r.getRecordType() + " | "
                    + r.getDetailsSummary() + " | By: " + r.getAuthorId() + " (" + r.getDate() + ")");
        }
    }

    private static void handleLogHabit(Scanner scanner, EcoManager manager, User currentUser) {
        System.out.print("Enter eco-habit description (e.g., Used reusable tumbler): ");
        String title = scanner.nextLine().trim();
        if (title.isEmpty()) {
            System.out.println("Cancelled: description cannot be empty.");
            return;
        }

        System.out.print("Category (1 = Zero Waste [+15 pts], 2 = Transport [+20 pts], 3 = Energy [+10 pts]): ");
        String catChoice = scanner.nextLine().trim();
        String category = "Zero Waste";
        int points = 15;
        if ("2".equals(catChoice)) {
            category = "Transport";
            points = 20;
        } else if ("3".equals(catChoice)) {
            category = "Energy";
            points = 10;
        }

        String recordId = "R" + (100 + manager.getRecordCount() + 1);
        HabitLog log = new HabitLog(recordId, currentUser.getUserId(), title, LocalDate.now().toString(), category, points);
        if (manager.addRecord(log)) {
            FileStorage.saveData(manager);
            System.out.println("Logged! +" + points + " EcoPoints awarded to " + currentUser.getName() + ".");
        }
    }

    private static void handlePostSurplus(Scanner scanner, EcoManager manager, User currentUser) {
        System.out.print("Enter surplus food/item name: ");
        String title = scanner.nextLine().trim();
        System.out.print("Enter pickup location (e.g., KK12 Block B Lobby): ");
        String location = scanner.nextLine().trim();

        if (title.isEmpty() || location.isEmpty()) {
            System.out.println("Cancelled: item name and location are required.");
            return;
        }

        String recordId = "R" + (100 + manager.getRecordCount() + 1);
        SurplusItem item = new SurplusItem(recordId, currentUser.getUserId(), title, LocalDate.now().toString(), location, false, "NONE");
        if (manager.addRecord(item)) {
            FileStorage.saveData(manager);
            System.out.println("Surplus item posted with ID " + recordId + "!");
        }
    }

    private static void handleClaimSurplus(Scanner scanner, EcoManager manager, User currentUser) {
        displayAllRecords(manager);
        System.out.print("\nEnter the Record ID of the SURPLUS item to claim (e.g., R102): ");
        String recordId = scanner.nextLine().trim();

        if (manager.claimSurplusItem(recordId, currentUser.getUserId())) {
            FileStorage.saveData(manager);
            System.out.println("Success! You claimed " + recordId + " and earned +10 bonus EcoPoints!");
        } else {
            System.out.println("Unable to claim. Make sure the ID is an unclaimed SURPLUS item.");
        }
    }

    private static void handleSearchRecords(Scanner scanner, EcoManager manager) {
        System.out.print("Enter search keyword: ");
        String keyword = scanner.nextLine().trim();
        EcoRecord[] matches = manager.searchRecordsByKeyword(keyword);

        System.out.println("Found " + matches.length + " matching record(s):");
        for (EcoRecord r : matches) {
            System.out.println("  -> " + r.getRecordId() + " [" + r.getRecordType() + "] " + r.getDetailsSummary());
        }
    }

    private static void handleAskAI(Scanner scanner) {
        System.out.print("Ask EcoAI a sustainability question: ");
        String prompt = scanner.nextLine().trim();
        if (prompt.isEmpty()) return;

        System.out.println("Contacting ILMU AI...");
        try {
            String reply = AIHelper.ask(prompt);
            System.out.println("\n[EcoAI Response]\n" + reply);
        } catch (AIServiceException e) {
            System.out.println("\n[EcoAI Offline Mode] (" + e.getMessage() + ")");
            System.out.println(AIHelper.getOfflineFallback(prompt));
        }
    }

    private static void handleCommitteeMenu(Scanner scanner, EcoManager manager, User currentUser) {
        // Role-based access check using instanceof
        if (!(currentUser instanceof EcoCommittee)) {
            System.out.println("[Access Denied] Only EcoCommittee members can delete records or export official reports.");
            return;
        }

        System.out.println("\n--- EcoCommittee Admin Panel ---");
        System.out.println("1. Export Official Sustainability Summary (report.txt)");
        System.out.println("2. Delete a Record by ID");
        System.out.print("Choose admin action: ");
        String sub = scanner.nextLine().trim();

        if ("1".equals(sub)) {
            FileStorage.exportReport(manager);
            System.out.println("Official report exported to report.txt!");
        } else if ("2".equals(sub)) {
            System.out.print("Enter Record ID to delete: ");
            String id = scanner.nextLine().trim();
            if (manager.deleteRecordById(id)) {
                FileStorage.saveData(manager);
                System.out.println("Record " + id + " deleted.");
            } else {
                System.out.println("Record ID not found.");
            }
        }
    }
}