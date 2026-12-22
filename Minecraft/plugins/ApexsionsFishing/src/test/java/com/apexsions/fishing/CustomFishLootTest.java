package com.apexsions.fishing;

import com.apexsions.fishing.model.CatchType;
import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.FishingLootItem;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CustomFishLootTest {

    @Test
    @DisplayName("Every fish in loot.yml is non-vanilla with unique CustomModelData")
    void allLootFishesHaveUniqueCustomModelDataAndNonVanillaIds() {
        InputStream stream = getClass().getClassLoader().getResourceAsStream("loot.yml");
        assertNotNull(stream, "loot.yml must exist on test classpath");

        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        ConfigurationSection fishSec = cfg.getConfigurationSection("loot.fishes");
        assertNotNull(fishSec, "loot.fishes section must be present");

        Set<String> keys = fishSec.getKeys(false);
        assertEquals(48, keys.size(), "Expected 48 custom 3D fish species in loot.yml (36 Water + 6 Lava + 6 Void, CMD 3001..3048)");

        Set<String> vanillaIds = Set.of("raw_cod", "raw_salmon", "tropical_fish", "pufferfish");
        Set<Integer> seenCmds = new HashSet<>();
        int lavaCount = 0;
        int voidCount = 0;
        int waterCount = 0;

        for (String key : keys) {
            assertFalse(vanillaIds.contains(key), "Vanilla fish ID should be replaced: " + key);
            int cmd = fishSec.getInt(key + ".custom-model-data", 0);
            assertTrue(cmd >= 3001 && cmd <= 3048, "Fish " + key + " must define custom-model-data in 3001..3048");
            assertTrue(seenCmds.add(cmd), "Duplicate custom-model-data " + cmd + " on " + key);

            String env = fishSec.getString(key + ".environment", "WATER").toUpperCase();
            if ("LAVA".equals(env)) lavaCount++;
            else if ("VOID".equals(env)) voidCount++;
            else waterCount++;

            String displayName = fishSec.getString(key + ".display-name", "");
            assertFalse(displayName.isBlank(), "Fish " + key + " must have a display-name");
            assertNotNull(Material.matchMaterial(fishSec.getString(key + ".material", "")),
                    "Invalid Bukkit material for fish " + key);
        }
        assertEquals(36, waterCount, "Expected 36 Water species");
        assertEquals(6, lavaCount, "Expected 6 Lava species");
        assertEquals(6, voidCount, "Expected 6 Void species");
    }

    @Test
    @DisplayName("FishingLootItem preserves customModelData and clamps negative inputs to zero")
    void lootItemStoresCustomModelData() {
        FishingLootItem custom = new FishingLootItem(
                "leviathan_essence",
                Material.HEART_OF_THE_SEA,
                "<light_purple>Inti Leviathan</light_purple>",
                FishRarity.SECRET,
                CatchType.FISH,
                0.05,
                500.0,
                1600.0,
                160000.0,
                "Relik laut dalam",
                3007
        );
        assertEquals(3007, custom.getCustomModelData());

        FishingLootItem legacyDefault = new FishingLootItem(
                "river_gudgeon",
                Material.COD,
                "<white>Ikan Wader Perak</white>",
                FishRarity.COMMON,
                CatchType.FISH,
                32.0,
                0.3,
                2.2,
                65.0,
                "Ikan sungai"
        );
        assertEquals(0, legacyDefault.getCustomModelData());

        FishingLootItem negativeClamped = new FishingLootItem(
                "test", Material.COD, "Test", FishRarity.COMMON, CatchType.FISH,
                1.0, 1.0, 2.0, 10.0, "", -5
        );
        assertEquals(0, negativeClamped.getCustomModelData());
    }
}
