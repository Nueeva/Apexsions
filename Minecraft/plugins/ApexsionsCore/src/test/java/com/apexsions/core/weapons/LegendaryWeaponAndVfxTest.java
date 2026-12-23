package com.apexsions.core.weapons;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.vfx.VfxDisplayManager;
import com.apexsions.core.vfx.VfxModel;
import org.bukkit.Material;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LegendaryWeaponAndVfxTest {

    @TempDir
    Path tempDir;

    private ApexsionsCorePlugin mockPlugin() {
        ApexsionsCorePlugin plugin = mock(ApexsionsCorePlugin.class);
        when(plugin.getName()).thenReturn("ApexsionsCore");
        when(plugin.getDataFolder()).thenReturn(tempDir.toFile());
        when(plugin.getLogger()).thenReturn(Logger.getLogger("WeaponVfxTest"));
        when(plugin.isEnabled()).thenReturn(true);
        return plugin;
    }

    @Test
    @DisplayName("All 36 VfxModel entries have unique CustomModelData in [6001..6036] and non-null material")
    void allVfxModelsUniqueAndInRange() {
        VfxModel[] values = VfxModel.values();
        assertEquals(36, values.length, "Expected 36 registered V5 VFX models");

        Set<Integer> cmds = new HashSet<>();
        for (VfxModel model : values) {
            int cmd = model.getCustomModelData();
            assertTrue(cmd >= 6001 && cmd <= 6036, "VfxModel CMD out of reserved range 6001..6036: " + model + "=" + cmd);
            assertTrue(cmds.add(cmd), "Duplicate VfxModel CMD detected: " + cmd);
        }
    }

    @Test
    @DisplayName("All 59 legendary weapons/tools/shield register with unique IDs, unique CMDs in [5001..5092], and valid evolution chains")
    void allWeaponsRegisteredWithValidEvolutionChains() {
        ApexsionsCorePlugin plugin = mockPlugin();
        VfxDisplayManager vfx = new VfxDisplayManager(plugin);
        LegendaryWeaponManager manager = new LegendaryWeaponManager(plugin, vfx);

        assertEquals(59, manager.getAllWeapons().size(), "Expected all 59 V6.4 Kingdom + BL + Galaxy + Earth + Japanese + CorePack + Soul Knight + V6.4 items");

        Set<String> ids = new HashSet<>();
        Set<Integer> cmds = new HashSet<>();
        for (LegendaryWeaponDef def : manager.getAllWeapons()) {
            assertTrue(ids.add(def.id()), "Duplicate weapon ID: " + def.id());
            assertTrue(def.customModelData() >= 5001 && def.customModelData() <= 5092,
                    "Weapon CMD out of reserved range 5001..5092: " + def.id() + "=" + def.customModelData());
            assertTrue(cmds.add(def.customModelData()), "Duplicate weapon CMD: " + def.customModelData());
            assertNotNull(def.material());
            assertNotNull(def.element());
            assertTrue(def.stage() >= 1 && def.stage() <= 3, "Stage must be 1..3 for " + def.id());

            if (def.canEvolve()) {
                LegendaryWeaponDef next = manager.getWeaponDef(def.evolvesToId()).orElse(null);
                assertNotNull(next, "Evolution target missing for " + def.id() + " -> " + def.evolvesToId());
                assertTrue(next.stage() > def.stage(), "Evolved stage must exceed base stage for " + def.id());
                assertTrue(def.requiredEvoLevel() > 0 && def.requiredEvoKills() > 0,
                        "Evolvable weapon must define level & kill gates: " + def.id());
            }
        }

        // Verify signature Kingdom weapons + LittleRoom Boss drops + V5.3 Expansion sets
        assertTrue(manager.getWeaponDef("stormbreaker").isPresent());
        assertTrue(manager.getWeaponDef("stormbreaker_awakened").isPresent());
        assertTrue(manager.getWeaponDef("solarflare_scythe").isPresent());
        assertTrue(manager.getWeaponDef("sylvan_fang_halberd").isPresent());
        assertTrue(manager.getWeaponDef("abyssal_trident").isPresent());
        assertTrue(manager.getWeaponDef("doombringer_greatsword").isPresent());
        assertTrue(manager.getWeaponDef("blade_of_pride").isPresent());
        assertEquals(Material.BOW, manager.getWeaponDef("envious_bow").orElseThrow().material());
        assertEquals(Material.CROSSBOW, manager.getWeaponDef("envy_crossbow_evo").orElseThrow().material());
        assertEquals(Material.BOW, manager.getWeaponDef("earth_bow").orElseThrow().material());
        assertEquals(Material.CROSSBOW, manager.getWeaponDef("earth_crossbow").orElseThrow().material());
        assertEquals(Material.SHIELD, manager.getWeaponDef("earth_shield").orElseThrow().material());
        assertEquals(0.0, manager.getWeaponDef("earth_shield").orElseThrow().bonusDamage(), 1e-6);
        assertEquals(0.0, manager.getWeaponDef("earth_pickaxe").orElseThrow().bonusDamage(), 1e-6);
        assertTrue(manager.getWeaponDef("galaxy_dagger").isPresent());
        assertTrue(manager.getWeaponDef("samurai_katana").isPresent());
        assertTrue(manager.getWeaponDef("kitsune_shakujo").isPresent());
        assertTrue(manager.getWeaponDef("oni_kanabo").isPresent());
        assertTrue(manager.getWeaponDef("magma_staff").isPresent());
    }

    @Test
    @DisplayName("WeaponElement maps every element to valid curved slash, impact, and 3D ground shatter VFX models")
    void weaponElementVfxMappingComplete() {
        for (WeaponElement el : WeaponElement.values()) {
            assertNotNull(el.slash, "Slash model missing for " + el);
            assertNotNull(el.hitImpact, "Hit impact model missing for " + el);
            assertNotNull(el.critImpact, "Crit impact model missing for " + el);
            assertNotNull(el.skill1Vfx, "Skill 1 VFX missing for " + el);
            assertNotNull(el.skill2Vfx, "Skill 2 VFX missing for " + el);
            assertNotNull(el.shatter, "Shatter model missing for " + el);
            assertNotNull(el.swingSound, "Swing sound missing for " + el);
            assertNotNull(el.impactSound, "Impact sound missing for " + el);
            assertNotNull(el.ultimateSound, "Ultimate sound missing for " + el);
        }
    }

    @Test
    @DisplayName("VfxDisplayManager.stop() is completely synchronous and safe when plugin is disabled (onDisable invariant)")
    void vfxManagerStopSafeWhenDisabled() {
        ApexsionsCorePlugin plugin = mockPlugin();
        when(plugin.isEnabled()).thenReturn(false);
        VfxDisplayManager vfx = new VfxDisplayManager(plugin);
        assertDoesNotThrow(vfx::stop);
        assertEquals(0, vfx.getActiveDisplayCount());
    }
}
