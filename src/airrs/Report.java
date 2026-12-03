package airrs;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Abstract base class representing any safety report submitted to AIRRS.
 * Encapsulates sensitive fields (such as codeHash) and validates state transitions.
 */
public abstract class Report {
    protected final String reportId;
    private final String codeHash;
    protected final String trackingPrefix;
    protected String title;
    protected String description;
    protected String location;
    protected String landmarkNote;
    protected String incidentDate;
    protected String incidentTime;
    protected ThreatLevel threatLevel;
    protected String threatExplanation;
    protected List<AirrsModels.ThreatFactor> threatFactors;
    protected String overriddenBy;
    protected String overrideReason;
    protected ReportStatus status;
    protected String publicNote;
    protected String assignedOffice;
    protected final String createdAt;
    protected String updatedAt;
    protected int corroborations;
    protected int flagCount;
    protected List<String> flagReasons;
    protected AirrsModels.EvidenceAttachment evidence;
    protected int maskedEntitiesCount;
    protected boolean hiddenFromFeed;

    public static final class InitProps {
        public String reportId;
        public String codeHash;
        public String trackingPrefix;
        public String title;
        public String description;
        public String location;
        public String landmarkNote;
        public String incidentDate;
        public String incidentTime;
        public String assignedOffice;
        public int maskedEntitiesCount = 0;
        public AirrsModels.EvidenceAttachment evidence;
        public String createdAt;
        public String updatedAt;
        public ReportStatus status = ReportStatus.RECEIVED;
        public String publicNote;
        public int corroborations = 0;
        public int flagCount = 0;
        public List<String> flagReasons = new ArrayList<>();
        public boolean hiddenFromFeed = false;
        public ThreatLevel threatLevel = ThreatLevel.LOW;
        public String threatExplanation = "Pending classification.";
        public List<AirrsModels.ThreatFactor> threatFactors = new ArrayList<>();
        public String overriddenBy;
        public String overrideReason;
    }

    protected Report(InitProps props) {
        if (props.title == null || props.title.trim().length() < 4) {
            throw new InvalidReportException("Report title must be at least 4 characters long.");
        }
        if (props.description == null || props.description.trim().length() < 15) {
            throw new InvalidReportException(
                "Please provide at least 15 characters describing what happened or what hazard was observed."
            );
        }
        if (props.location == null || props.location.trim().length() < 2) {
            throw new InvalidReportException("Please select a campus or community location.");
        }

        this.reportId = props.reportId;
        this.codeHash = props.codeHash;
        this.trackingPrefix = props.trackingPrefix;
        this.title = props.title.trim();
        this.description = props.description.trim();
        this.location = props.location.trim();
        this.landmarkNote = (props.landmarkNote != null && !props.landmarkNote.trim().isEmpty())
            ? props.landmarkNote.trim()
            : null;
        this.incidentDate = props.incidentDate;
        this.incidentTime = props.incidentTime;
        this.assignedOffice = props.assignedOffice;
        this.maskedEntitiesCount = props.maskedEntitiesCount;
        this.evidence = props.evidence;
        this.createdAt = props.createdAt != null ? props.createdAt : Instant.now().toString();
        this.updatedAt = props.updatedAt != null ? props.updatedAt : this.createdAt;
        this.status = props.status != null ? props.status : ReportStatus.RECEIVED;
        this.publicNote = props.publicNote != null
            ? props.publicNote
            : "Your report has been received and routed to the appropriate local safety office.";
        this.corroborations = props.corroborations;
        this.flagCount = props.flagCount;
        this.flagReasons = props.flagReasons != null ? new ArrayList<>(props.flagReasons) : new ArrayList<>();
        this.hiddenFromFeed = props.hiddenFromFeed;
        this.threatLevel = props.threatLevel != null ? props.threatLevel : ThreatLevel.LOW;
        this.threatExplanation = props.threatExplanation != null ? props.threatExplanation : "Pending classification.";
        this.threatFactors = props.threatFactors != null ? new ArrayList<>(props.threatFactors) : new ArrayList<>();
        this.overriddenBy = props.overriddenBy;
        this.overrideReason = props.overrideReason;
    }

    public abstract ReportType getType();

    public abstract String getCategory();

    public abstract int getBaseScore();

    public String getId() {
        return reportId;
    }

    public String getCodeHash() {
        return codeHash;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public String getIncidentDate() {
        return incidentDate;
    }

    public String getIncidentTime() {
        return incidentTime;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public ThreatLevel getThreatLevel() {
        return threatLevel;
    }

    public String getThreatExplanation() {
        return threatExplanation;
    }

    public ReportStatus getStatus() {
        return status;
    }

    public String getPublicNote() {
        return publicNote;
    }

    public String getAssignedOffice() {
        return assignedOffice;
    }

    public int getCorroborations() {
        return corroborations;
    }

    public int getFlagCount() {
        return flagCount;
    }

    public boolean isHiddenFromFeed() {
        return hiddenFromFeed;
    }

    public boolean isOverridden() {
        return overriddenBy != null && !overriddenBy.isEmpty();
    }

    public String getOverrideReason() {
        return overrideReason;
    }

    public void applyThreatAssessment(AirrsModels.ThreatAssessment assessment) {
        if (this.overriddenBy != null) {
            return;
        }
        this.threatLevel = assessment.level;
        this.threatExplanation = assessment.summary;
        this.threatFactors = new ArrayList<>(assessment.factors);
    }

    public int addCorroboration() {
        this.corroborations += 1;
        return this.corroborations;
    }

    public int removeCorroboration() {
        this.corroborations = Math.max(0, this.corroborations - 1);
        return this.corroborations;
    }

    public int flag(String reason) {
        String cleanReason = reason == null ? "" : reason.trim();
        if (cleanReason.length() < 3) {
            throw new InvalidReportException("Please select or provide a brief reason for flagging this post.");
        }
        this.flagCount += 1;
        this.flagReasons.add(cleanReason);
        return this.flagCount;
    }

    public void clearFlags() {
        this.flagCount = 0;
    }

    public void setHiddenFromFeed(boolean hidden) {
        this.hiddenFromFeed = hidden;
        this.updatedAt = Instant.now().toString();
    }

    public void updateStatus(ReportStatus newStatus, String publicNote) {
        if (newStatus == null) {
            throw new InvalidReportException("Invalid report status.");
        }
        this.status = newStatus;
        if (publicNote != null && !publicNote.trim().isEmpty()) {
            this.publicNote = publicNote.trim();
        }
        this.updatedAt = Instant.now().toString();
    }

    public void overrideThreatLevel(ThreatLevel newLevel, String authorityName, String reason) {
        if (newLevel == null) {
            throw new InvalidReportException("Threat level must be Level 1, Level 2, or Level 3.");
        }
        if (reason == null || reason.trim().length() < 5) {
            throw new InvalidReportException(
                "Please provide a brief reason when overriding the computed threat level."
            );
        }
        this.threatLevel = newLevel;
        this.overriddenBy = authorityName;
        this.overrideReason = reason.trim();
        this.threatExplanation = "Manually adjusted to " + newLevel.getLabel()
            + " by " + authorityName + ": " + this.overrideReason;
        this.updatedAt = Instant.now().toString();
    }

    public Map<String, Object> getPublicView(boolean hasCorroborated) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("reportId", reportId);
        m.put("type", getType().getValue());
        m.put("category", getCategory());
        m.put("title", title);
        m.put("location", location);
        if (landmarkNote != null) m.put("landmarkNote", landmarkNote);
        m.put("incidentDate", incidentDate);
        m.put("incidentTime", incidentTime);
        m.put("description", description);
        m.put("threatLevel", threatLevel.getValue());
        m.put("threatLabel", threatLevel.getLabel());
        m.put("threatExplanation", threatExplanation);
        m.put("overridden", isOverridden());
        m.put("status", status.getLabel());
        m.put("publicNote", publicNote);
        m.put("assignedOffice", assignedOffice);
        m.put("createdAt", createdAt);
        m.put("updatedAt", updatedAt);
        m.put("corroborations", corroborations);
        m.put("hasCorroborated", hasCorroborated);
        m.put("flagCount", flagCount);
        m.put("maskedEntitiesCount", maskedEntitiesCount);
        return m;
    }

    public Map<String, Object> getAuthorityView(int recurrenceCount) {
        Map<String, Object> m = getPublicView(false);
        m.put("trackingPrefix", trackingPrefix);
        if (evidence != null) m.put("evidence", evidence.toMap());
        m.put("threatFactors", AirrsModels.toFactorMaps(threatFactors));
        if (overriddenBy != null) m.put("overriddenBy", overriddenBy);
        if (overrideReason != null) m.put("overrideReason", overrideReason);
        m.put("flagReasons", new ArrayList<>(flagReasons));
        m.put("recurrenceCount", recurrenceCount);
        m.put("hiddenFromFeed", hiddenFromFeed);
        return m;
    }

    public Map<String, Object> toJSONRecord() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("reportId", reportId);
        m.put("codeHash", codeHash);
        m.put("trackingPrefix", trackingPrefix);
        m.put("type", getType().getValue());
        m.put("category", getCategory());
        m.put("title", title);
        m.put("description", description);
        m.put("location", location);
        if (landmarkNote != null) m.put("landmarkNote", landmarkNote);
        m.put("incidentDate", incidentDate);
        m.put("incidentTime", incidentTime);
        m.put("threatLevel", threatLevel.getValue());
        m.put("threatExplanation", threatExplanation);
        m.put("threatFactors", AirrsModels.toFactorMaps(threatFactors));
        if (overriddenBy != null) m.put("overriddenBy", overriddenBy);
        if (overrideReason != null) m.put("overrideReason", overrideReason);
        m.put("status", status.getLabel());
        m.put("publicNote", publicNote);
        m.put("assignedOffice", assignedOffice);
        m.put("createdAt", createdAt);
        m.put("updatedAt", updatedAt);
        m.put("corroborations", corroborations);
        m.put("flagCount", flagCount);
        m.put("flagReasons", new ArrayList<>(flagReasons));
        if (evidence != null) m.put("evidence", evidence.toMap());
        m.put("maskedEntitiesCount", maskedEntitiesCount);
        m.put("hiddenFromFeed", hiddenFromFeed);
        return m;
    }
}
