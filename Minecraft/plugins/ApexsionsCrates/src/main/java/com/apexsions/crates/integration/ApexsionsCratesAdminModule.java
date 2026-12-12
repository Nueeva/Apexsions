package com.apexsions.crates.integration;

import com.apexsions.core.admin.AdminModule;
import com.apexsions.core.api.Permissions;
import com.apexsions.crates.ApexsionsCratesPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

public class ApexsionsCratesAdminModule implements AdminModule {

    private final ApexsionsCratesPlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public ApexsionsCratesAdminModule(ApexsionsCratesPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getId() {
        return "crate";
    }

    @Override
    public Component getDisplayName() {
        return mm.deserialize("<#f5c542><bold>Apexsions Crates</bold></#f5c542>");
    }

    @Override
    public Material getIcon() {
        return Material.CHEST;
    }

    @Override
    public List<Component> getDescription(Player player) {
        return List.of(
                mm.deserialize("<gray>Kelola crate, kunci, milestone, dan editor.</gray>"),
                mm.deserialize("<#f5c542>Klik untuk membuka Editor Crate.</#f5c542>")
        );
    }

    @Override
    public String getPermission() {
        return Permissions.ADMIN;
    }

    @Override
    public int getPriority() {
        return 65;
    }

    @Override
    public void open(Player admin) {
        plugin.getEditorManager().openEditor(admin);
    }
}
