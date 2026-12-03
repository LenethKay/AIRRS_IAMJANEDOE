package airrs;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * System moderator account. Can only review posts that community readers have flagged.
 */
public class Admin extends User {
    public Admin(String userId, String username, String displayName, String passwordHash, boolean active) {
        super(userId, username, displayName, passwordHash, active);
    }

    @Override
    public UserRole getRole() {
        return UserRole.ADMIN;
    }

    public void reviewFlaggedPost(Report report, ModerationAction action) {
        if (!hasPermission(UserRole.ADMIN)) {
            throw new UnauthorizedAccessException("Admin privileges required.");
        }
        if (report.getFlagCount() <= 0) {
            throw new UnauthorizedAccessException(
                "Admins can only review posts that community readers have flagged."
            );
        }
        if (action == ModerationAction.REMOVE) {
            report.setHiddenFromFeed(true);
            report.clearFlags();
        } else {
            report.clearFlags();
        }
    }

    @Override
    public Map<String, Object> toProfileDTO() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("userId", userId);
        m.put("username", username);
        m.put("displayName", displayName);
        m.put("role", getRole().name());
        m.put("active", active);
        return m;
    }
}
