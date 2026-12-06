import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class FileStorage {
    private static final String USERS_FILE = "users.txt";
    private static final String RECORDS_FILE = "records.txt";
    private static final String REPORT_FILE = "report.txt";

    // ==================== SAVE TO DISK ====================

    public static void saveData(EcoManager manager) {
        saveUsers(manager);
        saveRecords(manager);
    }

    private static void saveUsers(EcoManager manager) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(USERS_FILE))) {
            User[] users = manager.getUsers();
            for (int i = 0; i < manager.getUserCount(); i++) {
                writer.write(users[i].toFileString());
                writer.newLine();
            }
        } catch (IOException e) {
            System.out.println("[FileStorage Error] Could not save users: " + e.getMessage());
        }
    }

    private static void saveRecords(EcoManager manager) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(RECORDS_FILE))) {
            EcoRecord[] records = manager.getRecords();
            for (int i = 0; i < manager.getRecordCount(); i++) {
                writer.write(records[i].toFileString());
                writer.newLine();
            }
        } catch (IOException e) {
            System.out.println("[FileStorage Error] Could not save records: " + e.getMessage());
        }
    }

    // ==================== LOAD FROM DISK ====================

    public static void loadData(EcoManager manager) {
        File userFile = new File(USERS_FILE);
        File recordFile = new File(RECORDS_FILE);

        if (!userFile.exists() && !recordFile.exists()) {
            seedDefaultData(manager);
            saveData(manager);
            return;
        }

        if (userFile.exists()) {
            loadUsers(manager, userFile);
        }
        if (recordFile.exists()) {
            loadRecords(manager, recordFile);
        }
    }

    private static void loadUsers(EcoManager manager, File file) {
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split("\\|");
                // Format: ROLE|userId|name|kolej|ecoPoints|extraField
                if (parts.length < 6) continue;

                String role = parts[0];
                String userId = parts[1];
                String name = parts[2];
                String kolej = parts[3];
                int ecoPoints = Integer.parseInt(parts[4]);
                String extra = parts[5];

                if ("STUDENT".equalsIgnoreCase(role)) {
                    manager.addUser(new Student(userId, name, kolej, ecoPoints, extra));
                } else if ("COMMITTEE".equalsIgnoreCase(role)) {
                    manager.addUser(new EcoCommittee(userId, name, kolej, ecoPoints, extra));
                }
            }
        } catch (IOException | NumberFormatException e) {
            System.out.println("[FileStorage Error] Could not load users: " + e.getMessage());
        }
    }

    private static void loadRecords(EcoManager manager, File file) {
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split("\\|");
                if (parts.length < 7) continue;

                String type = parts[0];
                String recordId = parts[1];
                String authorId = parts[2];
                String title = parts[3];
                String date = parts[4];

                if ("HABIT".equalsIgnoreCase(type) && parts.length >= 7) {
                    String category = parts[5];
                    int points = Integer.parseInt(parts[6]);
                    manager.addRecordRaw(new HabitLog(recordId, authorId, title, date, category, points));
                } else if ("SURPLUS".equalsIgnoreCase(type) && parts.length >= 8) {
                    String location = parts[5];
                    boolean isClaimed = Boolean.parseBoolean(parts[6]);
                    String claimedBy = parts[7];
                    manager.addRecordRaw(new SurplusItem(recordId, authorId, title, date, location, isClaimed, claimedBy));
                }
            }
        } catch (IOException | NumberFormatException e) {
            System.out.println("[FileStorage Error] Could not load records: " + e.getMessage());
        }
    }

    // ==================== EXPORT REPORT ====================

    public static boolean exportReport(EcoManager manager) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(REPORT_FILE))) {
            writer.write("==========================================");
            writer.newLine();
            writer.write("     ECOKOLEJ SUSTAINABILITY REPORT       ");
            writer.newLine();
            writer.write("==========================================");
            writer.newLine();
            writer.write("Total Registered Users : " + manager.getUserCount());
            writer.newLine();
            writer.write("Total Campus EcoPoints : " + manager.getTotalEcoPoints());
            writer.newLine();
            writer.write("Total Logged Records   : " + manager.getRecordCount());
            writer.newLine();
            writer.write("Available Surplus Items: " + manager.countAvailableSurplus());
            writer.newLine();
            writer.write("------------------------------------------");
            writer.newLine();
            writer.write("USERS:");
            writer.newLine();

            User[] users = manager.getUsers();
            for (int i = 0; i < manager.getUserCount(); i++) {
                User u = users[i];
                writer.write("- [" + u.getUserId() + "] " + u.getName() + " (" + u.getKolej() + ") | "
                        + u.getEcoPoints() + " pts | " + u.getDashboardBadge());
                writer.newLine();
            }

            writer.write("------------------------------------------");
            writer.newLine();
            writer.write("RECORDS:");
            writer.newLine();

            EcoRecord[] records = manager.getRecords();
            for (int i = 0; i < manager.getRecordCount(); i++) {
                EcoRecord r = records[i];
                writer.write("- [" + r.getRecordId() + "] (" + r.getDate() + ") " + r.getDetailsSummary());
                writer.newLine();
            }

            writer.write("==========================================");
            writer.newLine();
            return true;
        } catch (IOException e) {
            System.out.println("[FileStorage Error] Could not export report: " + e.getMessage());
            return false;
        }
    }

    // ==================== INITIAL SAMPLE DATA ====================

    private static void seedDefaultData(EcoManager manager) {
        manager.addUser(new Student("U001", "Amjad Faheem", "KK5", 60, "25002325"));
        manager.addUser(new Student("U002", "Asmit", "KK10", 35, "25120043"));
        manager.addUser(new Student("U003", "Mayihadi", "KK8", 7, "25007519"));
        manager.addUser(new EcoCommittee("C001", "Japesh", "KK12", 120, "Waste Management"));

        manager.addRecordRaw(new HabitLog("R001", "U001", "Used reusable tumbler at Bayu Cafe", "2026-12-05", "Zero Waste", 15));
        manager.addRecordRaw(new HabitLog("R002", "U002", "Walked to FSKTM instead of Grab", "2026-12-06", "Transport", 20));
        manager.addRecordRaw(new SurplusItem("R003", "U003", "Desk Study Lamp", "2026-12-06", "KK12 Block B Lobby", false, "NONE"));
        manager.addRecordRaw(new SurplusItem("R004", "U001", "Extra Packed Nasi Lemak (2 boxes)", "2026-12-06", "KK12 Cafe", false, "NONE"));
    }

    public static void seedInitialData(EcoManager manager) {
        manager.addUser(new Student("U001", "Amjad", "KK12", 45, "24001234"));
        manager.addUser(new EcoCommittee("U002", "Maisara", "KK12", 120, "Zero Waste Bureau"));
        manager.addUser(new Student("U003", "Aishah", "KK8", 30, "24005678"));

        manager.addRecord(new HabitLog("R101", "U001", "Brought reusable tumbler to cafe", "2026-12-06", "Zero Waste", 15));
        manager.addRecord(new SurplusItem("R102", "U002", "Extra Nasi Ayam Pack", "2026-12-06", "KK12 Block B Lobby", false, "NONE"));
    }
}