package com.apexsions.core.gui.admin;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;

/**
 * Universal Click Listener for all Master Admin Hub dashboards and sub-GUIs.
 */
public class AdminHubListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();

        if (holder instanceof MasterAdminGUI gui) {
            gui.handleClick(event);
        } else if (holder instanceof PlayerManagerGUI playerManagerGUI) {
            playerManagerGUI.handleClick(event);
        } else if (holder instanceof PlayerInspectorGUI playerInspectorGUI) {
            playerInspectorGUI.handleClick(event);
        } else if (holder instanceof CoreAdminSubGUI coreGUI) {
            coreGUI.handleClick(event);
        } else if (holder instanceof ChatAdminSubGUI chatGUI) {
            chatGUI.handleClick(event);
        } else if (holder instanceof EconomyAdminSubGUI ecoGUI) {
            ecoGUI.handleClick(event);
        } else if (holder instanceof BattlePassAdminSubGUI bpGUI) {
            bpGUI.handleClick(event);
        } else if (holder instanceof BattlePassGivePassGUI givePassGUI) {
            givePassGUI.handleClick(event);
        } else if (holder instanceof BattlePassSetTierGUI setTierGUI) {
            setTierGUI.handleClick(event);
        } else if (holder instanceof ShopAdminSubGUI shopGUI) {
            shopGUI.handleClick(event);
        } else if (holder instanceof MediaAdminSubGUI mediaGUI) {
            mediaGUI.handleClick(event);
        } else if (holder instanceof com.apexsions.core.gui.rank.RankListGUI rankGUI) {
            rankGUI.handleClick(event);
        } else if (holder instanceof AdminLevelRewardListGUI rewardListGUI) {
            rewardListGUI.handleClick(event);
        } else if (holder instanceof AdminLevelRewardEditorGUI rewardEditorGUI) {
            rewardEditorGUI.handleClick(event);
        } else if (holder instanceof AdminDailyRewardListGUI dailyRewardListGUI) {
            dailyRewardListGUI.handleClick(event);
        } else if (holder instanceof AdminDailyRewardEditorGUI dailyRewardEditorGUI) {
            dailyRewardEditorGUI.handleClick(event);
        } else if (holder instanceof AdminRankSwitcherGUI rankSwitcherGUI) {
            rankSwitcherGUI.handleClick(event);
        } else if (holder instanceof com.apexsions.core.gui.event.EventCalendarGUI eventCalendarGUI) {
            eventCalendarGUI.handleClick(event);
        } else if (holder instanceof com.apexsions.core.weapons.gui.WeaponArmoryGUI weaponArmoryGUI) {
            weaponArmoryGUI.handleClick(event);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof MasterAdminGUI
                || holder instanceof PlayerManagerGUI
                || holder instanceof PlayerInspectorGUI
                || holder instanceof CoreAdminSubGUI
                || holder instanceof ChatAdminSubGUI
                || holder instanceof EconomyAdminSubGUI
                || holder instanceof BattlePassAdminSubGUI
                || holder instanceof BattlePassGivePassGUI
                || holder instanceof BattlePassSetTierGUI
                || holder instanceof ShopAdminSubGUI
                || holder instanceof MediaAdminSubGUI
                || holder instanceof com.apexsions.core.gui.rank.RankListGUI
                || holder instanceof AdminLevelRewardListGUI
                || holder instanceof AdminLevelRewardEditorGUI
                || holder instanceof AdminDailyRewardListGUI
                || holder instanceof AdminDailyRewardEditorGUI
                || holder instanceof AdminRankSwitcherGUI
                || holder instanceof com.apexsions.core.gui.event.EventCalendarGUI
                || holder instanceof com.apexsions.core.weapons.gui.WeaponArmoryGUI) {
            event.setCancelled(true);
        }
    }
}
