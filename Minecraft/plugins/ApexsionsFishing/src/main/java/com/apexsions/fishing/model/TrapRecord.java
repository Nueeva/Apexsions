package com.apexsions.fishing.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Pure persistent record for a lazy zero-lag Fish Trap (/fish trap).
 * Stores world name (not a live World reference) so unloaded worlds never corrupt YAML data.
 */
public record TrapRecord(
        @NotNull String worldName,
        int x,
        int y,
        int z,
        @NotNull FishingEnvironment environment,
        long placedEpochMs,
        long lastCollectEpochMs,
        int tier
) {

    public TrapRecord {
        worldName = worldName != null ? worldName.trim() : "world";
        environment = environment != null ? environment : FishingEnvironment.WATER;
        tier = Math.max(1, Math.min(3, tier));
    }

    public @NotNull TrapRecord withLastCollectEpochMs(long newCollectMs) {
        return new TrapRecord(worldName, x, y, z, environment, placedEpochMs, newCollectMs, tier);
    }

    public @NotNull String serialize() {
        return worldName + ";" + x + ";" + y + ";" + z + ";" + environment.name()
                + ";" + placedEpochMs + ";" + lastCollectEpochMs + ";" + tier;
    }

    public static @Nullable TrapRecord deserialize(@Nullable String raw) {
        if (raw == null || raw.isBlank()) return null;
        String[] parts = raw.split(";");
        if (parts.length < 7) return null;
        try {
            String world = parts[0].trim();
            if (world.isEmpty()) return null;
            int x = Integer.parseInt(parts[1].trim());
            int y = Integer.parseInt(parts[2].trim());
            int z = Integer.parseInt(parts[3].trim());
            FishingEnvironment env = FishingEnvironment.fromString(parts[4].trim());
            long placed = Long.parseLong(parts[5].trim());
            long lastCollect = Long.parseLong(parts[6].trim());
            int tier = parts.length >= 8 ? Integer.parseInt(parts[7].trim()) : 1;
            return new TrapRecord(world, x, y, z, env, placed, lastCollect, tier);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
