package airrs;

public enum ModerationAction {
    KEEP,
    REMOVE;

    public static ModerationAction fromString(String raw) {
        if (raw == null) {
            throw new InvalidReportException("Moderation action must be KEEP or REMOVE.");
        }
        String upper = raw.trim().toUpperCase();
        if ("KEEP".equals(upper)) {
            return KEEP;
        }
        if ("REMOVE".equals(upper)) {
            return REMOVE;
        }
        throw new InvalidReportException("Moderation action must be KEEP or REMOVE.");
    }
}
