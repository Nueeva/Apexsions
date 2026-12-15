package com.apexsions.core.cosmetics;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.cosmetics.condition.UnlockCondition;
import com.apexsions.core.player.PlayerData;
import com.apexsions.core.vfx.VfxModel;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

/**
 * Model representing a 3D wearable (Wings, Crown/Halo, Armor Skin) or Particle/Pixel VFX cosmetic in Apexsions.
 */
public class CosmeticItem {

    private final String id;
    private final CosmeticType type;
    private final String displayName;
    private final String description;
    private final Material icon;
    private final int customModelData;
    private final Particle particle;
    private final VfxModel vfxModel;
    private final String equipmentAssetId;
    private final UnlockCondition condition;
    private final int intervalTicks;

    /** Legacy particle-only constructor (100% backward compatible). */
    public CosmeticItem(String id, CosmeticType type, String displayName, String description, Material icon, Particle particle, UnlockCondition condition, int intervalTicks) {
        this(id, type, displayName, description, icon, 0, particle, null, null, condition, intervalTicks);
    }

    /** Full V5 3D / Animated Pixel VFX / Native Armor Skin constructor. */
    public CosmeticItem(String id, CosmeticType type, String displayName, String description,
                        Material icon, int customModelData, Particle particle,
                        VfxModel vfxModel, String equipmentAssetId,
                        UnlockCondition condition, int intervalTicks) {
        this.id = id;
        this.type = type;
        this.displayName = displayName;
        this.description = description;
        this.icon = icon;
        this.customModelData = customModelData;
        this.particle = particle;
        this.vfxModel = vfxModel;
        this.equipmentAssetId = equipmentAssetId;
        this.condition = condition;
        this.intervalTicks = Math.max(1, intervalTicks);
    }

    public String getId() { return id; }
    public CosmeticType getType() { return type; }
    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }
    public Material getIcon() { return icon; }
    public int getCustomModelData() { return customModelData; }
    public Particle getParticle() { return particle; }
    public VfxModel getVfxModel() { return vfxModel; }
    public String getEquipmentAssetId() { return equipmentAssetId; }
    public UnlockCondition getCondition() { return condition; }
    public int getIntervalTicks() { return intervalTicks; }

    public boolean isUnlocked(Player player, PlayerData data, ApexsionsCorePlugin plugin) {
        if (player != null && player.hasPermission("apexsions.cosmetic." + id.toLowerCase())) {
            return true;
        }
        if (data != null && data.hasUnlockedCosmetic(id)) {
            return true;
        }
        return condition != null && condition.isMet(player, data, plugin);
    }
}
