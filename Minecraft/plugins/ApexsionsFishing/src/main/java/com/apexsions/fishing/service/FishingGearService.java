package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.FishingEnvironment;
import com.apexsions.fishing.model.FishingLootItem;
import com.apexsions.fishing.model.FishingSkill;
import com.apexsions.fishing.model.FishingZone;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * CustomFishing-inspired Fishfinder Radar (CMD 2201, native Notice Dialog)
 * and 4-piece Angler Armor Set (/fish gear).
 */
public class FishingGearService {

    public static final String FISHFINDER_ID = "fishfinder";
    public static final int FISHFINDER_CMD = 2201;
    public static final long FISHFINDER_PRICE_RUPIAH = 35_000L;
    public static final long FISHFINDER_PRICE_ENTROPY = 400L;
    private static final long RADAR_COOLDOWN_MS = 2_000L;
    private static final Color ANGLER_DYE = Color.fromRGB(14, 116, 144);

    public enum AnglerPiece {
        HAT("angler_hat", "<#38bdf8><bold>Topi Nelayan Aether</bold></#38bdf8>", Material.LEATHER_HELMET, EquipmentSlot.HEAD, 20_000L, 250L),
        VEST("angler_vest", "<#38bdf8><bold>Rompi Nelayan Aether</bold></#38bdf8>", Material.LEATHER_CHESTPLATE, EquipmentSlot.CHEST, 28_000L, 350L),
        PANTS("angler_pants", "<#38bdf8><bold>Celana Nelayan Aether</bold></#38bdf8>", Material.LEATHER_LEGGINGS, EquipmentSlot.LEGS, 24_000L, 300L),
        BOOTS("angler_boots", "<#38bdf8><bold>Sepatu Nelayan Aether</bold></#38bdf8>", Material.LEATHER_BOOTS, EquipmentSlot.FEET, 18_000L, 220L);

        private final String id;
        private final String displayName;
        private final Material material;
        private final EquipmentSlot slot;
        private final long priceRupiah;
        private final long priceEntropy;

        AnglerPiece(String id, String displayName, Material material, EquipmentSlot slot, long priceRupiah, long priceEntropy) {
            this.id = id;
            this.displayName = displayName;
            this.material = material;
            this.slot = slot;
            this.priceRupiah = priceRupiah;
            this.priceEntropy = priceEntropy;
        }

        public @NotNull String getId() { return id; }
        public @NotNull String getDisplayName() { return displayName; }
        public @NotNull Material getMaterial() { return material; }
        public @NotNull EquipmentSlot getSlot() { return slot; }
        public long getPriceRupiah() { return priceRupiah; }
        public long getPriceEntropy() { return priceEntropy; }

        public static @Nullable AnglerPiece fromId(@Nullable String raw) {
            if (raw == null || raw.isBlank()) return null;
            String k = raw.trim().toLowerCase(Locale.ROOT);
            for (AnglerPiece p : values()) {
                if (p.id.equals(k) || p.name().equalsIgnoreCase(k)) return p;
            }
            return null;
        }
    }

    public record AnglerSetBonus(int pieces, double luckBonus, double weightBonus, double entropyBonus, double xpBonus) {}

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    public final NamespacedKey keyGearId;
    private final Map<UUID, Long> lastRadarEpochMs = new ConcurrentHashMap<>();

    public FishingGearService(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
        this.keyGearId = new NamespacedKey(plugin, "fishing_gear_id");
    }

    public static @NotNull AnglerSetBonus computeSetBonus(int equippedPieces) {
        int p = Math.max(0, Math.min(4, equippedPieces));
        return switch (p) {
            case 2 -> new AnglerSetBonus(2, 0.08, 0.05, 0.0, 0.0);
            case 3 -> new AnglerSetBonus(3, 0.15, 0.10, 0.10, 0.0);
            case 4 -> new AnglerSetBonus(4, 0.25, 0.18, 0.20, 0.15);
            default -> new AnglerSetBonus(p, 0.0, 0.0, 0.0, 0.0);
        };
    }

    public static @NotNull List<String> buildRadarSummaryLines(@NotNull String biomeName,
                                                               @NotNull FishingEnvironment environment,
                                                               @Nullable String zoneName,
                                                               @Nullable String spotLabel,
                                                               boolean totemActive,
                                                               boolean surgeActive,
                                                               int anglerPieces,
                                                               int totalSkillLevels,
                                                               @NotNull List<String> primeDisplayNames) {
        AnglerSetBonus set = computeSetBonus(anglerPieces);
        List<String> lines = new ArrayList<>();
        lines.add("<gray>Bioma:</gray> <aqua>" + biomeName + "</aqua> <dark_gray>·</dark_gray> <gray>Perairan:</gray> <" + environment.getAccentHex() + ">" + environment.getDisplayName() + "</" + environment.getAccentHex() + ">");
        lines.add("<gray>Zona Aktif:</gray> " + (zoneName != null ? zoneName : "<dark_gray>Perairan Umum</dark_gray>"));
        lines.add("<gray>Spot Chum:</gray> " + (spotLabel != null ? spotLabel : "<dark_gray>Tidak ada di sekitar</dark_gray>"));
        lines.add("<gray>Aura Totem:</gray> " + (totemActive ? "<green><bold>AKTIF</bold></green>" : "<dark_gray>Tidak aktif</dark_gray>")
                + " <dark_gray>|</dark_gray> <gray>Surge:</gray> " + (surgeActive ? "<aqua><bold>AKTIF</bold></aqua>" : "<dark_gray>Off</dark_gray>"));
        lines.add("<gray>Set Angler:</gray> <gold>" + set.pieces() + "/4 pcs</gold> <dark_gray>(+" + Math.round(set.luckBonus() * 100) + "% Luck, +" + Math.round(set.weightBonus() * 100) + "% Bobot)</dark_gray>");
        lines.add("<gray>Skill Entropy:</gray> <light_purple>" + totalSkillLevels + "/" + (FishingSkill.values().length * FishingSkill.MAX_LEVEL) + " lv</light_purple>");
        lines.add("<gray>Primadona 1.5x:</gray> " + (primeDisplayNames.isEmpty() ? "<dark_gray>-</dark_gray>" : String.join("<gray>, </gray>", primeDisplayNames)));
        return lines;
    }

    public @Nullable String identifyGearId(@Nullable ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        return meta.getPersistentDataContainer().get(keyGearId, PersistentDataType.STRING);
    }

    public @NotNull ItemStack createFishfinderItem() {
        ItemStack stack = new ItemStack(Material.COMPASS);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i><#38bdf8><bold>Fishfinder Radar</bold></#38bdf8>"));
            meta.setCustomModelData(FISHFINDER_CMD);
            meta.getPersistentDataContainer().set(keyGearId, PersistentDataType.STRING, FISHFINDER_ID);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            meta.lore(List.of(
                    mm.deserialize("<!i><gray>Klik kanan untuk memindai bioma,</gray>"),
                    mm.deserialize("<!i><gray>Spot Chum, Totem, Surge & Primadona 1.5x!</gray>"),
                    mm.deserialize("<!i>"),
                    mm.deserialize("<!i><yellow>▸ Klik kanan saat dipegang</yellow>")
            ));
            stack.setItemMeta(meta);
        }
        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                ApexsionsCoreProvider.get().applyTooltipStyle(stack, "royal");
            }
        } catch (Throwable ignored) {}
        return stack;
    }

    public @NotNull ItemStack createAnglerArmorItem(@NotNull AnglerPiece piece) {
        ItemStack stack = new ItemStack(piece.getMaterial());
        ItemMeta rawMeta = stack.getItemMeta();
        if (rawMeta instanceof LeatherArmorMeta meta) {
            meta.setColor(ANGLER_DYE);
            meta.setUnbreakable(true);
            meta.displayName(mm.deserialize("<!i>" + piece.getDisplayName()));
            meta.getPersistentDataContainer().set(keyGearId, PersistentDataType.STRING, piece.getId());
            meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_DYE, ItemFlag.HIDE_ATTRIBUTES);
            meta.lore(List.of(
                    mm.deserialize("<!i><gray>Bagian dari <aqua>Set Armor Nelayan Aether</aqua></gray>"),
                    mm.deserialize("<!i>"),
                    mm.deserialize("<!i><aqua>2 pcs:</aqua> <gray>+8% Luck, +5% Bobot</gray>"),
                    mm.deserialize("<!i><aqua>3 pcs:</aqua> <gray>+15% Luck, +10% Bobot, +10% Entropy</gray>"),
                    mm.deserialize("<!i><gold>4 pcs:</gold> <gray>+25% Luck, +18% Bobot, +20% Entropy, +15% XP</gray>")
            ));
            stack.setItemMeta(meta);
        }
        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                ApexsionsCoreProvider.get().applyTooltipStyle(stack, "arcane");
            }
        } catch (Throwable ignored) {}
        return stack;
    }

    public int countEquippedAnglerPieces(@Nullable Player player) {
        if (player == null || player.getInventory() == null) return 0;
        int count = 0;
        ItemStack[] armor = player.getInventory().getArmorContents();
        if (armor == null) return 0;
        for (ItemStack piece : armor) {
            String gid = identifyGearId(piece);
            if (gid != null && gid.startsWith("angler_")) {
                count++;
            }
        }
        return count;
    }

    public @NotNull AnglerSetBonus getPlayerSetBonus(@Nullable Player player) {
        return computeSetBonus(countEquippedAnglerPieces(player));
    }

    public void openFishfinderRadar(@NotNull Player player) {
        long now = System.currentTimeMillis();
        long prev = lastRadarEpochMs.getOrDefault(player.getUniqueId(), 0L);
        if (now - prev < RADAR_COOLDOWN_MS) {
            return;
        }
        lastRadarEpochMs.put(player.getUniqueId(), now);

        Location loc = player.getLocation();
        String biomeName = "PLAINS";
        if (loc.getWorld() != null) {
            try {
                biomeName = loc.getBlock().getBiome().getKey().getKey().toUpperCase(Locale.ROOT).replace('_', ' ');
            } catch (Throwable ignored) {}
        }

        FishingEnvironment env = FishingEnvironment.WATER;
        if (loc.getWorld() != null) {
            String wName = loc.getWorld().getName().toLowerCase(Locale.ROOT);
            if (wName.contains("nether")) env = FishingEnvironment.LAVA;
            else if (wName.contains("end")) env = FishingEnvironment.VOID;
        }

        FishingZone zone = plugin.getZoneManager() != null ? plugin.getZoneManager().getZoneAt(loc) : null;
        FishingSpotService.ActiveSpot spot = plugin.getSpotService() != null ? plugin.getSpotService().getActiveSpotAt(loc) : null;
        FishingTotemService.TotemAura totem = plugin.getTotemService() != null
                ? plugin.getTotemService().getTotemBonusAt(loc)
                : FishingTotemService.TotemAura.NONE;
        boolean surgeOn = plugin.getSurgeService() != null && plugin.getSurgeService().isActive();
        int anglerPcs = countEquippedAnglerPieces(player);
        int totalSkills = plugin.getVaultStorage().getStats(player.getUniqueId()).getTotalSkillLevels();

        List<String> primeNames = new ArrayList<>();
        if (plugin.getPrimeFishDeliveryService() != null) {
            for (String pid : plugin.getPrimeFishDeliveryService().getPrimeFishIds()) {
                FishingLootItem info = plugin.getLootGenerator().getFishById(pid);
                if (info != null) primeNames.add(info.getDisplayName());
            }
        }

        List<String> lines = buildRadarSummaryLines(
                biomeName,
                env,
                zone != null ? zone.getDisplayName() : null,
                spot != null ? spot.type.getDisplayName() + " <gray>(" + spot.remainingCharges + " sisa)</gray>" : null,
                totem.isActive(),
                surgeOn,
                anglerPcs,
                totalSkills,
                primeNames
        );

        player.playSound(loc, Sound.BLOCK_BEACON_AMBIENT, 0.7f, 1.45f);
        Runnable chatFallback = () -> {
            player.sendMessage(plugin.prefixedMessage("<#38bdf8><bold>Fishfinder Radar</bold></#38bdf8>"));
            for (String line : lines) {
                player.sendMessage(mm.deserialize("  " + line));
            }
        };

        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                ApexsionsCoreProvider.get().showNoticeDialog(
                        player,
                        "<#38bdf8><bold>Fishfinder Radar</bold></#38bdf8>",
                        lines,
                        createFishfinderItem(),
                        "<green>Tutup</green>",
                        chatFallback
                );
                return;
            }
        } catch (Throwable ignored) {}
        chatFallback.run();
    }
}
