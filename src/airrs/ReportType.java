package airrs;

public enum ReportType {
    INCIDENT("INCIDENT"),
    HAZARD("HAZARD");

    private final String value;

    ReportType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static ReportType fromString(String raw) {
        if (raw != null && raw.trim().equalsIgnoreCase("HAZARD")) {
            return HAZARD;
        }
        return INCIDENT;
    }
}
