package com.apexsions.core.weapons;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.cosmetics.CosmeticSetPreset;
import com.apexsions.core.cosmetics.CosmeticsManager;
import com.apexsions.core.ui.CombatHudService;
import com.apexsions.core.vfx.AnimatedVfxSet;
import com.apexsions.core.vfx.VfxDisplayManager;
import org.bukkit.Material;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BrutalLegendsV64CombatAndSetsTest {

    @TempDir
    Path tempDir;

    private ApexsionsCorePlugin mockPlugin() {
        ApexsionsCorePlugin plugin = mock(ApexsionsCorePlugin.class);
        when(plugin.getName()).thenReturn("ApexsionsCore");
        when(plugin.isEnabled()).thenReturn(true);
        when(plugin.getDataFolder()).thenReturn(tempDir.toFile());
        return plugin;
    }

    @Test
    @DisplayName("AnimatedVfxSet exposes unique non-overlapping CMDs in [6101..6357] for all 7 elements")
    void animatedVfxSetContractsValid() {
        Set<Integer> used = new HashSet<>();
        for (WeaponElement el : WeaponElement.values()) {
            int[] slashes = AnimatedVfxSet.slashFrames(el);
            assertEquals(7, slashes.length);
            for (int c : slashes) {
                assertTrue(c >= 6101 && c <= 6149, "Slash CMD out of range: " + c);
                assertTrue(used.add(c), "Duplicate slash CMD: " + c);
            }

            int[] whirl = AnimatedVfxSet.whirlwindFrames(el);
            assertEquals(5, whirl.length);
            for (int c : whirl) {
                assertTrue(c >= 6151 && c <= 6185, "Whirlwind CMD out of range: " + c);
                assertTrue(used.add(c), "Duplicate whirlwind CMD: " + c);
            }

            int[] pierce = AnimatedVfxSet.pierceFrames(el);
            assertEquals(6, pierce.length);
            for (int c : pierce) {
                assertTrue(c >= 6191 && c <= 6232, "Pierce CMD out of range: " + c);
                assertTrue(used.add(c), "Duplicate pierce CMD: " + c);
            }

            int[] charge = AnimatedVfxSet.chargeFrames(el);
            assertEquals(5, charge.length);
            for (int c : charge) {
                assertTrue(c >= 6241 && c <= 6275, "Charge CMD out of range: " + c);
                assertTrue(used.add(c), "Duplicate charge CMD: " + c);
            }

            int beam = AnimatedVfxSet.animeCutBeamCmd(el);
            assertTrue(beam >= 6351 && beam <= 6357, "Beam CMD out of range: " + beam);
            assertTrue(used.add(beam), "Duplicate beam CMD: " + beam);

            assertEquals(4, AnimatedVfxSet.judgementSwordFrames(el).length);
            assertEquals(3, AnimatedVfxSet.groundRuneFrames(el).length);
            int wave = AnimatedVfxSet.tidalWaveCmd(el);
            assertTrue(wave >= 6341 && wave <= 6343);
        }
        assertEquals(4, AnimatedVfxSet.shieldBarrierFrames().length);
        assertEquals(5, AnimatedVfxSet.chainHookFrames().length);
    }

    @Test
    @DisplayName("MythicLibSkillVfxBridge resolves 5-input SkillTier correctly for melee vs ranged/shield")
    void resolveSkillTierMapsTriggersProperly() {
        assertEquals(WeaponSkillEngine.SkillTier.PRIMARY,
                MythicLibSkillVfxBridge.resolveSkillTier("RIGHT_CLICK", Material.NETHERITE_SWORD));
        assertEquals(WeaponSkillEngine.SkillTier.PRIMARY,
                MythicLibSkillVfxBridge.resolveSkillTier("ARROW_HIT", Material.BOW));
        assertEquals(WeaponSkillEngine.SkillTier.PRIMARY,
                MythicLibSkillVfxBridge.resolveSkillTier("CAST", Material.NETHERITE_SWORD));
        assertEquals(WeaponSkillEngine.SkillTier.SECONDARY,
                MythicLibSkillVfxBridge.resolveSkillTier("SHIFT_RIGHT_CLICK", Material.NETHERITE_SWORD));
        assertEquals(WeaponSkillEngine.SkillTier.FORBIDDEN_ART,
                MythicLibSkillVfxBridge.resolveSkillTier("SHIFT_LEFT_CLICK", Material.NETHERITE_SWORD));
        assertEquals(WeaponSkillEngine.SkillTier.SECONDARY,
                MythicLibSkillVfxBridge.resolveSkillTier("SHIFT_LEFT_CLICK", Material.BOW));
        assertEquals(WeaponSkillEngine.SkillTier.SECONDARY,
                MythicLibSkillVfxBridge.resolveSkillTier("SHIFT_LEFT_CLICK", Material.CROSSBOW));
        assertEquals(WeaponSkillEngine.SkillTier.SECONDARY,
                MythicLibSkillVfxBridge.resolveSkillTier("SHIFT_LEFT_CLICK", Material.SHIELD));
        assertNull(MythicLibSkillVfxBridge.resolveSkillTier("ATTACK", Material.NETHERITE_SWORD));
    }

    @Test
    @DisplayName("V6.4 adds 6 Brutal Legends originals, 3-stage Sin of Pride evolution, and Forbidden Art PvP cap")
    void v64WeaponsEvolutionAndCaps() {
        ApexsionsCorePlugin plugin = mockPlugin();
        VfxDisplayManager vfx = mock(VfxDisplayManager.class);
        LegendaryWeaponManager wm = new LegendaryWeaponManager(plugin, vfx);
        WeaponSkillEngine engine = new WeaponSkillEngine(plugin, vfx);

        assertEquals(59, wm.getAllWeapons().size());
        assertEquals(59, engine.getAllProfiles().size());

        LegendaryWeaponDef s1 = wm.getWeaponDef("sin_of_pride_s1").orElseThrow();
        LegendaryWeaponDef s2 = wm.getWeaponDef("sin_of_pride_s2").orElseThrow();
        LegendaryWeaponDef s3 = wm.getWeaponDef("sin_of_pride_s3").orElseThrow();
        assertEquals("sin_of_pride_s2", s1.evolvesToId());
        assertEquals("sin_of_pride_s3", s2.evolvesToId());
        assertFalse(s3.canEvolve());
        assertFalse(LegendaryWeaponManager.isEvolutionEligible(s1, 34, 150, false));
        assertTrue(LegendaryWeaponManager.isEvolutionEligible(s1, 35, 150, false));
        assertTrue(LegendaryWeaponManager.isEvolutionEligible(s2, 55, 350, false));

        for (String id : Set.of(
                "celestial_scythe_antares", "darkness_blood_sword",
                "sin_of_pride_s1", "sin_of_pride_s2", "sin_of_pride_s3", "maji_radiant_blade")) {
            assertTrue(LegendaryWeaponManager.resolveMmoItemsTarget(id).isPresent(), "Missing MMOItems map: " + id);
            assertNotEquals(WeaponSkillArchetype.ForbiddenArt.NONE, engine.getProfile(id).forbiddenArt(),
                    "Expected ForbiddenArt on V6.4 weapon: " + id);
        }

        assertEquals(16.0, WeaponSkillEngine.computeCappedPvpForbiddenDamage(100.0), 1e-6);
        assertEquals(0.0, WeaponSkillEngine.computeCappedPvpForbiddenDamage(-4.0), 1e-6);
        assertEquals("[Kanan · Shift+Kanan · Shift+Kiri]", CombatHudService.formatTriggerHint(Material.NETHERITE_SWORD));
    }

    @Test
    @DisplayName("All 4 new V6.4 cosmetics and every piece inside all 8 CosmeticSetPresets exist in CosmeticsManager")
    void v64CosmeticsAndSetPresetsValid() {
        CosmeticsManager cm = new CosmeticsManager(mockPlugin());
        assertEquals(7027, cm.getCosmetic("wings_zero_brutal").orElseThrow().getCustomModelData());
        assertEquals(7028, cm.getCosmetic("wings_seraphim_brutal").orElseThrow().getCustomModelData());
        assertEquals(7029, cm.getCosmetic("wings_maji_radiant").orElseThrow().getCustomModelData());
        assertEquals(7124, cm.getCosmetic("head_maji_radiant_halo").orElseThrow().getCustomModelData());

        assertEquals(8, CosmeticSetPreset.getAllPresets().size());
        Set<String> presetIds = new HashSet<>();
        for (CosmeticSetPreset preset : CosmeticSetPreset.getAllPresets()) {
            assertTrue(presetIds.add(preset.id()), "Duplicate preset ID: " + preset.id());
            assertFalse(preset.allPieceIds().isEmpty());
            for (String pieceId : preset.allPieceIds()) {
                assertTrue(cm.getCosmetic(pieceId).isPresent(),
                        "Preset " + preset.id() + " references unknown cosmetic: " + pieceId);
            }
        }
    }
}
