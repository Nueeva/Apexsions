package com.apexsions.core.weapons;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.weapons.gui.WeaponArmoryGUI;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Handles /weapon [gui|info|evolve|list|give] for Apexsions legendary & evolution weapons.
 */
public class WeaponCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public WeaponCommand(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        LegendaryWeaponManager wm = plugin.getLegendaryWeaponManager();
        if (wm == null) {
            sender.sendMessage(mm.deserialize("<red>Sistem senjata legendaris belum aktif.</red>"));
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("gui") || args[0].equalsIgnoreCase("menu") || args[0].equalsIgnoreCase("armory")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(mm.deserialize("<gray>Gunakan: <white>/weapon give <pemain> <id></white> atau <white>/weapon list</white></gray>"));
                return true;
            }
            new WeaponArmoryGUI(plugin, player, false).open();
            return true;
        }

        if (args[0].equalsIgnoreCase("info")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(mm.deserialize("<gray>Gunakan: <white>/weapon give <pemain> <id></white> atau <white>/weapon list</white></gray>"));
                return true;
            }
            ItemStack hand = player.getInventory().getItemInMainHand();
            LegendaryWeaponDef def = wm.identifyWeaponForVisualCombat(hand).orElse(null);
            if (def == null) {
                player.sendMessage(mm.deserialize("<#f5c542>Senjata</#f5c542> <dark_gray>·</dark_gray> <gray>Pegang senjata legendaris untuk melihat info, atau buka <white>/weapon</white> untuk Armory GUI.</gray>"));
                return true;
            }
            int kills = wm.getWeaponKills(hand);
            player.sendMessage(mm.deserialize("<#f5c542><bold>INFO SENJATA</bold></#f5c542> <dark_gray>·</dark_gray> " + def.displayName()));
            player.sendMessage(mm.deserialize(" <gray>Elemen:</gray> <white>" + def.element().name() + "</white> <dark_gray>|</dark_gray> <gray>Tahap:</gray> <aqua>Stage " + def.stage() + "</aqua> <dark_gray>|</dark_gray> <gray>Kill:</gray> <white>" + kills + "</white>"));
            player.sendMessage(mm.deserialize(" <yellow>Klik Kanan:</yellow> <white>" + def.skill1Name() + "</white> <gray>(" + def.skill1CooldownSec() + " dtk)</gray>"));
            if (def.hasUltimateUnlocked()) {
                player.sendMessage(mm.deserialize(" <gold>Shift + Klik Kanan:</gold> <white>" + def.skill2Name() + "</white> <gray>(" + def.skill2CooldownSec() + " dtk)</gray>"));
                player.sendMessage(mm.deserialize(" <light_purple>Shift + Klik Kiri:</light_purple> <white>Forbidden Art</white> <gray>(Ultimate)</gray>"));
            } else if (def.canEvolve()) {
                player.sendMessage(mm.deserialize(" <light_purple>Syarat Evolusi:</light_purple> <white>Lv." + def.requiredEvoLevel() + " & " + def.requiredEvoKills() + " Kill</white> <gray>(/weapon evolve)</gray>"));
            }
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "aura" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(mm.deserialize("<red>Hanya pemain di dalam game yang dapat mengatur aura senjata.</red>"));
                    return true;
                }
                boolean enabled = wm.toggleLivingAura(player.getUniqueId());
                player.sendMessage(mm.deserialize(enabled
                        ? "<#f5c542>Aura Senjata</#f5c542> <dark_gray>·</dark_gray> <green>Aura senjata hidup <bold>AKTIF</bold>.</green>"
                        : "<#f5c542>Aura Senjata</#f5c542> <dark_gray>·</dark_gray> <yellow>Aura senjata hidup <bold>NONAKTIF</bold>.</yellow>"));
                return true;
            }
            case "evolve" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(mm.deserialize("<red>Hanya pemain di dalam game yang dapat mengevolusi senjata.</red>"));
                    return true;
                }
                boolean force = args.length >= 2 && args[1].equalsIgnoreCase("force") && player.hasPermission(Permissions.ADMIN);
                wm.tryEvolveHeldWeapon(player, force);
                return true;
            }
            case "list" -> {
                sender.sendMessage(mm.deserialize("<#f5c542><bold>Katalog Senjata Legendaris Apexsions</bold></#f5c542> <gray>(" + wm.getAllWeapons().size() + " model)</gray>"));
                StringBuilder sb = new StringBuilder();
                for (LegendaryWeaponDef def : wm.getAllWeapons()) {
                    if (!sb.isEmpty()) sb.append("<dark_gray>, </dark_gray>");
                    sb.append("<white>").append(def.id()).append("</white><gray>[S").append(def.stage()).append("]</gray>");
                }
                sender.sendMessage(mm.deserialize(sb.toString()));
                return true;
            }
            case "give" -> {
                if (!sender.hasPermission(Permissions.ADMIN)) {
                    sender.sendMessage(mm.deserialize("<red>Kamu tidak memiliki izin admin untuk memberikan senjata.</red>"));
                    return true;
                }
                if (args.length < 3) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/weapon give <pemain> <id_senjata></white></gray>"));
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    sender.sendMessage(mm.deserialize("<red>Pemain <white><target></white> sedang offline.</red>",
                            Placeholder.unparsed("target", args[1])));
                    return true;
                }
                ItemStack item = wm.createBestWeaponItem(args[2]);
                if (item == null) {
                    sender.sendMessage(mm.deserialize("<red>ID senjata tidak ditemukan. Gunakan <white>/weapon</white> atau <white>/weapon list</white>.</red>"));
                    return true;
                }
                Map<Integer, ItemStack> leftover = target.getInventory().addItem(item);
                if (!leftover.isEmpty()) {
                    leftover.values().forEach(rem -> target.getWorld().dropItemNaturally(target.getLocation(), rem));
                }
                sender.sendMessage(mm.deserialize("<#f5c542>Senjata</#f5c542> <dark_gray>·</dark_gray> <green>Berhasil memberikan <white><id></white> ke <white><target></white>.</green>",
                        Placeholder.unparsed("id", args[2]),
                        Placeholder.unparsed("target", target.getName())));
                target.sendMessage(mm.deserialize("<#f5c542>Senjata</#f5c542> <dark_gray>·</dark_gray> <green>Kamu menerima senjata legendaris baru!</green>"));
                return true;
            }
            default -> {
                sender.sendMessage(mm.deserialize("<#f5c542>Senjata</#f5c542> <dark_gray>·</dark_gray> <gray>Gunakan: <white>/weapon [gui|info|evolve|aura|list|give]</white></gray>"));
                return true;
            }
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        LegendaryWeaponManager wm = plugin.getLegendaryWeaponManager();
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : List.of("gui", "info", "evolve", "aura", "list", "give")) {
                if (s.equals("give") && !sender.hasPermission(Permissions.ADMIN)) continue;
                if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("evolve") && sender.hasPermission(Permissions.ADMIN)) {
            if ("force".startsWith(args[1].toLowerCase(Locale.ROOT))) {
                out.add("force");
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give") && sender.hasPermission(Permissions.ADMIN)) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    out.add(p.getName());
                }
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give") && sender.hasPermission(Permissions.ADMIN) && wm != null) {
            String pref = args[2].toLowerCase(Locale.ROOT);
            for (LegendaryWeaponDef def : wm.getAllWeapons()) {
                if (def.id().startsWith(pref)) out.add(def.id());
            }
        }
        return out;
    }
}
