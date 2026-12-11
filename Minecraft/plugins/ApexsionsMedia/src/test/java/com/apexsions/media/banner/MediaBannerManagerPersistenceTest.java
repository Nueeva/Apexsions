package com.apexsions.media.banner;

import com.apexsions.media.ApexsionsMediaPlugin;
import com.apexsions.media.engine.ImageRenderer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ItemFrame;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MediaBannerManagerPersistenceTest {

    @TempDir
    Path tempDir;

    private ApexsionsMediaPlugin plugin;
    private ImageRenderer imageRenderer;
    private BukkitScheduler scheduler;
    private MediaBannerManager manager;

    @BeforeEach
    void setUp() {
        plugin = mock(ApexsionsMediaPlugin.class);
        imageRenderer = mock(ImageRenderer.class);
        scheduler = mock(BukkitScheduler.class);

        when(plugin.getDataFolder()).thenReturn(tempDir.toFile());
        when(plugin.getLogger()).thenReturn(Logger.getLogger("MediaBannerManagerPersistenceTest"));
        when(plugin.isEnabled()).thenReturn(true);
        when(plugin.getImageRenderer()).thenReturn(imageRenderer);

        org.bukkit.Server server = mock(org.bukkit.Server.class);
        when(server.getScheduler()).thenReturn(scheduler);
        when(plugin.getServer()).thenReturn(server);

        Thread mainThread = Thread.currentThread();
        when(scheduler.runTask(any(Plugin.class), any(Runnable.class))).thenAnswer(inv -> {
            if (Thread.currentThread() == mainThread) {
                inv.getArgument(1, Runnable.class).run();
            }
            return null;
        });
    }

    @AfterEach
    void tearDown() {
        if (manager != null) {
            manager.shutdown();
            manager = null;
        }
    }

    @Test
    void removeConflictingItemFrames_removesOnlySameBlockAndFacing() {
        try (MockedStatic<Bukkit> bukkit = Mockito.mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
            manager = new MediaBannerManager(plugin);

            World world = mock(World.class);
            Location tileLoc = new Location(world, 10, 64, 20);

            ItemFrame orphanSameBlockAndFacing = mock(ItemFrame.class);
            when(orphanSameBlockAndFacing.getUniqueId()).thenReturn(UUID.randomUUID());
            when(orphanSameBlockAndFacing.getLocation()).thenReturn(new Location(world, 10.5, 64.5, 20.96875));
            when(orphanSameBlockAndFacing.getFacing()).thenReturn(BlockFace.NORTH);

            ItemFrame differentFacing = mock(ItemFrame.class);
            when(differentFacing.getUniqueId()).thenReturn(UUID.randomUUID());
            when(differentFacing.getLocation()).thenReturn(new Location(world, 10.5, 64.5, 20.03125));
            when(differentFacing.getFacing()).thenReturn(BlockFace.SOUTH);

            ItemFrame adjacentBlock = mock(ItemFrame.class);
            when(adjacentBlock.getUniqueId()).thenReturn(UUID.randomUUID());
            when(adjacentBlock.getLocation()).thenReturn(new Location(world, 11.5, 64.5, 20.96875));
            when(adjacentBlock.getFacing()).thenReturn(BlockFace.NORTH);

            when(world.getNearbyEntities(any(Location.class), eq(0.6), eq(0.6), eq(0.6)))
                    .thenReturn(List.of(orphanSameBlockAndFacing, differentFacing, adjacentBlock));

            manager.removeConflictingItemFrames(world, tileLoc, BlockFace.NORTH);

            verify(orphanSameBlockAndFacing, times(1)).remove();
            verify(differentFacing, never()).remove();
            verify(adjacentBlock, never()).remove();
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void spawnBannersForWorld_cleansOrphansAndSpawnsNonPersistentFrameOnLateWorldLoad() {
        try (MockedStatic<Bukkit> bukkit = Mockito.mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);

            World lobby = mock(World.class);
            when(lobby.getName()).thenReturn("lobby");
            when(lobby.getPlayers()).thenReturn(List.of());

            ItemFactory itemFactory = mock(ItemFactory.class);
            MapMeta mapMeta = mock(MapMeta.class);
            when(itemFactory.getItemMeta(any())).thenReturn(mapMeta);
            bukkit.when(Bukkit::getItemFactory).thenReturn(itemFactory);

            MapView mapView = mock(MapView.class);
            when(mapView.getId()).thenReturn(42);
            when(mapView.getRenderers()).thenReturn(new ArrayList<>());
            bukkit.when(() -> Bukkit.createMap(lobby)).thenReturn(mapView);

            byte[][][] tiles = new byte[][][]{{new byte[128 * 128]}};
            when(imageRenderer.loadAndProcessTiles(eq("logo.png"), eq(1), eq(1), any(File.class)))
                    .thenReturn(CompletableFuture.completedFuture(tiles));

            manager = spy(new MediaBannerManager(plugin));
            doReturn(mock(org.bukkit.inventory.ItemStack.class)).when(manager).createFilledMapItem(any(MapView.class));

            // Save a banner while lobby world is loaded, then simulate restart where lobby is NOT loaded yet
            bukkit.when(() -> Bukkit.getWorld("lobby")).thenReturn(null);
            Boolean saved = manager.createAndSpawnBanner(
                    "lobby_logo",
                    new Location(lobby, 5, 70, -10),
                    BlockFace.SOUTH,
                    1, 1,
                    "logo.png",
                    "https://web.apexsions.com",
                    MediaBanner.ClickMode.CHAT_PROMPT
            ).join();
            assertTrue(saved);

            // Simulate world loading late (e.g. Multiverse WorldLoadEvent) with an orphan frame left behind
            bukkit.when(() -> Bukkit.getWorld("lobby")).thenReturn(lobby);

            ItemFrame orphan = mock(ItemFrame.class);
            when(orphan.getUniqueId()).thenReturn(UUID.randomUUID());
            when(orphan.getLocation()).thenReturn(new Location(lobby, 5.5, 70.5, -9.96875));
            when(orphan.getFacing()).thenReturn(BlockFace.SOUTH);
            when(lobby.getNearbyEntities(any(Location.class), eq(0.6), eq(0.6), eq(0.6)))
                    .thenReturn(List.of(orphan));

            ItemFrame spawnedFrame = mock(ItemFrame.class);
            UUID spawnedUuid = UUID.randomUUID();
            when(spawnedFrame.getUniqueId()).thenReturn(spawnedUuid);
            when(lobby.spawn(any(Location.class), eq(ItemFrame.class), any(Consumer.class))).thenAnswer(inv -> {
                Consumer<ItemFrame> consumer = inv.getArgument(2);
                consumer.accept(spawnedFrame);
                return spawnedFrame;
            });

            manager.spawnBannersForWorld(lobby);

            verify(orphan, times(1)).remove();
            verify(spawnedFrame, times(1)).setPersistent(false);
            verify(spawnedFrame, never()).setPersistent(true);
            assertNotNull(manager.getBannerByFrame(spawnedUuid));
            assertEquals("lobby_logo", manager.getBannerByFrame(spawnedUuid).getId());

            manager.shutdown();
            manager = null;
        }
    }
}
