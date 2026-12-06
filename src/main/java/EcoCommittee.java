public class EcoCommittee extends User {
    private String bureau;

    public EcoCommittee(String userId, String name, String kolej, int ecoPoints, String bureau) {
        super(userId, name, kolej, ecoPoints);
        this.bureau = bureau;
    }

    @Override
    public String getRole() {
        return "COMMITTEE";
    }

    @Override
    public String getDashboardBadge() {
        return "Committee (" + bureau + ")";
    }

    @Override
    public String toFileString() {
        return super.toFileString() + "|" + bureau;
    }

    public String getBureau() { return bureau; }
}