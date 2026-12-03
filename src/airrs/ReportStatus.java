package airrs;

public enum ReportStatus {
    RECEIVED("Received"),
    UNDER_REVIEW("Under Review"),
    ACTION_TAKEN("Action Taken"),
    RESOLVED("Resolved"),
    DISMISSED("Dismissed");

    private final String label;

    ReportStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static ReportStatus fromString(String raw) {
        if (raw == null) {
            throw new InvalidReportException("Invalid report status: null");
        }
        String trimmed = raw.trim();
        for (ReportStatus status : values()) {
            if (status.label.equals(trimmed) || status.name().equals(trimmed)) {
                return status;
            }
        }
        throw new InvalidReportException("Invalid report status: " + raw);
    }
}
