package com.apexsions.crates.shop.gui;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;

/**
 * Universal Click & Drag Listener for Crate Key Shop GUIs.
 */
public class CrateKeyShopListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();

        if (holder instanceof CrateKeyShopGUI gui) {
            gui.handleClick(event);
        } else if (holder instanceof CrateKeyShopAdminGUI adminGUI) {
            adminGUI.handleClick(event);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof CrateKeyShopGUI || holder instanceof CrateKeyShopAdminGUI) {
            event.setCancelled(true);
        }
    }
}
