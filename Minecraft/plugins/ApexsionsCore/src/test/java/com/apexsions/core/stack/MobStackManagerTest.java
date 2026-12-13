package com.apexsions.core.stack;

import com.apexsions.core.ApexsionsCorePlugin;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.entity.Strider;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Behavioral tests for wild/spawner-only mob stacking, saddle/mount exclusions,
 * and Name Tag / Saddle unstacking without losing entity state.
 */
class MobStackManagerTest {

    private ApexsionsCorePlugin plugin;
    private YamlConfiguration config;
    private World world;
    private MobStackManager manager;
    private MobStackListener listener;

    @BeforeEach
    void setUp() {
        plugin = mock(ApexsionsCorePlugin.class);
        when(plugin.getName()).thenReturn("ApexsionsCore");

        config = new YamlConfiguration();
        config.set("mob-stacking.enabled", true);
        config.set("mob-stacking.merge-on-spawn", true);
        config.set("mob-stacking.respect-custom-names", true);
        config.set("mob-stacking.allowed-spawn-reasons", List.of("NATURAL", "CHUNK_GEN", "SPAWNER", "TRIAL_SPAWNER"));
        config.set("mob-stacking.ignored-spawn-reasons", List.of("BREEDING", "SPAWNER_EGG", "COMMAND", "CUSTOM", "CURED"));
        config.set("mob-stacking.ignored-types", List.of("HORSE", "DONKEY", "MULE", "CAMEL", "STRIDER"));
        when(plugin.getConfig()).thenReturn(config);

        world = mock(World.class);
        when(world.getName()).thenReturn("world");

        manager = new MobStackManager(plugin);
        listener = new MobStackListener(manager);
    }

    private PersistentDataContainer createMapPdc() {
        Map<NamespacedKey, Object> store = new HashMap<>();
        PersistentDataContainer pdc = mock(PersistentDataContainer.class);
        when(pdc.has(any(NamespacedKey.class), any(PersistentDataType.class)))
                .thenAnswer(inv -> store.containsKey(inv.getArgument(0)));
        when(pdc.get(any(NamespacedKey.class), any(PersistentDataType.class)))
                .thenAnswer(inv -> store.get(inv.getArgument(0)));
        doAnswer(inv -> {
            store.put(inv.getArgument(0), inv.getArgument(2));
            return null;
        }).when(pdc).set(any(NamespacedKey.class), any(PersistentDataType.class), any());
        doAnswer(inv -> {
            store.remove(inv.getArgument(0));
            return null;
        }).when(pdc).remove(any(NamespacedKey.class));
        return pdc;
    }

    private <T extends org.bukkit.entity.Mob> T mockMob(Class<T> clazz, EntityType type, CreatureSpawnEvent.SpawnReason reason) {
        T mob = mock(clazz);
        PersistentDataContainer pdc = createMapPdc();
        EntityEquipment eq = mock(EntityEquipment.class);
        when(eq.getArmorContents()).thenReturn(new ItemStack[0]);
        when(eq.getItem(any(EquipmentSlot.class))).thenReturn(null);

        when(mob.getType()).thenReturn(type);
        when(mob.isValid()).thenReturn(true);
        when(mob.isDead()).thenReturn(false);
        when(mob.getWorld()).thenReturn(world);
        when(mob.getLocation()).thenReturn(new Location(world, 0.5, 64.0, 0.5));
        when(mob.getPassengers()).thenReturn(Collections.emptyList());
        when(mob.isInsideVehicle()).thenReturn(false);
        when(mob.isLeashed()).thenReturn(false);
        when(mob.getEquipment()).thenReturn(eq);
        when(mob.getPersistentDataContainer()).thenReturn(pdc);
        when(mob.getEntitySpawnReason()).thenReturn(reason);
        when(mob.customName()).thenReturn(null);
        return mob;
    }

    @Test
    @DisplayName("Allows wild (NATURAL) and SPAWNER mobs, blocks BREEDING/SPAWNER_EGG/CUSTOM")
    void allowsOnlyWildAndSpawnerMobs() {
        Zombie wildZombie = mockMob(Zombie.class, EntityType.ZOMBIE, CreatureSpawnEvent.SpawnReason.NATURAL);
        Zombie spawnerZombie = mockMob(Zombie.class, EntityType.ZOMBIE, CreatureSpawnEvent.SpawnReason.SPAWNER);
        Zombie trialZombie = mockMob(Zombie.class, EntityType.ZOMBIE, CreatureSpawnEvent.SpawnReason.TRIAL_SPAWNER);
        Pig bredPig = mockMob(Pig.class, EntityType.PIG, CreatureSpawnEvent.SpawnReason.BREEDING);
        Pig eggPig = mockMob(Pig.class, EntityType.PIG, CreatureSpawnEvent.SpawnReason.SPAWNER_EGG);
        Pig customPig = mockMob(Pig.class, EntityType.PIG, CreatureSpawnEvent.SpawnReason.CUSTOM);

        assertTrue(manager.isStackable(wildZombie));
        assertTrue(manager.isStackable(spawnerZombie));
        assertTrue(manager.isStackable(trialZombie));
        assertFalse(manager.isStackable(bredPig));
        assertFalse(manager.isStackable(eggPig));
        assertFalse(manager.isStackable(customPig));
    }

    @Test
    @DisplayName("Blocks saddled Pigs, Striders, Horses, and name-tagged mobs from stacking")
    void blocksSaddledMountsAndNameTaggedMobs() {
        Pig saddledPig = mockMob(Pig.class, EntityType.PIG, CreatureSpawnEvent.SpawnReason.NATURAL);
        when(saddledPig.hasSaddle()).thenReturn(true);
        assertFalse(manager.isStackable(saddledPig));

        Pig namedPig = mockMob(Pig.class, EntityType.PIG, CreatureSpawnEvent.SpawnReason.NATURAL);
        when(namedPig.customName()).thenReturn(Component.text("Babi Kesayangan"));
        assertFalse(manager.isStackable(namedPig));

        Strider strider = mockMob(Strider.class, EntityType.STRIDER, CreatureSpawnEvent.SpawnReason.NATURAL);
        assertFalse(manager.isStackable(strider));

        Horse horse = mockMob(Horse.class, EntityType.HORSE, CreatureSpawnEvent.SpawnReason.CHUNK_GEN);
        assertFalse(manager.isStackable(horse));
    }

    @Test
    @DisplayName("Right-clicking a stacked Pig with a Saddle or Name Tag unstacks 1 unit cleanly and marks it protected")
    @SuppressWarnings("unchecked")
    void saddleOrNameTagUnstacksAndProtectsClickedMob() {
        Pig stackedPig = mockMob(Pig.class, EntityType.PIG, CreatureSpawnEvent.SpawnReason.SPAWNER);
        manager.setStackCount(stackedPig, 5);

        Pig replacementStack = mockMob(Pig.class, EntityType.PIG, CreatureSpawnEvent.SpawnReason.CUSTOM);
        when(world.spawn(any(Location.class), eq(Pig.class), eq(CreatureSpawnEvent.SpawnReason.CUSTOM), any(Consumer.class)))
                .thenAnswer(inv -> {
                    Consumer<Pig> init = inv.getArgument(3);
                    init.accept(replacementStack);
                    return replacementStack;
                });

        Player player = mock(Player.class);
        PlayerInventory inv = mock(PlayerInventory.class);
        when(player.getInventory()).thenReturn(inv);

        ItemStack saddle = mock(ItemStack.class);
        when(saddle.getType()).thenReturn(Material.SADDLE);
        when(inv.getItem(EquipmentSlot.HAND)).thenReturn(saddle);

        PlayerInteractEntityEvent event = new PlayerInteractEntityEvent(player, stackedPig, EquipmentSlot.HAND);
        listener.onPlayerInteractEntity(event);

        // Clicked mob stays count=1 and marked protected; replacement carries remaining 4
        assertFalse(event.isCancelled());
        assertEquals(1, manager.getStackCount(stackedPig));
        assertTrue(manager.isStackProtected(stackedPig));
        assertFalse(manager.isStackable(stackedPig));

        assertEquals(4, manager.getStackCount(replacementStack));
        assertTrue(manager.isStackEligible(replacementStack));
        assertTrue(manager.isStackable(replacementStack));

        // Also verify Name Tag marks a single mob protected even when count == 1
        Zombie singleZombie = mockMob(Zombie.class, EntityType.ZOMBIE, CreatureSpawnEvent.SpawnReason.NATURAL);
        ItemStack nameTag = mock(ItemStack.class);
        ItemMeta meta = mock(ItemMeta.class);
        when(meta.hasDisplayName()).thenReturn(true);
        when(nameTag.getType()).thenReturn(Material.NAME_TAG);
        when(nameTag.getItemMeta()).thenReturn(meta);
        when(inv.getItem(EquipmentSlot.HAND)).thenReturn(nameTag);

        listener.onPlayerInteractEntity(new PlayerInteractEntityEvent(player, singleZombie, EquipmentSlot.HAND));
        assertTrue(manager.isStackProtected(singleZombie));
        assertFalse(manager.isStackable(singleZombie));
    }
}
