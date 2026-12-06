public class Student extends User {
    private String matricNo;

    public Student(String userId, String name, String kolej, int ecoPoints, String matricNo) {
        super(userId, name, kolej, ecoPoints);
        this.matricNo = matricNo;
    }

    @Override
    public String getRole() {
        return "STUDENT";
    }

    @Override
    public String getDashboardBadge() {
        if (ecoPoints >= 100) return "Eco Champion";
        if (ecoPoints >= 50) return "Green Warrior";
        return "Eco Starter";
    }

    @Override
    public String toFileString() {
        return super.toFileString() + "|" + matricNo;
    }

    public String getMatricNo() { return matricNo; }
}