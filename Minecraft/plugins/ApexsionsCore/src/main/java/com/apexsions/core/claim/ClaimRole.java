package com.apexsions.core.claim;

/**
 * Granular permissions and hierarchical roles for citizens within a claimed territory.
 */
public enum ClaimRole {
    OWNER(4, "Pemilik Sah", "<#f5c542><bold>Pemilik</bold></#f5c542>"),
    MANAGER(3, "Pengelola", "<aqua><bold>Pengelola</bold></aqua>"),
    BUILDER(2, "Pembangun", "<green><bold>Pembangun</bold></green>"),
    VISITOR(1, "Pengunjung", "<gray>Pengunjung</gray>");

    private final int level;
    private final String displayName;
    private final String badge;

    ClaimRole(int level, String displayName, String badge) {
        this.level = level;
        this.displayName = displayName;
        this.badge = badge;
    }

    public int getLevel() {
        return level;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getBadge() {
        return badge;
    }

    public boolean isAtLeast(ClaimRole other) {
        return this.level >= other.level;
    }

    public static ClaimRole fromString(String raw) {
        if (raw == null || raw.trim().isEmpty()) return VISITOR;
        try {
            return valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return VISITOR;
        }
    }
}
