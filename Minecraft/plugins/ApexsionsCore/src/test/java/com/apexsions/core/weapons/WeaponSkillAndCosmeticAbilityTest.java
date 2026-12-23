package com.apexsions.core.weapons;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.cosmetics.CosmeticAbilityManager;
import com.apexsions.core.security.MovementSecurityListener;
import com.apexsions.core.ui.CombatHudService;
import com.apexsions.core.vfx.SkillVfxModel;
import com.apexsions.core.vfx.VfxDisplayManager;
import com.apexsions.core.vfx.VfxModel;
import org.bukkit.Material;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WeaponSkillAndCosmeticAbilityTest {

    private ApexsionsCorePlugin mockPlugin() {
        ApexsionsCorePlugin plugin = mock(ApexsionsCorePlugin.class);
        when(plugin.getName()).thenReturn("ApexsionsCore");
        when(plugin.isEnabled()).thenReturn(true);
        return plugin;
    }

    @Test
    @DisplayName("All 24 SkillVfxModel entries have unique CMDs in [6037..6060] strictly disjoint from VfxModel [6001..6036]")
    void skillVfxModelsUniqueAndDisjoint() {
        assertEquals(24, SkillVfxModel.values().length, "Expected exactly 24 V5.2 SkillVfxModel entries");

        Set<Integer> baseCmds = new HashSet<>();
        for (VfxModel m : VfxModel.values()) {
            baseCmds.add(m.getCustomModelData());
        }

        Set<Integer> skillCmds = new HashSet<>();
        for (SkillVfxModel sm : SkillVfxModel.values()) {
            int cmd = sm.getCustomModelData();
            assertTrue(cmd >= 6037 && cmd <= 6060, "SkillVfxModel CMD out of [6037..6060]: " + sm + "=" + cmd);
            assertTrue(skillCmds.add(cmd), "Duplicate SkillVfxModel CMD: " + cmd);
            assertFalse(baseCmds.contains(cmd), "SkillVfxModel collides with VfxModel CMD: " + cmd);
        }
    }

    @Test
    @DisplayName("All 59 registered weapons have explicit WeaponSkillEngine profiles and bows use ARCANE_VOLLEY")
    void allRegisteredWeaponsMappedToChoreographedSkills() {
        ApexsionsCorePlugin plugin = mockPlugin();
        VfxDisplayManager vfx = mock(VfxDisplayManager.class);
        LegendaryWeaponManager wm = new LegendaryWeaponManager(plugin, vfx);
        WeaponSkillEngine engine = new WeaponSkillEngine(plugin, vfx);

        assertEquals(59, wm.getAllWeapons().size());
        assertEquals(59, engine.getAllProfiles().size());

        for (LegendaryWeaponDef def : wm.getAllWeapons()) {
            assertTrue(engine.getAllProfiles().containsKey(def.id()),
                    "Missing WeaponSkillProfile for weapon: " + def.id());
            WeaponSkillEngine.WeaponSkillProfile profile = engine.getProfile(def.id());
            assertNotNull(profile.skill1());
            assertNotNull(profile.skill2());
            assertNotNull(profile.passive());
            if (def.material() == Material.BOW || def.material() == Material.CROSSBOW) {
                assertEquals(WeaponSkillArchetype.ARCANE_VOLLEY, profile.skill1(),
                        "Bow/Crossbow weapon must use ARCANE_VOLLEY skill1: " + def.id());
            }
        }
        assertEquals(WeaponSkillArchetype.SignaturePassive.STARMARKED_EXPLOSION, engine.getProfile("galaxy_dagger").passive());
        assertEquals(WeaponSkillArchetype.SignaturePassive.HEMORRHAGE_BLEED, engine.getProfile("samurai_katana").passive());
        assertEquals(WeaponSkillArchetype.SignaturePassive.EXECUTE_BELOW_30, engine.getProfile("oni_kanabo").passive());
    }

    @Test
    @DisplayName("Anti-one-shot PvP damage cap, Bleed stack cap, and Admin SafeZone Lobby preview guard")
    void combatCapsAndLobbyGuard() {
        assertEquals(9.0, WeaponSkillEngine.computeCappedPvpDamage(100.0, false), 1e-6);
        assertEquals(14.0, WeaponSkillEngine.computeCappedPvpDamage(100.0, true), 1e-6);
        assertEquals(6.5, WeaponSkillEngine.computeCappedPvpDamage(10.0, false), 1e-6);
        assertEquals(0.0, WeaponSkillEngine.computeCappedPvpDamage(-5.0, true), 1e-6);

        assertEquals(1, WeaponSkillEngine.advanceBleedStacks(0));
        assertEquals(5, WeaponSkillEngine.advanceBleedStacks(4));
        assertEquals(5, WeaponSkillEngine.advanceBleedStacks(5));

        assertTrue(LegendaryWeaponManager.isAdminLobbyPreviewAllowed(true, true));
        assertFalse(LegendaryWeaponManager.isAdminLobbyPreviewAllowed(true, false));
        assertFalse(LegendaryWeaponManager.isAdminLobbyPreviewAllowed(false, true));
    }

    @Test
    @DisplayName("CosmeticAbilityManager stack/cooldown/armor-piece math & MovementSecurityListener skill mobility grace")
    void cosmeticAbilityAndMobilityGrace() {
        assertEquals(1, CosmeticAbilityManager.advanceStack(0, 5));
        assertEquals(5, CosmeticAbilityManager.advanceStack(5, 5));
        assertEquals(28_000L, CosmeticAbilityManager.GAIA_BULWARK_COOLDOWN_MS);
        assertTrue(CosmeticAbilityManager.isCooldownReady(1000L, 1000L));
        assertFalse(CosmeticAbilityManager.isCooldownReady(2000L, 1999L));

        assertEquals(2, CosmeticAbilityManager.countEquippedArmorMaterials(
                Material.NETHERITE_HELMET, Material.DIAMOND_CHESTPLATE, Material.NETHERITE_SWORD, Material.AIR, null));
        assertEquals(0, CosmeticAbilityManager.countEquippedArmorMaterials((Material[]) null));
        assertEquals(0, CosmeticAbilityManager.countEquippedArmorPieces(null));

        MovementSecurityListener msl = new MovementSecurityListener(mockPlugin());
        UUID uid = UUID.randomUUID();
        assertFalse(msl.hasSkillMobilityGrace(uid));
        msl.grantSkillMobilityGrace(uid, 3000L);
        assertTrue(msl.hasSkillMobilityGrace(uid));
    }

    @Test
    @DisplayName("V6.2 Soul Knight Lance uses NETHERITE_SWORD (no throwable TRIDENT melee weapons)")
    void soulKnightLanceUsesNetheriteSword() {
        ApexsionsCorePlugin plugin = mockPlugin();
        VfxDisplayManager vfx = mock(VfxDisplayManager.class);
        LegendaryWeaponManager wm = new LegendaryWeaponManager(plugin, vfx);

        LegendaryWeaponDef lance = wm.getWeaponDef("soulknight_spear").orElseThrow();
        assertEquals(Material.NETHERITE_SWORD, lance.material());
        assertEquals(5086, lance.customModelData());
        for (LegendaryWeaponDef def : wm.getAllWeapons()) {
            assertNotEquals(Material.TRIDENT, def.material(),
                    "Registered weapon should not use throwable TRIDENT: " + def.id());
        }
    }

    @Test
    @DisplayName("V6.2 melee/air swing cooldown gates, PvP burst cap, MythicLib triggers, and HUD hints")
    void v62CombatGatesAndBridgeHelpers() {
        assertFalse(LegendaryWeaponManager.shouldTriggerMeleeCombo(0.54f));
        assertTrue(LegendaryWeaponManager.shouldTriggerMeleeCombo(0.55f));
        assertTrue(LegendaryWeaponManager.shouldTriggerMeleeCombo(1.0f));

        assertFalse(LegendaryWeaponManager.shouldTriggerAirSwingVfx(0.69f));
        assertTrue(LegendaryWeaponManager.shouldTriggerAirSwingVfx(0.70f));

        assertEquals(0.0, LegendaryWeaponManager.capPvpBurstDamage(25.0, true), 1e-6);
        assertEquals(14.0, LegendaryWeaponManager.capPvpBurstDamage(25.0, false), 1e-6);
        assertEquals(8.5, LegendaryWeaponManager.capPvpBurstDamage(8.5, false), 1e-6);
        assertEquals(0.0, LegendaryWeaponManager.capPvpBurstDamage(-3.0, false), 1e-6);

        assertTrue(MythicLibSkillVfxBridge.isActiveVisualTrigger("RIGHT_CLICK"));
        assertTrue(MythicLibSkillVfxBridge.isActiveVisualTrigger("shift_right_click"));
        assertTrue(MythicLibSkillVfxBridge.isActiveVisualTrigger("SHIFT_LEFT_CLICK"));
        assertTrue(MythicLibSkillVfxBridge.isActiveVisualTrigger("ARROW_HIT"));
        assertTrue(MythicLibSkillVfxBridge.isActiveVisualTrigger("CAST"));
        assertFalse(MythicLibSkillVfxBridge.isActiveVisualTrigger("ATTACK"));
        assertFalse(MythicLibSkillVfxBridge.isActiveVisualTrigger("LEFT_CLICK"));
        assertFalse(MythicLibSkillVfxBridge.isActiveVisualTrigger(null));

        assertTrue(MythicLibSkillVfxBridge.isUltimateTrigger("SHIFT_RIGHT_CLICK"));
        assertTrue(MythicLibSkillVfxBridge.isUltimateTrigger("shift_left_click"));
        assertFalse(MythicLibSkillVfxBridge.isUltimateTrigger("RIGHT_CLICK"));
        assertFalse(MythicLibSkillVfxBridge.isUltimateTrigger("ARROW_HIT"));

        assertEquals("[Panah · Shift+Kiri]", CombatHudService.formatTriggerHint(Material.BOW));
        assertEquals("[Panah · Shift+Kiri]", CombatHudService.formatTriggerHint(Material.CROSSBOW));
        assertEquals("[Tangkis · Shift+Kiri]", CombatHudService.formatTriggerHint(Material.SHIELD));
        assertEquals("[Kanan · Shift+Kanan · Shift+Kiri]", CombatHudService.formatTriggerHint(Material.NETHERITE_SWORD));
        assertEquals("[Kanan · Shift+Kanan · Shift+Kiri]", CombatHudService.formatTriggerHint(null));
    }
}
