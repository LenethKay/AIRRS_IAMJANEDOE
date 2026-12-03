package airrs;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Authority user account (Campus Security, GAD Office, Barangay VAW Desk).
 */
public class Authority extends User {
    private String agency;
    private String jurisdiction;

    public Authority(
        String userId,
        String username,
        String displayName,
        String passwordHash,
        String agency,
        String jurisdiction,
        boolean active
    ) {
        super(userId, username, displayName, passwordHash, active);
        this.agency = agency.trim();
        this.jurisdiction = jurisdiction.trim();
    }

    @Override
    public UserRole getRole() {
        return UserRole.AUTHORITY;
    }

    public String getAgency() {
        return agency;
    }

    public String getJurisdiction() {
        return jurisdiction;
    }

    public void updateDetails(String agency, String jurisdiction) {
        this.agency = agency.trim();
        this.jurisdiction = jurisdiction.trim();
    }

    public void updateStatus(Report report, ReportStatus status, String publicNote) {
        if (!hasPermission(UserRole.AUTHORITY)) {
            throw new UnauthorizedAccessException("Authority account is inactive.");
        }
        report.updateStatus(status, publicNote);
    }

    public void overrideThreatLevel(Report report, ThreatLevel level, String reason) {
        if (!hasPermission(UserRole.AUTHORITY)) {
            throw new UnauthorizedAccessException("Authority account is inactive.");
        }
        report.overrideThreatLevel(level, this.agency, reason);
    }

    @Override
    public Map<String, Object> toProfileDTO() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("userId", userId);
        m.put("username", username);
        m.put("displayName", displayName);
        m.put("role", getRole().name());
        m.put("agency", agency);
        m.put("jurisdiction", jurisdiction);
        m.put("active", active);
        return m;
    }
}
