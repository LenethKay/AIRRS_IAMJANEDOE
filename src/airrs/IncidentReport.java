package airrs;

import java.util.Map;

/**
 * Person-related safety incidents (Harassment, Catcalling, Stalking, Threats, Assault).
 */
public class IncidentReport extends Report {
    private final String category;
    private final String offenderNotes;

    public IncidentReport(InitProps props, String category, String offenderNotes) {
        super(props);
        if (category == null || category.trim().isEmpty()) {
            throw new InvalidReportException("Please select an incident category.");
        }
        this.category = category.trim();
        this.offenderNotes = (offenderNotes != null && !offenderNotes.trim().isEmpty())
            ? offenderNotes.trim()
            : null;
    }

    @Override
    public ReportType getType() {
        return ReportType.INCIDENT;
    }

    @Override
    public String getCategory() {
        return category;
    }

    @Override
    public int getBaseScore() {
        return switch (category) {
            case "Physical Assault" -> 78;
            case "Unwanted Touching / Groping" -> 75;
            case "Threats" -> 72;
            case "Stalking", "Voyeurism / Illegal Photo-Taking", "Public Indecency / Exposure" -> 70;
            case "Being Followed", "Theft / Snatching" -> 55;
            case "Harassment" -> 50;
            case "Online / Cyber Harassment" -> 48;
            case "Verbal Abuse", "Intoxicated / Disorderly Person" -> 45;
            case "Catcalling", "Suspicious Person" -> 42;
            default -> 30;
        };
    }

    @Override
    public Map<String, Object> getAuthorityView(int recurrenceCount) {
        Map<String, Object> m = super.getAuthorityView(recurrenceCount);
        if (offenderNotes != null) {
            m.put("offenderNotes", offenderNotes);
        }
        return m;
    }

    @Override
    public Map<String, Object> toJSONRecord() {
        Map<String, Object> m = super.toJSONRecord();
        if (offenderNotes != null) {
            m.put("offenderNotes", offenderNotes);
        }
        return m;
    }
}
