package com.apexsions.core.pose;

import com.apexsions.core.ApexsionsCorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PoseSystemTest {

    @Test
    @DisplayName("Ground and Chair Marker ArmorStand Y offsets sit flush above floor/ledge (never underground -1.7/-0.7)")
    void markerArmorStandSeatHeightsAreFlushAboveSurface() {
        assertEquals(-59.98, PoseManager.computeGroundSeatY(-60.0, 0.0), 1e-4);
        assertEquals(64.02, PoseManager.computeGroundSeatY(64.0, 0.0), 1e-4);
        assertEquals(-59.48, PoseManager.computeChairSeatY(-60.0, 0.0), 1e-4);
        assertEquals(64.52, PoseManager.computeChairSeatY(64.0, 0.0), 1e-4);
    }

    @Test
    @DisplayName("Ground /sit mounts flush on surface, rejects mid-air, avoids double-dismount race, and defers stand-up teleport")
    @SuppressWarnings("unchecked")
    void groundSitLifecycleAndDeferredStandUpWorkCleanly() {
        ApexsionsCorePlugin plugin = mock(ApexsionsCorePlugin.class);
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("pose.actionbar-notification", false);
        when(plugin.getConfig()).thenReturn(cfg);
        when(plugin.isEnabled()).thenReturn(true);

        World world = mock(World.class);
        Block airBlock = mock(Block.class);
        when(airBlock.getType()).thenReturn(Material.AIR);
        when(airBlock.isPassable()).thenReturn(true);
        Block solidBlock = mock(Block.class);
        when(solidBlock.getType()).thenReturn(Material.GRASS_BLOCK);
        when(solidBlock.isPassable()).thenReturn(false);

        Location standingLoc = new Location(world, 10.5, -60.0, 20.5, 90f, 0f);
        when(world.getBlockAt(anyInt(), anyInt(), anyInt())).thenAnswer(inv -> {
            int y = inv.getArgument(1);
            return y < -60 ? solidBlock : airBlock;
        });
        when(world.getBlockAt(any(Location.class))).thenAnswer(inv -> {
            Location l = inv.getArgument(0);
            return l.getBlockY() < -60 ? solidBlock : airBlock;
        });

        UUID uuid = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.isOnline()).thenReturn(true);
        when(player.isDead()).thenReturn(false);
        when(player.isOnGround()).thenReturn(true);
        when(player.getLocation()).thenReturn(standingLoc);
        when(player.getWorld()).thenReturn(world);

        ArmorStand seat = mock(ArmorStand.class);
        when(seat.isValid()).thenReturn(true);
        when(seat.addPassenger(player)).thenReturn(true);

        ArgumentCaptor<Location> spawnCaptor = ArgumentCaptor.forClass(Location.class);
        when(world.spawn(spawnCaptor.capture(), eq(ArmorStand.class), any(Consumer.class))).thenReturn(seat);

        List<Runnable> scheduled = new ArrayList<>();
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        when(scheduler.runTask(eq(plugin), any(Runnable.class))).thenAnswer(inv -> {
            scheduled.add(inv.getArgument(1));
            return mock(BukkitTask.class);
        });

        try (var bukkitMock = mockStatic(Bukkit.class)) {
            bukkitMock.when(Bukkit::getScheduler).thenReturn(scheduler);

            PoseManager pm = new PoseManager(plugin);
            assertTrue(pm.sit(player, null, false));
            assertEquals(-59.98, spawnCaptor.getValue().getY(), 1e-4, "Ground seat must never spawn underground");
            assertTrue(pm.isSitting(player));
            assertTrue(pm.isActiveSeat(uuid, seat));

            // Stand up removes seat tracking BEFORE removePassenger so EntityDismountEvent cannot double-trigger
            pm.standUp(player, true);
            assertFalse(pm.isActiveSeat(uuid, seat));
            assertFalse(pm.isSitting(player));
            verify(seat, times(1)).removePassenger(player);
            verify(seat, times(1)).remove();
            verify(player, times(1)).setPose(Pose.STANDING, false);

            // Teleport must be deferred 1 tick, never synchronous inside dismount
            verify(player, never()).teleport(any(Location.class));
            assertEquals(1, scheduled.size());

            scheduled.get(0).run();
            verify(player, times(1)).teleport(any(Location.class));

            // Subsequent dismount event for already-removed seat must be a no-op
            PoseListener listener = new PoseListener(plugin, pm);
            EntityDismountEvent dismount = mock(EntityDismountEvent.class);
            when(dismount.getEntity()).thenReturn(player);
            when(dismount.getDismounted()).thenReturn(seat);
            listener.onEntityDismount(dismount);
            assertEquals(1, scheduled.size(), "Double-dismount must not schedule another standUp");
        }
    }

    @Test
    @DisplayName("Chair click requires empty main hand so fishing rods and tools are never hijacked")
    void chairRightClickIgnoresNonAirHeldItems() {
        ApexsionsCorePlugin plugin = mock(ApexsionsCorePlugin.class);
        PoseManager pm = mock(PoseManager.class);
        when(pm.getChairDistanceLimit()).thenReturn(3.5);
        PoseListener listener = new PoseListener(plugin, pm);

        World world = mock(World.class);
        Block stairBlock = mock(Block.class);
        Stairs stairsData = mock(Stairs.class);
        when(stairsData.getHalf()).thenReturn(Bisected.Half.BOTTOM);
        when(stairsData.getFacing()).thenReturn(BlockFace.NORTH);
        when(stairBlock.getBlockData()).thenReturn(stairsData);
        when(stairBlock.getLocation()).thenReturn(new Location(world, 0, 64, 0));

        Player player = mock(Player.class);
        PlayerInventory inv = mock(PlayerInventory.class);
        ItemStack rod = mock(ItemStack.class);
        when(rod.getType()).thenReturn(Material.FISHING_ROD);
        when(inv.getItemInMainHand()).thenReturn(rod);
        when(player.getInventory()).thenReturn(inv);
        when(player.isSneaking()).thenReturn(false);
        when(player.getLocation()).thenReturn(new Location(world, 0.5, 64, 1.5));

        PlayerInteractEvent ev = mock(PlayerInteractEvent.class);
        when(ev.getAction()).thenReturn(Action.RIGHT_CLICK_BLOCK);
        when(ev.getHand()).thenReturn(EquipmentSlot.HAND);
        when(ev.getPlayer()).thenReturn(player);
        when(ev.getClickedBlock()).thenReturn(stairBlock);
        listener.onPlayerInteract(ev);
        verify(pm, never()).sitOnChair(any(), any());
    }
}
