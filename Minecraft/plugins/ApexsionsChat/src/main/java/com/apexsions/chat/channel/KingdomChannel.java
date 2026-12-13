package com.apexsions.chat.channel;

import com.apexsions.chat.ApexsionsChatPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public class KingdomChannel implements ChatChannel {

    private final ApexsionsChatPlugin plugin;

    public KingdomChannel(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getId() { return "kingdom"; }

    @Override
    public String getName() {
        FileConfiguration config = plugin.getConfigManager().getChannelsConfig();
        return config.getString("channels.kingdom.name", "Kingdom");
    }

    @Override
    public String getPrefix() {
        FileConfiguration config = plugin.getConfigManager().getChannelsConfig();
        return config.getString("channels.kingdom.prefix", "<gray>[<gold>Kingdom</gold>]</gray>");
    }

    @Override
    public String getPermission() {
        FileConfiguration config = plugin.getConfigManager().getChannelsConfig();
        return config.getString("channels.kingdom.permission", "apexsionschat.channel.kingdom");
    }

    @Override
    public String getFormat() {
        FileConfiguration config = plugin.getConfigManager().getChannelsConfig();
        return config.getString("channels.kingdom.format",
                "{channel_prefix} {rank} <#64748b>[</#64748b><#e2e8f0>Lv.{level}</#e2e8f0> <#64748b>·</#64748b> {identity}<#64748b>]</#64748b> {player} <#94a3b8>»</#94a3b8> <color:#fde68a>{message}</color>");
    }

    @Override
    public boolean canSpeak(Player player) {
        if (!player.hasPermission(getPermission())) return false;
        if (plugin.getApexsionsCoreHook() == null || !plugin.getApexsionsCoreHook().isAvailable()) {
            return false;
        }
        String regionKey = plugin.getApexsionsCoreHook().getPlayerRegionKey(player.getUniqueId());
        return !regionKey.equalsIgnoreCase("NONE");
    }

    @Override
    public boolean canReceive(Player recipient, Player sender) {
        if (sender == null || recipient == null) return false;
        if (plugin.getApexsionsCoreHook() == null || !plugin.getApexsionsCoreHook().isAvailable()) {
            return false;
        }
        String senderRegion = plugin.getApexsionsCoreHook().getPlayerRegionKey(sender.getUniqueId());
        String recipientRegion = plugin.getApexsionsCoreHook().getPlayerRegionKey(recipient.getUniqueId());
        return !senderRegion.equalsIgnoreCase("NONE") && senderRegion.equalsIgnoreCase(recipientRegion);
    }
}
