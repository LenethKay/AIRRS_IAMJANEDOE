package airrs;

public enum ThreatLevel {
    LOW(1, "Level 1 · Low"),
    MEDIUM(2, "Level 2 · Medium"),
    HIGH(3, "Level 3 · High");

    private final int value;
    private final String label;

    ThreatLevel(int value, String label) {
        this.value = value;
        this.label = label;
    }

    public int getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    public static ThreatLevel fromInt(int val) {
        for (ThreatLevel level : values()) {
            if (level.value == val) {
                return level;
            }
        }
        throw new InvalidReportException("Threat level must be Level 1, Level 2, or Level 3.");
    }
}
