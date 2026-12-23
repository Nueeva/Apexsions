package com.apexsions.core.weapons;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.command.AdminCommand;
import com.apexsions.core.gui.admin.MasterAdminGUI;
import com.apexsions.core.vfx.VfxDisplayManager;
import com.apexsions.core.weapons.gui.WeaponArmoryGUI;
import com.apexsions.core.weapons.gui.WeaponArmoryGUI.WeaponCategory;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WeaponArmoryAndAdminHubTest {

    @TempDir
    Path tempDir;

    private ApexsionsCorePlugin mockPlugin() {
        ApexsionsCorePlugin plugin = mock(ApexsionsCorePlugin.class);
        when(plugin.getName()).thenReturn("ApexsionsCore");
        when(plugin.getDataFolder()).thenReturn(tempDir.toFile());
        when(plugin.getLogger()).thenReturn(Logger.getLogger("WeaponArmoryTest"));
        when(plugin.isEnabled()).thenReturn(true);
        return plugin;
    }

    @Test
    @DisplayName("All 51 weapons partition cleanly across the 5 WeaponArmoryGUI series tabs without overlap")
    void all51WeaponsPartitionCleanlyAcrossSeriesTabs() {
        ApexsionsCorePlugin plugin = mockPlugin();
        LegendaryWeaponManager wm = new LegendaryWeaponManager(plugin, new VfxDisplayManager(plugin));
        Collection<LegendaryWeaponDef> all = wm.getAllWeapons();

        assertEquals(59, all.size());
        assertEquals(59, WeaponArmoryGUI.filterWeapons(all, WeaponCategory.ALL).size());

        List<LegendaryWeaponDef> kingdom = WeaponArmoryGUI.filterWeapons(all, WeaponCategory.KINGDOM);
        List<LegendaryWeaponDef> brutal = WeaponArmoryGUI.filterWeapons(all, WeaponCategory.BRUTAL);
        List<LegendaryWeaponDef> galaxy = WeaponArmoryGUI.filterWeapons(all, WeaponCategory.GALAXY);
        List<LegendaryWeaponDef> earth = WeaponArmoryGUI.filterWeapons(all, WeaponCategory.EARTH);
        List<LegendaryWeaponDef> curated = WeaponArmoryGUI.filterWeapons(all, WeaponCategory.CURATED);

        assertEquals(8, kingdom.size(), "Expected 8 Kingdom V5 weapons (4 base + 4 awakened)");
        assertEquals(18, brutal.size(), "Expected 18 Brutal Legends weapons");
        assertEquals(12, galaxy.size(), "Expected 12 Galaxy weapons/tools including galaxy_dagger");
        assertEquals(15, earth.size(), "Expected 15 The Earth weapons/shield/tools");
        assertEquals(6, curated.size(), "Expected 6 Japanese Legends, CorePack & Soul Knight weapons");
        assertEquals(59, kingdom.size() + brutal.size() + galaxy.size() + earth.size() + curated.size());

        // Spot-check edge-case galaxy_dagger (CMD 5076) classifies as GALAXY, not EARTH/CURATED
        LegendaryWeaponDef galaxyDagger = wm.getWeaponDef("galaxy_dagger").orElseThrow();
        assertEquals(WeaponCategory.GALAXY, WeaponArmoryGUI.classifyCategory(galaxyDagger));
    }

    @Test
    @DisplayName("WeaponArmoryGUI pagination cleanly slices 59 items across 3 pages (28 + 28 + 3) and clamps out-of-range pages")
    void armoryPaginationSlicesAndClampsSafely() {
        ApexsionsCorePlugin plugin = mockPlugin();
        LegendaryWeaponManager wm = new LegendaryWeaponManager(plugin, new VfxDisplayManager(plugin));
        List<LegendaryWeaponDef> all = WeaponArmoryGUI.filterWeapons(wm.getAllWeapons(), WeaponCategory.ALL);

        assertEquals(28, WeaponArmoryGUI.ITEMS_PER_PAGE);
        assertEquals(3, WeaponArmoryGUI.computeTotalPages(all.size(), WeaponArmoryGUI.ITEMS_PER_PAGE));

        List<LegendaryWeaponDef> page0 = WeaponArmoryGUI.slicePage(all, 0, WeaponArmoryGUI.ITEMS_PER_PAGE);
        List<LegendaryWeaponDef> page1 = WeaponArmoryGUI.slicePage(all, 1, WeaponArmoryGUI.ITEMS_PER_PAGE);
        List<LegendaryWeaponDef> page2 = WeaponArmoryGUI.slicePage(all, 2, WeaponArmoryGUI.ITEMS_PER_PAGE);
        assertEquals(28, page0.size());
        assertEquals(28, page1.size());
        assertEquals(3, page2.size());
        assertEquals(page0, WeaponArmoryGUI.slicePage(all, -5, WeaponArmoryGUI.ITEMS_PER_PAGE));
        assertEquals(page2, WeaponArmoryGUI.slicePage(all, 99, WeaponArmoryGUI.ITEMS_PER_PAGE));
        assertTrue(WeaponArmoryGUI.slicePage(List.of(), 0, 28).isEmpty());
        assertEquals(1, WeaponArmoryGUI.computeTotalPages(0, 28));
    }

    @Test
    @DisplayName("WeaponArmoryGUI enforces admin permission boundary and Shift-Click evolution targeting")
    void adminPermissionGuardAndShiftEvolveTarget() {
        assertTrue(WeaponArmoryGUI.canAdminClaim(true));
        assertFalse(WeaponArmoryGUI.canAdminClaim(false));

        ApexsionsCorePlugin plugin = mockPlugin();
        LegendaryWeaponManager wm = new LegendaryWeaponManager(plugin, new VfxDisplayManager(plugin));

        LegendaryWeaponDef stormBase = wm.getWeaponDef("stormbreaker").orElseThrow();
        assertEquals("stormbreaker", WeaponArmoryGUI.resolveTargetWeaponId(stormBase, false));
        assertEquals("stormbreaker_awakened", WeaponArmoryGUI.resolveTargetWeaponId(stormBase, true));

        LegendaryWeaponDef doom = wm.getWeaponDef("doombringer_greatsword").orElseThrow();
        assertEquals("doombringer_greatsword", WeaponArmoryGUI.resolveTargetWeaponId(doom, true));
    }

    @Test
    @DisplayName("WeaponCommand tab-complete exposes gui to everyone and restricts give/force strictly to admins")
    void weaponCommandTabCompleteEnforcesAdminBoundary() {
        ApexsionsCorePlugin plugin = mockPlugin();
        LegendaryWeaponManager wm = new LegendaryWeaponManager(plugin, new VfxDisplayManager(plugin));
        when(plugin.getLegendaryWeaponManager()).thenReturn(wm);

        WeaponCommand cmd = new WeaponCommand(plugin);
        Command mockCmd = mock(Command.class);

        CommandSender regular = mock(CommandSender.class);
        when(regular.hasPermission(Permissions.ADMIN)).thenReturn(false);
        List<String> regularSubs = cmd.onTabComplete(regular, mockCmd, "weapon", new String[]{""});
        assertNotNull(regularSubs);
        assertTrue(regularSubs.containsAll(List.of("gui", "info", "evolve", "list")));
        assertFalse(regularSubs.contains("give"), "Non-admin must never see 'give' completion");
        assertTrue(cmd.onTabComplete(regular, mockCmd, "weapon", new String[]{"evolve", ""}).isEmpty());

        CommandSender admin = mock(CommandSender.class);
        when(admin.hasPermission(Permissions.ADMIN)).thenReturn(true);
        List<String> adminSubs = cmd.onTabComplete(admin, mockCmd, "weapon", new String[]{""});
        assertNotNull(adminSubs);
        assertTrue(adminSubs.containsAll(List.of("gui", "info", "evolve", "list", "give")));
        assertEquals(List.of("force"), cmd.onTabComplete(admin, mockCmd, "weapon", new String[]{"evolve", "f"}));

        List<String> idCompletions = cmd.onTabComplete(admin, mockCmd, "weapon", new String[]{"give", "Steve", "storm"});
        assertNotNull(idCompletions);
        assertTrue(idCompletions.contains("stormbreaker"));
        assertTrue(idCompletions.contains("stormbreaker_awakened"));
    }

    @Test
    @DisplayName("MasterAdminGUI (/ac) uses a symmetrical 2x7 module grid (14 slots) with zero duplicate icons")
    void masterAdminHubLayoutIsSymmetricalWithUniqueIcons() {
        Map<Integer, Material> layout = MasterAdminGUI.getModuleSlotLayout();
        assertEquals(14, layout.size(), "Expected exactly 14 symmetrical modules in 2x7 /ac grid");

        // Row 2: 19..25, Row 3: 28..34
        for (int s = 19; s <= 25; s++) {
            assertTrue(layout.containsKey(s), "Row 2 missing slot " + s);
        }
        for (int s = 28; s <= 34; s++) {
            assertTrue(layout.containsKey(s), "Row 3 missing slot " + s);
        }

        // Verify all 14 module icons are unique (plus header/footer icons don't collide)
        Set<Material> icons = new HashSet<>(layout.values());
        assertEquals(14, icons.size(), "All 14 /ac hub modules must have distinct Material icons");
        assertTrue(layout.containsKey(MasterAdminGUI.SLOT_WEAPONS));
        assertTrue(layout.containsKey(MasterAdminGUI.SLOT_COSMETICS));
        assertTrue(layout.containsKey(MasterAdminGUI.SLOT_PHASE_GATE));
    }

    @Test
    @DisplayName("AdminCommand (/ac) tab-complete includes gui, help, weapons, cosmetics for admins only")
    void adminCommandTabCompleteIncludesNewGuiShortcuts() {
        ApexsionsCorePlugin plugin = mockPlugin();
        AdminCommand ac = new AdminCommand(plugin);
        Command mockCmd = mock(Command.class);

        CommandSender admin = mock(CommandSender.class);
        when(admin.hasPermission(Permissions.ADMIN)).thenReturn(true);
        List<String> subs = ac.onTabComplete(admin, mockCmd, "ac", new String[]{""});
        assertNotNull(subs);
        assertTrue(subs.containsAll(List.of("gui", "help", "weapons", "cosmetics", "reload", "portal", "rank")));

        CommandSender regular = mock(CommandSender.class);
        when(regular.hasPermission(Permissions.ADMIN)).thenReturn(false);
        assertTrue(ac.onTabComplete(regular, mockCmd, "ac", new String[]{""}).isEmpty());
    }

    @Test
    @DisplayName("LegendaryWeaponManager skips MMOItems-managed items to prevent double skill triggers")
    void mmoItemsGuardPreventsDoubleTrigger() {
        assertTrue(LegendaryWeaponManager.shouldSkipLegacyWeaponHandling(true));
        assertFalse(LegendaryWeaponManager.shouldSkipLegacyWeaponHandling(false));
        assertFalse(LegendaryWeaponManager.isMmoItemsItem(null));
    }

    @Test
    @DisplayName("MasterAdminGUI routes /ac weapon & cosmetic slots to MMOItems/Oraxen with safe fallback")
    void masterAdminGuiRoutesExternalCatalogsWithFallback() {
        assertEquals("mi browse", MasterAdminGUI.resolveWeaponsSlotAction(false, true));
        assertEquals("armory_gui", MasterAdminGUI.resolveWeaponsSlotAction(true, true));
        assertEquals("armory_gui", MasterAdminGUI.resolveWeaponsSlotAction(false, false));

        assertEquals("cosmetics_gui", MasterAdminGUI.resolveCosmeticsSlotAction(false, true));
        assertEquals("o inv", MasterAdminGUI.resolveCosmeticsSlotAction(true, true));
        assertEquals("cosmetics_gui", MasterAdminGUI.resolveCosmeticsSlotAction(true, false));
    }

    @Test
    @DisplayName("All 51 /weapon entries map cleanly to live MMOItems (type, id) pairs for unified dispensing")
    void all51WeaponsMapToMmoItems() {
        ApexsionsCorePlugin plugin = mockPlugin();
        LegendaryWeaponManager wm = new LegendaryWeaponManager(plugin, new VfxDisplayManager(plugin));
        Set<String> seenPairs = new HashSet<>();
        for (LegendaryWeaponDef def : wm.getAllWeapons()) {
            var refOpt = LegendaryWeaponManager.resolveMmoItemsTarget(def.id());
            assertTrue(refOpt.isPresent(), "Missing MMOItems mapping for weapon ID: " + def.id());
            var ref = refOpt.get();
            assertFalse(ref.type().isBlank() || ref.id().isBlank(), "Blank MMOItems ref for: " + def.id());
            assertTrue(seenPairs.add(ref.type() + ":" + ref.id()), "Duplicate MMOItems mapping for: " + def.id());
        }
        assertEquals(59, seenPairs.size());
    }
}
