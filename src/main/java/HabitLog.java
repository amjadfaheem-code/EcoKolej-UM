public class HabitLog extends EcoRecord {
    private String habitCategory; // e.g., "Zero Waste", "Energy", "Transport"
    private int pointsEarned;

    public HabitLog(String recordId, String authorId, String title, String date, String habitCategory, int pointsEarned) {
        super(recordId, authorId, title, date);
        this.habitCategory = habitCategory;
        this.pointsEarned = pointsEarned;
    }

    @Override
    public String getRecordType() {
        return "HABIT";
    }

    @Override
    public String getDetailsSummary() {
        return "[" + habitCategory + "] " + title + " (+" + pointsEarned + " pts)";
    }

    @Override
    public String toFileString() {
        return super.toFileString() + "|" + habitCategory + "|" + pointsEarned;
    }

    public String getHabitCategory() { return habitCategory; }
    public int getPointsEarned() { return pointsEarned; }
}