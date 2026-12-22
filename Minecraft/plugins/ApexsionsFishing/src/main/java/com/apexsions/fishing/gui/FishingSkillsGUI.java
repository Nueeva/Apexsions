package com.apexsions.fishing.gui;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.profile.FishingProfileGUI;
import com.apexsions.fishing.model.FishingSkill;
import com.apexsions.fishing.model.PlayerFishingStats;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Painted 36-slot Entropy Passive Skills GUI (/fish skills, U+E451).
 * Uses native Confirm Dialog on Tier 4–5 upgrades (with 2-click Bedrock fallback).
 */
public class FishingSkillsGUI implements InventoryHolder {

    private static final int SLOT_INFO = 4;
    private static final int SLOT_BACK = 31;
    private static final int[] SKILL_SLOTS = {11, 13, 15, 20, 22, 24};

    private final ApexsionsFishing plugin;
    private final Player player;
    private final boolean viewerHasPack;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<Integer, FishingSkill> slotToSkill = new HashMap<>();
    private String pendingTwoClickSkill = null;

    public FishingSkillsGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.viewerHasPack = resolveHasPack(player);
        this.inventory = Bukkit.createInventory(this, 36, resolveTitle());
        render();
    }

    private static boolean resolveHasPack(@NotNull Player player) {
        try {
            var api = ApexsionsCoreProvider.get();
            return api != null && api.hasCustomResourcePack(player.getUniqueId());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private Component resolveTitle() {
        String fallback = "<light_purple><bold>Skill Pasif Entropy</bold></light_purple>";
        if (viewerHasPack) {
            try {
                var api = ApexsionsCoreProvider.get();
                if (api != null) {
                    return api.buildPaintedMenuTitle("fish_skills", fallback, player.getUniqueId());
                }
            } catch (Throwable ignored) {}
        }
        return mm.deserialize(fallback);
    }

    private ItemStack createFiller(@NotNull Material fallbackGlass) {
        if (viewerHasPack) {
            try {
                var api = ApexsionsCoreProvider.get();
                if (api != null) return api.createMenuFiller(player.getUniqueId(), fallbackGlass);
            } catch (Throwable ignored) {}
        }
        return createItem(fallbackGlass, " ", List.of());
    }

    public void open() {
        render();
        player.openInventory(inventory);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public void render() {
        inventory.clear();
        slotToSkill.clear();

        ItemStack bg = createFiller(Material.BLUE_STAINED_GLASS_PANE);
        ItemStack corner = createFiller(Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < 36; i++) {
            inventory.setItem(i, (i == 0 || i == 8 || i == 27 || i == 35) ? corner : bg);
        }

        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        int totalLv = stats.getTotalSkillLevels();
        int maxTotal = FishingSkill.values().length * FishingSkill.MAX_LEVEL;

        inventory.setItem(SLOT_INFO, createItem(Material.AMETHYST_CLUSTER,
                "<light_purple><bold>Saldo Entropy & Progres</bold></light_purple>",
                List.of(
                        "<gray>Entropy tersedia:</gray> <light_purple><bold>" + String.format("%,d", stats.getEntropy()) + "</bold></light_purple>",
                        "<gray>Total Level Skill:</gray> <aqua>" + totalLv + " / " + maxTotal + "</aqua>",
                        "",
                        "<dark_gray>Dapatkan Entropy dari memancing & /fish gut.</dark_gray>"
                )));

        FishingSkill[] skills = FishingSkill.values();
        for (int i = 0; i < skills.length && i < SKILL_SLOTS.length; i++) {
            FishingSkill skill = skills[i];
            int slot = SKILL_SLOTS[i];
            slotToSkill.put(slot, skill);
            int curLv = stats.getSkillLevel(skill.getId());
            boolean maxed = curLv >= FishingSkill.MAX_LEVEL;
            long nextCost = maxed ? 0L : skill.calculateUpgradeCost(curLv + 1);
            int curPct = (int) Math.round(skill.getTotalBonus(curLv) * 100.0);

            List<String> lore = new ArrayList<>(skill.getDescriptionLines());
            lore.add("");
            lore.add("<gray>Level:</gray> <yellow><bold>" + curLv + " / " + FishingSkill.MAX_LEVEL + "</bold></yellow>");
            lore.add("<gray>Efek:</gray> <aqua>" + skill.getShortEffect() + "</aqua> <dark_gray>(Aktif: +" + curPct + "%)</dark_gray>");
            lore.add("");
            if (maxed) {
                lore.add("<green><bold>✓ SUDAH MAKSIMAL</bold></green>");
            } else {
                boolean canAfford = stats.getEntropy() >= nextCost;
                lore.add("<gray>Biaya Lv." + (curLv + 1) + ":</gray> <light_purple><bold>"
                        + String.format("%,d", nextCost) + " Entropy</bold></light_purple> "
                        + (canAfford ? "<green>(Cukup)</green>" : "<red>(Kurang)</red>"));
                lore.add("<yellow>▸ Klik untuk upgrade" + ((curLv + 1 >= 4) ? " (Konfirmasi)" : "") + "</yellow>");
            }
            inventory.setItem(slot, createItem(skill.getIcon(), skill.getDisplayName(), lore));
        }

        inventory.setItem(SLOT_BACK, createItem(Material.ARROW,
                "<yellow><bold>Kembali ke Hub Memancing</bold></yellow>",
                List.of("<gray>Kembali ke /fish</gray>")));
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == SLOT_BACK) {
            new FishingProfileGUI(plugin, player).open();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return;
        }
        FishingSkill skill = slotToSkill.get(slot);
        if (skill == null) return;

        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        int curLv = stats.getSkillLevel(skill.getId());
        if (curLv >= FishingSkill.MAX_LEVEL) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.9f, 1.0f);
            return;
        }
        int nextLv = curLv + 1;
        long cost = skill.calculateUpgradeCost(nextLv);
        if (stats.getEntropy() < cost) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.9f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Entropy kurang!</red> <gray>Butuh <light_purple>"
                    + String.format("%,d", cost) + "</light_purple> Entropy.</gray>"));
            return;
        }

        if (nextLv >= 4) {
            Runnable fallbackTwoClick = () -> {
                if (skill.getId().equals(pendingTwoClickSkill)) {
                    pendingTwoClickSkill = null;
                    performUpgrade(skill, nextLv, cost);
                } else {
                    pendingTwoClickSkill = skill.getId();
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.9f, 1.0f);
                    player.sendMessage(plugin.prefixedMessage("<yellow>Klik sekali lagi untuk konfirmasi upgrade </yellow>"
                            + skill.getDisplayName() + " <yellow>Lv." + nextLv + " (" + String.format("%,d", cost) + " Entropy).</yellow>"));
                }
            };
            try {
                if (ApexsionsCoreProvider.isAvailable()) {
                    boolean opened = ApexsionsCoreProvider.get().showConfirmDialog(
                            player,
                            "<gold><bold>Konfirmasi Upgrade Skill</bold></gold>",
                            List.of(
                                    "<gray>Skill:</gray> " + skill.getDisplayName(),
                                    "<gray>Level Baru:</gray> <yellow>Lv." + nextLv + " / " + FishingSkill.MAX_LEVEL + "</yellow>",
                                    "<gray>Biaya:</gray> <light_purple>" + String.format("%,d", cost) + " Entropy</light_purple>"
                            ),
                            new ItemStack(skill.getIcon()),
                            "<green>Upgrade</green>",
                            () -> performUpgrade(skill, nextLv, cost),
                            "<red>Batal</red>",
                            this::open,
                            fallbackTwoClick
                    );
                    if (opened) return;
                }
            } catch (Throwable ignored) {}
            fallbackTwoClick.run();
            return;
        }

        performUpgrade(skill, nextLv, cost);
    }

    private void performUpgrade(@NotNull FishingSkill skill, int nextLv, long cost) {
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        if (stats.getSkillLevel(skill.getId()) >= nextLv) return;
        if (!stats.spendEntropy(cost)) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.9f, 1.0f);
            return;
        }
        stats.setSkillLevel(skill.getId(), nextLv);
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
        if (plugin.getGuideService() != null) {
            plugin.getGuideService().tryTriggerStep(player, com.apexsions.fishing.service.FishingGuideService.STEP_UPGRADE);
        }
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.85f, 1.3f);
        player.sendMessage(plugin.prefixedMessage("<green><bold>Skill Naik!</bold></green> "
                + skill.getDisplayName() + " <yellow>Lv." + nextLv + "</yellow> <gray>(" + skill.getShortEffect() + ")</gray>"));
        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                ApexsionsCoreProvider.get().sendToast(
                        player, "challenge", new ItemStack(skill.getIcon()),
                        "<gold><bold>Skill Lv." + nextLv + "!</bold></gold>", skill.getDisplayName()
                );
            }
        } catch (Throwable ignored) {}
        open();
    }

    private ItemStack createItem(Material mat, String name, List<String> lore) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + name));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            List<Component> out = new ArrayList<>();
            for (String l : lore) out.add(l.isEmpty() ? Component.empty() : mm.deserialize("<!i>" + l));
            meta.lore(out);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
