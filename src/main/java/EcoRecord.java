public abstract class EcoRecord {
    protected String recordId;
    protected String authorId;
    protected String title;
    protected String date;

    public EcoRecord(String recordId, String authorId, String title, String date) {
        this.recordId = recordId;
        this.authorId = authorId;
        this.title = title;
        this.date = date;
    }

    public abstract String getRecordType();
    public abstract String getDetailsSummary();

    public String toFileString() {
        return getRecordType() + "|" + recordId + "|" + authorId + "|" + title + "|" + date;
    }

    public String getRecordId() { return recordId; }
    public String getAuthorId() { return authorId; }
    public String getTitle() { return title; }
    public String getDate() { return date; }
}