public abstract class User {
    protected String userId;
    protected String name;
    protected String kolej;
    protected int ecoPoints;

    public User(String userId, String name, String kolej, int ecoPoints) {
        this.userId = userId;
        this.name = name;
        this.kolej = kolej;
        this.ecoPoints = ecoPoints;
    }

    public abstract String getRole();
    public abstract String getDashboardBadge();

    public void addPoints(int points) {
        if (points > 0) {
            this.ecoPoints += points;
        }
    }

    public String toFileString() {
        return getRole() + "|" + userId + "|" + name + "|" + kolej + "|" + ecoPoints;
    }

    public String getUserId() { return userId; }
    public String getName() { return name; }
    public String getKolej() { return kolej; }
    public int getEcoPoints() { return ecoPoints; }
}