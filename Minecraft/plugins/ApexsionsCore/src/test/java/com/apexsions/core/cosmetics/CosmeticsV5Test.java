package com.apexsions.core.cosmetics;

import com.apexsions.core.ApexsionsCorePlugin;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CosmeticsV5Test {

    @TempDir
    Path tempDir;

    private ApexsionsCorePlugin mockPlugin() {
        ApexsionsCorePlugin plugin = mock(ApexsionsCorePlugin.class);
        when(plugin.getName()).thenReturn("ApexsionsCore");
        when(plugin.getDataFolder()).thenReturn(tempDir.toFile());
        when(plugin.getLogger()).thenReturn(Logger.getLogger("CosmeticsV5Test"));
        when(plugin.isEnabled()).thenReturn(true);
        return plugin;
    }

    @Test
    @DisplayName("All 6 CosmeticType tabs are populated with zero duplicate IDs and conflict-free 3D CMDs [7001..7210]")
    void allCosmeticsPopulatedAndConflictFree() {
        ApexsionsCorePlugin plugin = mockPlugin();
        CosmeticsManager manager = new CosmeticsManager(plugin);

        for (CosmeticType type : CosmeticType.values()) {
            List<CosmeticItem> items = manager.getCosmeticsByType(type);
            assertFalse(items.isEmpty(), "Cosmetic tab must not be empty: " + type);
        }

        // Verify exact counts for V5.7 3D categories (26 Wings/Capes, 25 Heads, 4 Native Armor Skins)
        assertTrue(manager.getCosmeticsByType(CosmeticType.WINGS).size() >= 26, "Expected >=26 3D Wings & Capes");
        assertTrue(manager.getCosmeticsByType(CosmeticType.HEAD).size() >= 25, "Expected >=25 3D Head Cosmetics");
        assertEquals(4, manager.getCosmeticsByType(CosmeticType.ARMOR_SKIN).size(), "Expected 4 Native 1.21.4+ Armor Skins");

        Set<Integer> cmds = new HashSet<>();
        for (CosmeticItem item : manager.getAllCosmetics()) {
            if (item.getCustomModelData() > 0) {
                assertTrue(item.getCustomModelData() >= 7001 && item.getCustomModelData() <= 7210,
                        "Cosmetic CMD out of reserved range 7001..7210: " + item.getId() + "=" + item.getCustomModelData());
                assertTrue(cmds.add(item.getCustomModelData()),
                        "Duplicate Cosmetic CMD detected: " + item.getCustomModelData());
            }
            if (item.getType() == CosmeticType.ARMOR_SKIN) {
                assertNotNull(item.getEquipmentAssetId(), "Armor skin must define native equipment assetId: " + item.getId());
                assertFalse(item.getEquipmentAssetId().isBlank());
            }
        }
    }

    @Test
    @DisplayName("Explicit persistent unlock grants cosmetic access and survives reload from cosmetics-state.yml")
    void persistentUnlockPersistsAcrossReload() {
        ApexsionsCorePlugin plugin = mockPlugin();
        CosmeticsManager manager = new CosmeticsManager(plugin);

        UUID uuid = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.isOp()).thenReturn(false);
        when(player.hasPermission(anyString())).thenReturn(false);

        CosmeticItem wings = manager.getCosmetic("wings_crimson_demon").orElseThrow();
        assertFalse(manager.isCosmeticUnlocked(player, wings), "VIP wings must be locked initially");

        manager.unlockCosmetic(uuid, "wings_crimson_demon");
        manager.saveSync();
        assertTrue(manager.isCosmeticUnlocked(player, wings), "Unlocked cosmetic must be accessible immediately");

        // Reload fresh manager from same tempDir
        CosmeticsManager reloaded = new CosmeticsManager(plugin);
        assertTrue(reloaded.isCosmeticUnlocked(player, reloaded.getCosmetic("wings_crimson_demon").orElseThrow()),
                "Persistent unlock must survive restart reload");
    }

    @Test
    @DisplayName("CosmeticDisplayManager.isArmorMaterial accepts only valid armor pieces and rejects weapons/tools")
    void armorMaterialGuardStrict() {
        assertTrue(CosmeticDisplayManager.isArmorMaterial(Material.NETHERITE_HELMET));
        assertTrue(CosmeticDisplayManager.isArmorMaterial(Material.DIAMOND_CHESTPLATE));
        assertTrue(CosmeticDisplayManager.isArmorMaterial(Material.IRON_LEGGINGS));
        assertTrue(CosmeticDisplayManager.isArmorMaterial(Material.GOLDEN_BOOTS));

        assertFalse(CosmeticDisplayManager.isArmorMaterial(Material.NETHERITE_SWORD));
        assertFalse(CosmeticDisplayManager.isArmorMaterial(Material.ELYTRA));
        assertFalse(CosmeticDisplayManager.isArmorMaterial(Material.PAPER));
    }

    @Test
    @DisplayName("CosmeticDisplayManager.stop() cleans up synchronously with zero scheduled tasks on disable")
    void displayManagerShutdownSafe() {
        ApexsionsCorePlugin plugin = mockPlugin();
        when(plugin.isEnabled()).thenReturn(false);
        CosmeticDisplayManager dm = new CosmeticDisplayManager(plugin);
        assertDoesNotThrow(dm::stop);
    }

    @Test
    @DisplayName("V5.2 Bespoke 32x32 GUI Icons (7151..7184) & Mystic Bunny Hood rename preserve legacy IDs")
    void v52BespokeIconsAndRenamePreserved() {
        ApexsionsCorePlugin plugin = mockPlugin();
        CosmeticsManager manager = new CosmeticsManager(plugin);

        // Mystic Bunny Hood keeps ID head_mystic_eye for saved player profiles
        CosmeticItem bunny = manager.getCosmetic("head_mystic_eye").orElseThrow();
        assertTrue(bunny.getDisplayName().contains("Mystic Bunny Hood"), "Expected renamed Mystic Bunny Hood");

        // All 4 Armor Skins, 5 Legacy Auras, 5 Trails, 4 Kill FX now use Material.PAPER + bespoke CMDs
        assertEquals(7151, manager.getCosmetic("armor_envy_knight").orElseThrow().getCustomModelData());
        assertEquals(7152, manager.getCosmetic("armor_vel_crimson").orElseThrow().getCustomModelData());
        assertEquals(7153, manager.getCosmetic("armor_sloth_evo").orElseThrow().getCustomModelData());
        CosmeticItem earthArmor = manager.getCosmetic("armor_the_earth").orElseThrow();
        assertEquals(7154, earthArmor.getCustomModelData());
        assertEquals("the_earth", earthArmor.getEquipmentAssetId());

        // V5.3 Expansion Wings/Backs (7022..7024) & Heads (7116..7119)
        assertEquals(7022, manager.getCosmetic("wings_the_earth").orElseThrow().getCustomModelData());
        assertEquals(7023, manager.getCosmetic("wings_kitsune_tails").orElseThrow().getCustomModelData());
        assertEquals(7024, manager.getCosmetic("wings_samurai_banner").orElseThrow().getCustomModelData());
        assertEquals(7116, manager.getCosmetic("head_earth_crown").orElseThrow().getCustomModelData());
        assertEquals(7117, manager.getCosmetic("head_samurai_kabuto").orElseThrow().getCustomModelData());
        assertEquals(7118, manager.getCosmetic("head_kitsune_mask").orElseThrow().getCustomModelData());
        assertEquals(7119, manager.getCosmetic("head_oni_horns").orElseThrow().getCustomModelData());
        assertEquals(7161, manager.getCosmetic("zenith_halo").orElseThrow().getCustomModelData());
        assertEquals(7165, manager.getCosmetic("celestial_halo").orElseThrow().getCustomModelData());
        assertEquals(7171, manager.getCosmetic("flame_step").orElseThrow().getCustomModelData());
        assertEquals(7175, manager.getCosmetic("gold_step").orElseThrow().getCustomModelData());
        assertEquals(7181, manager.getCosmetic("lightning_kill").orElseThrow().getCustomModelData());
        assertEquals(7184, manager.getCosmetic("void_skull_kill").orElseThrow().getCustomModelData());

        for (CosmeticItem item : manager.getAllCosmetics()) {
            assertEquals(Material.PAPER, item.getIcon(), "Every V5.2 cosmetic icon must use bespoke PAPER CMD: " + item.getId());
            assertTrue(item.getCustomModelData() >= 7001 && item.getCustomModelData() <= 7210,
                    "Every cosmetic CMD must be inside [7001..7210]: " + item.getId());
        }
    }

    @Test
    @DisplayName("V5.2 CosmeticDisplayManager head/wing Y-offsets & Bedrock GUI fallback materials")
    void v52OffsetsAndBedrockFallbackIcons() {
        assertEquals(1.55, CosmeticDisplayManager.computeHeadYOffset(false), 1e-6);
        assertEquals(1.25, CosmeticDisplayManager.computeHeadYOffset(true), 1e-6);
        assertEquals(1.42, CosmeticDisplayManager.computeWingYOffset(false), 1e-6);
        assertEquals(1.15, CosmeticDisplayManager.computeWingYOffset(true), 1e-6);

        ApexsionsCorePlugin plugin = mockPlugin();
        CosmeticsManager manager = new CosmeticsManager(plugin);
        for (CosmeticItem item : manager.getAllCosmetics()) {
            Material fb = com.apexsions.core.cosmetics.gui.CosmeticsMainGUI.resolveBedrockFallbackMaterial(item);
            assertNotNull(fb, "Bedrock fallback material must not be null for " + item.getId());
            assertNotEquals(Material.PAPER, fb, "Bedrock fallback must never show blank PAPER for " + item.getId());
        }
    }

    @Test
    @DisplayName("PacketEvents 0ms mounted Y-translations, passenger merge, calibrated scales, and Vulcan deferral")
    void packetEventsMountCalibrationAndVulcanDeferral() {
        assertEquals(-0.38f, CosmeticDisplayManager.computeMountedYTranslation(true, 0.0f), 1e-4f);
        assertEquals(-0.25f, CosmeticDisplayManager.computeMountedYTranslation(false, 0.0f), 1e-4f);
        assertArrayEquals(new int[]{10, 20, 30},
                CosmeticDisplayManager.mergePassengerIds(new int[]{10, 20}, new int[]{20, 30}));
        assertArrayEquals(new int[]{99},
                CosmeticDisplayManager.mergePassengerIds(null, new int[]{99}));

        ApexsionsCorePlugin plugin = mockPlugin();
        CosmeticsManager manager = new CosmeticsManager(plugin);
        for (CosmeticItem item : manager.getAllCosmetics()) {
            if (item.getType() == CosmeticType.WINGS || item.getType() == CosmeticType.HEAD) {
                CosmeticDisplayManager.CosmeticCalibration cal = CosmeticDisplayManager.getCalibration(item);
                assertTrue(cal.scale() >= 0.65f && cal.scale() <= 0.90f,
                        "Calibrated scale out of safe visual bounds [0.65..0.90] for " + item.getId() + "=" + cal.scale());
            }
        }

        // Giant previously-oversized items specifically scaled down
        assertTrue(CosmeticDisplayManager.getCalibration(manager.getCosmetic("wings_lucifer_night").orElseThrow()).scale() <= 0.72f);
        assertTrue(CosmeticDisplayManager.getCalibration(manager.getCosmetic("wings_the_earth").orElseThrow()).scale() <= 0.72f);
        assertTrue(CosmeticDisplayManager.getCalibration(manager.getCosmetic("head_celestial_veil").orElseThrow()).scale() <= 0.78f);

        // External Vulcan anti-cheat deferral
        assertTrue(com.apexsions.core.security.MovementSecurityListener.shouldDeferToExternalAntiCheat(true));
        assertFalse(com.apexsions.core.security.MovementSecurityListener.shouldDeferToExternalAntiCheat(false));
    }

    @Test
    @DisplayName("Opsi 3 fallback avoids double-sneak drop & compensates HMCCosmetics wing origin; Bedrock strips cosmetic PAPER")
    void mountedSneakingTranslationDropsSmoothly() {
        float wingStand = CosmeticDisplayManager.computeMountedYTranslation(true, 0.0f, false);
        float wingSneak = CosmeticDisplayManager.computeMountedYTranslation(true, 0.0f, true);
        float headStand = CosmeticDisplayManager.computeMountedYTranslation(false, 0.0f, false);
        float headSneak = CosmeticDisplayManager.computeMountedYTranslation(false, 0.0f, true);

        // Compensates +1.82f above HMCCosmetics ArmorStand HEAD origin and never double-drops on sneak
        assertEquals(1.44f, wingStand, 1e-4f);
        assertEquals(1.44f, wingSneak, 1e-4f);
        assertEquals(-0.25f, headStand, 1e-4f);
        assertEquals(-0.25f, headSneak, 1e-4f);

        // Bedrock zero-paper filter guards PAPER CMD 7000..7299 only
        assertTrue(PacketEventsPassengerBridge.isJavaOnlyCosmeticPaper(Material.PAPER, 7001));
        assertTrue(PacketEventsPassengerBridge.isJavaOnlyCosmeticPaper(Material.PAPER, 7123));
        assertFalse(PacketEventsPassengerBridge.isJavaOnlyCosmeticPaper(Material.PAPER, 9901));
        assertFalse(PacketEventsPassengerBridge.isJavaOnlyCosmeticPaper(Material.NETHERITE_SWORD, 7001));

        // HMCCosmetics ID mapping helpers + non-enum CosmeticSlot resolution
        assertEquals("wings_shadow_dragon", HMCCosmeticsBridge.toHmcWingId("WINGS_SHADOW_DRAGON"));
        assertEquals("head_phantom_king_crown", HMCCosmeticsBridge.toHmcHeadId("head_phantom_king_crown"));
        assertEquals("armor_envy_knight_chestplate", HMCCosmeticsBridge.toHmcArmorPieceId("envy_knight", org.bukkit.inventory.EquipmentSlot.CHEST));
        assertEquals("armor_the_earth_boots", HMCCosmeticsBridge.toHmcArmorPieceId("the_earth", org.bukkit.inventory.EquipmentSlot.FEET));
        assertNull(HMCCosmeticsBridge.toHmcArmorPieceId("envy_knight", org.bukkit.inventory.EquipmentSlot.HAND));
        assertEquals("BACKPACK", HMCCosmeticsBridge.resolveSlot(FakeNonEnumSlot.class, "BACKPACK"));
        assertEquals("HELMET", HMCCosmeticsBridge.resolveSlot(FakeNonEnumSlot.class, "helmet"));
        assertNull(HMCCosmeticsBridge.resolveSlot(FakeNonEnumSlot.class, "NONEXISTENT"));
    }

    public static final class FakeNonEnumSlot {
        public static final String BACKPACK = "BACKPACK";
        public static final String HELMET = "HELMET";
    }
}
