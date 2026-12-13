package com.apexsions.chat.channel;

import com.apexsions.chat.ApexsionsChatPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public class GlobalChannel implements ChatChannel {

    private final ApexsionsChatPlugin plugin;

    public GlobalChannel(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getId() { return "global"; }

    @Override
    public String getName() {
        FileConfiguration config = plugin.getConfigManager().getChannelsConfig();
        return config.getString("channels.global.name", "Global");
    }

    @Override
    public String getPrefix() {
        FileConfiguration config = plugin.getConfigManager().getChannelsConfig();
        return config.getString("channels.global.prefix", "<gray>[<blue>G</blue>]</gray>");
    }

    @Override
    public String getPermission() {
        FileConfiguration config = plugin.getConfigManager().getChannelsConfig();
        return config.getString("channels.global.permission", "apexsionschat.channel.global");
    }

    @Override
    public String getFormat() {
        FileConfiguration config = plugin.getConfigManager().getChannelsConfig();
        return config.getString("channels.global.format",
                "{rank} <#64748b>[</#64748b><#e2e8f0>Lv.{level}</#e2e8f0> <#64748b>·</#64748b> {identity}<#64748b>]</#64748b> {player} <#94a3b8>»</#94a3b8> {message}");
    }

    @Override
    public boolean canSpeak(Player player) {
        return player.hasPermission(getPermission());
    }

    @Override
    public boolean canReceive(Player recipient, Player sender) {
        return true;
    }
}
