package airrs;

import java.util.Map;

/**
 * Abstract base class for staff accounts (Authority and Admin).
 * Normal reporters never log in.
 */
public abstract class User {
    protected final String userId;
    protected final String username;
    protected String displayName;
    private final String passwordHash;
    protected boolean active;

    protected User(String userId, String username, String displayName, String passwordHash, boolean active) {
        this.userId = userId;
        this.username = username.trim().toLowerCase();
        this.displayName = displayName.trim();
        this.passwordHash = passwordHash;
        this.active = active;
    }

    public abstract UserRole getRole();

    public String getId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean hasPermission(UserRole requiredRole) {
        return this.active && getRole() == requiredRole;
    }

    public abstract Map<String, Object> toProfileDTO();
}
