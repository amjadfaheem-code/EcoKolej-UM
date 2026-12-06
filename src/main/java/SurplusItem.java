public class SurplusItem extends EcoRecord {
    private String pickupLocation;
    private boolean isClaimed;
    private String claimedByUserId;

    public SurplusItem(String recordId, String authorId, String title, String date,
                       String pickupLocation, boolean isClaimed, String claimedByUserId) {
        super(recordId, authorId, title, date);
        this.pickupLocation = pickupLocation;
        this.isClaimed = isClaimed;
        this.claimedByUserId = (claimedByUserId == null || claimedByUserId.isEmpty()) ? "NONE" : claimedByUserId;
    }

    @Override
    public String getRecordType() {
        return "SURPLUS";
    }

    @Override
    public String getDetailsSummary() {
        String status = isClaimed ? "CLAIMED by " + claimedByUserId : "AVAILABLE at " + pickupLocation;
        return title + " — " + status;
    }

    public boolean claimItem(String claimerId) {
        if (isClaimed) {
            return false;
        }
        this.isClaimed = true;
        this.claimedByUserId = claimerId;
        return true;
    }

    @Override
    public String toFileString() {
        return super.toFileString() + "|" + pickupLocation + "|" + isClaimed + "|" + claimedByUserId;
    }

    public String getPickupLocation() { return pickupLocation; }
    public boolean isClaimed() { return isClaimed; }
    public String getClaimedByUserId() { return claimedByUserId; }
}