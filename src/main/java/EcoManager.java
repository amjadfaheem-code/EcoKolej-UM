public class EcoManager {
    private static final int MAX_USERS = 100;
    private static final int MAX_RECORDS = 500;

    private User[] users;
    private int userCount;

    private EcoRecord[] records;
    private int recordCount;

    public EcoManager() {
        this.users = new User[MAX_USERS];
        this.userCount = 0;
        this.records = new EcoRecord[MAX_RECORDS];
        this.recordCount = 0;
    }

    // ==================== USER OPERATIONS ====================

    public boolean addUser(User user) {
        if (user == null || userCount >= MAX_USERS) {
            return false;
        }
        // Prevent duplicate user IDs
        if (findUserById(user.getUserId()) != null) {
            return false;
        }
        users[userCount] = user;
        userCount++;
        return true;
    }

    public User findUserById(String userId) {
        if (userId == null) return null;
        for (int i = 0; i < userCount; i++) {
            if (users[i].getUserId().equalsIgnoreCase(userId.trim())) {
                return users[i];
            }
        }
        return null;
    }

    // ==================== RECORD OPERATIONS ====================

    public boolean addRecord(EcoRecord record) {
        if (record == null || recordCount >= MAX_RECORDS) {
            return false;
        }
        // Prevent duplicate record IDs
        if (findRecordById(record.getRecordId()) != null) {
            return false;
        }
        records[recordCount] = record;
        recordCount++;

        // Automatically award points if it's a HabitLog
        if (record instanceof HabitLog) {
            HabitLog habit = (HabitLog) record;
            User author = findUserById(habit.getAuthorId());
            if (author != null) {
                author.addPoints(habit.getPointsEarned());
            }
        }
        return true;
    }

    public EcoRecord findRecordById(String recordId) {
        if (recordId == null) return null;
        for (int i = 0; i < recordCount; i++) {
            if (records[i].getRecordId().equalsIgnoreCase(recordId.trim())) {
                return records[i];
            }
        }
        return null;
    }

    // Keyword search across record titles (returns a compact matching array)
    public EcoRecord[] searchRecordsByKeyword(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return new EcoRecord[0];
        }
        String query = keyword.trim().toLowerCase();

        // Pass 1: Count matches so we allocate the exact array size
        int matchCount = 0;
        for (int i = 0; i < recordCount; i++) {
            if (records[i].getTitle().toLowerCase().contains(query)) {
                matchCount++;
            }
        }

        // Pass 2: Populate result array
        EcoRecord[] matches = new EcoRecord[matchCount];
        int idx = 0;
        for (int i = 0; i < recordCount; i++) {
            if (records[i].getTitle().toLowerCase().contains(query)) {
                matches[idx] = records[i];
                idx++;
            }
        }
        return matches;
    }

    // Claim a SurplusItem and reward the claimer +10 ecoPoints
    public boolean claimSurplusItem(String recordId, String claimerUserId) {
        EcoRecord record = findRecordById(recordId);
        User claimer = findUserById(claimerUserId);

        if (record == null || claimer == null) {
            return false;
        }
        if (!(record instanceof SurplusItem)) {
            return false; // Cannot claim a HabitLog
        }

        SurplusItem item = (SurplusItem) record;
        if (item.claimItem(claimer.getUserId())) {
            claimer.addPoints(10); // Bonus points for rescuing surplus items
            return true;
        }
        return false;
    }

    // Delete a record by ID and shift remaining array elements left to avoid gaps
    public boolean deleteRecordById(String recordId) {
        if (recordId == null) return false;
        int targetIndex = -1;

        for (int i = 0; i < recordCount; i++) {
            if (records[i].getRecordId().equalsIgnoreCase(recordId.trim())) {
                targetIndex = i;
                break;
            }
        }

        if (targetIndex == -1) {
            return false; // Not found
        }

        // Shift elements left from targetIndex
        for (int i = targetIndex; i < recordCount - 1; i++) {
            records[i] = records[i + 1];
        }
        records[recordCount - 1] = null; // Clear trailing reference
        recordCount--;
        return true;
    }

    // ==================== ANALYTICS & GETTERS ====================

    public int getTotalEcoPoints() {
        int total = 0;
        for (int i = 0; i < userCount; i++) {
            total += users[i].getEcoPoints();
        }
        return total;
    }

    public int countAvailableSurplus() {
        int available = 0;
        for (int i = 0; i < recordCount; i++) {
            if (records[i] instanceof SurplusItem) {
                SurplusItem item = (SurplusItem) records[i];
                if (!item.isClaimed()) {
                    available++;
                }
            }
        }
        return available;
    }

    // Helper for FileStorage reload so points aren't double-counted when loading from disk
    public void addRecordRaw(EcoRecord record) {
        if (record != null && recordCount < MAX_RECORDS) {
            records[recordCount] = record;
            recordCount++;
        }
    }

    public User[] getUsers() { return users; }
    public int getUserCount() { return userCount; }
    public EcoRecord[] getRecords() { return records; }
    public int getRecordCount() { return recordCount; }
}