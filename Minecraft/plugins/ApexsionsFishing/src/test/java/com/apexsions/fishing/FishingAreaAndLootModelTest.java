package com.apexsions.fishing;

import com.apexsions.fishing.command.FishingAreaCommand;
import com.apexsions.fishing.model.CatchType;
import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.FishingLootItem;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class FishingAreaAndLootModelTest {

    @Test
    @DisplayName("/fishingarea set saves admin standing position and /fishingarea teleports players")
    void adminSetHereAndPlayerTeleport() {
        ApexsionsFishing plugin = mock(ApexsionsFishing.class);
        when(plugin.prefixedMessage(anyString())).thenReturn(Component.text("msg"));
        when(plugin.getMessagePrefix()).thenReturn("");
        when(plugin.configMessage(anyString(), anyString())).thenReturn(Component.text("denied"));

        World world = mock(World.class);
        when(world.getName()).thenReturn("world");

        Player admin = mock(Player.class);
        when(admin.hasPermission("apexsions.fishing.admin")).thenReturn(true);
        Location standing = new Location(world, 541.5, 106.0, 469.5, 90f, 5f);
        when(admin.getLocation()).thenReturn(standing);

        FishingAreaCommand cmd = new FishingAreaCommand(plugin);
        Command bukkitCmd = mock(Command.class);

        assertTrue(cmd.onCommand(admin, bukkitCmd, "fishingarea", new String[]{"set"}));
        verify(plugin, times(1)).setFishingAreaLocation(standing);

        Player regularPlayer = mock(Player.class);
        when(regularPlayer.hasPermission("apexsions.fishing.area")).thenReturn(true);
        assertTrue(cmd.onCommand(regularPlayer, bukkitCmd, "fishingarea", new String[0]));
        verify(plugin, times(1)).teleportToFishingArea(regularPlayer);

        // Non-admin must be blocked from setting coordinates
        when(regularPlayer.hasPermission("apexsions.fishing.admin")).thenReturn(false);
        assertTrue(cmd.onCommand(regularPlayer, bukkitCmd, "fishingarea", new String[]{"set", "10", "64", "20"}));
        verify(plugin, times(1)).setFishingAreaLocation(any());
    }

    @Test
    @DisplayName("/fishingarea set <x> <y> <z> [world] [yaw] [pitch] works from console and chat, and rejects invalid worlds")
    void adminSetCoordinatesFromChatAndConsole() {
        ApexsionsFishing plugin = mock(ApexsionsFishing.class);
        when(plugin.prefixedMessage(anyString())).thenReturn(Component.text("msg"));
        when(plugin.getMessagePrefix()).thenReturn("");

        World world = mock(World.class);
        when(world.getName()).thenReturn("world");

        CommandSender console = mock(CommandSender.class);
        when(console.hasPermission("apexsions.fishing.admin")).thenReturn(true);

        FishingAreaCommand cmd = new FishingAreaCommand(plugin);
        Command bukkitCmd = mock(Command.class);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getWorld("world")).thenReturn(world);
            bukkit.when(() -> Bukkit.getWorld("unknown_world")).thenReturn(null);

            assertTrue(cmd.onCommand(console, bukkitCmd, "fishingarea",
                    new String[]{"set", "541", "106", "469", "world", "180", "0"}));

            ArgumentCaptor<Location> captor = ArgumentCaptor.forClass(Location.class);
            verify(plugin, times(1)).setFishingAreaLocation(captor.capture());
            Location saved = captor.getValue();
            assertEquals("world", saved.getWorld().getName());
            assertEquals(541.0, saved.getX(), 0.001);
            assertEquals(106.0, saved.getY(), 0.001);
            assertEquals(469.0, saved.getZ(), 0.001);
            assertEquals(180.0f, saved.getYaw(), 0.001f);

            // Invalid world must NOT save
            assertTrue(cmd.onCommand(console, bukkitCmd, "fishingarea",
                    new String[]{"set", "10", "64", "20", "unknown_world"}));
            verify(plugin, times(1)).setFishingAreaLocation(any());

            // Non-numeric coordinate must NOT save
            assertTrue(cmd.onCommand(console, bukkitCmd, "fishingarea",
                    new String[]{"set", "abc", "64", "20", "world"}));
            verify(plugin, times(1)).setFishingAreaLocation(any());
        }
    }

    @Test
    @DisplayName("FishingLootItem preserves customModelData with safe non-negative clamping")
    void lootItemStoresCustomModelData() {
        FishingLootItem secretFish = new FishingLootItem(
                "leviathan_essence", Material.HEART_OF_THE_SEA, "<light_purple>Inti Leviathan</light_purple>",
                FishRarity.SECRET, CatchType.FISH, 0.05, 500.0, 1600.0, 160000.0, "Relik", 3007
        );
        assertEquals(3007, secretFish.getCustomModelData());

        FishingLootItem defaultFish = new FishingLootItem(
                "raw_cod", Material.COD, "<white>Kod</white>",
                FishRarity.COMMON, CatchType.FISH, 35.0, 0.5, 3.5, 60.0, "Ikan"
        );
        assertEquals(0, defaultFish.getCustomModelData());
    }
}
