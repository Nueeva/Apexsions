package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreAPI;
import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.PlayerFishingStats;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * V6.0 3-Layer Progressive Fishing Guide:
 * - Layer 1: Clean 3-row Hub (/fish) with MULAI / UPGRADE / ENDGAME zones.
 * - Layer 2: Interactive Native Modal Dialog (/fish guide [1..4]) + 4-step one-time Toast onboarding.
 * - Layer 3: Full visual searchable Codex at https://web.apexsions.com/guide/fishing.
 */
public class FishingGuideService {

    public static final String WEB_CODEX_URL = "https://web.apexsions.com/guide/fishing";

    public static final int STEP_CAST = 0;      // Bit 0: Pertama melempar kail / buka panduan
    public static final int STEP_CATCH = 1;     // Bit 1: Tangkapan ikan pertama
    public static final int STEP_SELL_GUT = 2;  // Bit 2: Pertama jual atau potong ikan jadi Entropy
    public static final int STEP_UPGRADE = 3;   // Bit 3: Pertama beli/pasang skill, augment, atau joran

    private static final int VETERAN_CATCH_THRESHOLD = 10;

    private final @Nullable ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public FishingGuideService(@Nullable ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    public static @NotNull String chapterTitle(int chapter) {
        return switch (chapter) {
            case 1 -> "<#38bdf8><bold>Bab 1 · Mulai & 4 Minigame</bold></#38bdf8>";
            case 2 -> "<#fb923c><bold>Bab 2 · Air, Lava & Void</bold></#fb923c>";
            case 3 -> "<#c084fc><bold>Bab 3 · Entropy, Skill & Augment</bold></#c084fc>";
            case 4 -> "<#facc15><bold>Bab 4 · Radar, Armor, Trap & Totem</bold></#facc15>";
            default -> "<#38bdf8><bold>Panduan Memancing 3D Apexsions</bold></#38bdf8>";
        };
    }

    public static @NotNull List<String> chapterLines(int chapter) {
        return switch (chapter) {
            case 1 -> List.of(
                    "<white>Alur Cepat Pemula:</white>",
                    "<gray>1. Ambil joran di <yellow>/fish shop</yellow> lalu ke kolam <aqua>/fishingarea</aqua>.</gray>",
                    "<gray>2. Lempar kail ke air! Saat ikan menyambar, ikuti <gold>1 dari 4 Minigame</gold>:</gray>",
                    "<aqua>• Bar Balance:</aqua> <gray>Tahan/klik agar ikan tetap di dalam kotak.</gray>",
                    "<red>• Reel Tension:</red> <gray>Lepas saat tali memerah, tarik saat hijau.</gray>",
                    "<green>• Timing Zone:</green> <gray>Klik tepat saat jarum melintasi zona target.</gray>",
                    "<light_purple>• Direction Dance:</light_purple> <gray>Tekan tombol WASD sesuai panah di layar.</gray>",
                    "<gray>Tip: Rank <gold>Ascendant+</gold> bisa memakai Auto-Catch (<white>/autofish</white>).</gray>"
            );
            case 2 -> List.of(
                    "<white>Tiga Perairan & 48 Spesies 3D:</white>",
                    "<aqua>• Air (Overworld):</aqua> <gray>36 ikan 3D (Sungai, Pantai, Laut Dalam).</gray>",
                    "<#fb923c>• Lava (Nether):</#fb923c> <gray>6 ikan magma (Ember Guppy hingga Inferno Leviathan).</gray>",
                    "<#c084fc>• Void (The End):</#c084fc> <gray>6 ikan kosmik (Chorus Minnow hingga Abyssal Void Dragon).</gray>",
                    "<gray>Gunakan joran/augment khusus seperti <gold>LavaProof</gold> atau <light_purple>VoidCaller</light_purple></gray>",
                    "<gray>dan lempar <yellow>Chum Bait</yellow> (<white>/fish bait</white>) untuk memicu Spot langka!</gray>"
            );
            case 3 -> List.of(
                    "<white>Ubah Hasil Tangkapan Menjadi Kekuatan:</white>",
                    "<light_purple>• Potong Ikan (/fish gut):</light_purple> <gray>Ubah ikan jadi mata uang <light_purple>Entropy</light_purple>.</gray>",
                    "<aqua>• 6 Skill Permanen (/fish skills):</aqua> <gray>Naikkan XP, Luck, Bobot, Harga & Entropy.</gray>",
                    "<gold>• 8 Batu Augment (/fish augment):</gold> <gray>Pasang hingga 3 batu pasif di joranmu.</gray>",
                    "<#f59e0b>• Timbangan (/fish scales):</#f59e0b> <gray>Taruhkan bobot ikan 1x untuk peluang x4.0!</gray>",
                    "<yellow>• Primadona & Kontrak (/fish delivery):</yellow> <gray>Bonus jual <gold>1.5x</gold> setiap 6 jam.</gray>"
            );
            case 4 -> List.of(
                    "<white>Peralatan Endgame & Aura Komunitas:</white>",
                    "<aqua>• Fishfinder Radar (/fish gear):</aqua> <gray>Klik kanan kompas radar untuk pindai</gray>",
                    "<gray>  bioma, Spot Chum, Totem, Surge, dan ikan Primadona 1.5x.</gray>",
                    "<aqua>• Set Armor Nelayan (4 pcs):</aqua> <gray>Full set memberi +25% Luck, +18% Bobot,</gray>",
                    "<gray>  +20% Entropy, dan +15% XP memancing.</gray>",
                    "<gold>• Perangkap Ikan (/fish trap):</gold> <gray>Taruh barrel di air/lava untuk hasil pasif 0-lag.</gray>",
                    "<yellow>• Fishing Totem (3 Blok):</yellow> <gray>Tumpuk <gold>Gold/Diamond Block</gold> →</gray>",
                    "<gray>  <aqua>Prismarine/Sea Lantern</aqua> → <yellow>Lantern/Beacon</yellow>, lalu <gold>Shift+Klik Kanan</gold> pakai joran!</gray>"
            );
            default -> List.of(
                    "<gray>Pilih bab panduan di bawah atau buka <aqua>Codex Visual Web</aqua></gray>",
                    "<gray>untuk melihat daftar filter lengkap <white>48 ikan 3D</white> & <white>15 joran</white>.</gray>"
            );
        };
    }

    public static @NotNull String stepTitle(int stepBit) {
        return switch (stepBit) {
            case STEP_CAST -> "<#38bdf8>Langkah 1/4 · Lempar Kail!</#38bdf8>";
            case STEP_CATCH -> "<green>Langkah 2/4 · Tangkapan Pertama!</green>";
            case STEP_SELL_GUT -> "<light_purple>Langkah 3/4 · Jual atau Entropy!</light_purple>";
            case STEP_UPGRADE -> "<gold>Langkah 4/4 · Upgrade Joran!</gold>";
            default -> "<#f5c542>Tips Memancing</#f5c542>";
        };
    }

    public static @NotNull String stepDesc(int stepBit) {
        return switch (stepBit) {
            case STEP_CAST -> "<gray>Tunggu cipratan, lalu ikuti minigame! Ketik /fish guide kapan saja.</gray>";
            case STEP_CATCH -> "<gray>Jual ikan di /fish sell atau potong jadi Entropy di /fish gut.</gray>";
            case STEP_SELL_GUT -> "<gray>Pakai Entropy untuk naikkan skill di /fish skills atau /fish augment.</gray>";
            case STEP_UPGRADE -> "<gray>Mantap! Cek /fish delivery (1.5x) & Codex Web untuk 48 ikan 3D.</gray>";
            default -> "<gray>Ketik /fish guide untuk membuka panduan.</gray>";
        };
    }

    public void openGuideMenu(@NotNull Player player) {
        Runnable chatFallback = () -> sendChatGuideMenu(player);
        try {
            ApexsionsCoreAPI api = ApexsionsCoreProvider.get();
            if (api != null) {
                List<ApexsionsCoreAPI.DialogButton> buttons = List.of(
                        new ApexsionsCoreAPI.DialogButton(
                                "<#38bdf8>1 · Mulai & Minigame</#38bdf8>",
                                "<gray>Alur pemula & 4 mode minigame</gray>",
                                () -> openChapter(player, 1),
                                null
                        ),
                        new ApexsionsCoreAPI.DialogButton(
                                "<#fb923c>2 · Air, Lava & Void</#fb923c>",
                                "<gray>48 spesies 3D & Chum Spot</gray>",
                                () -> openChapter(player, 2),
                                null
                        ),
                        new ApexsionsCoreAPI.DialogButton(
                                "<#c084fc>3 · Entropy & Upgrade</#c084fc>",
                                "<gray>Potong ikan, 6 skill, 8 augment</gray>",
                                () -> openChapter(player, 3),
                                null
                        ),
                        new ApexsionsCoreAPI.DialogButton(
                                "<#facc15>4 · Radar, Armor & Totem</#facc15>",
                                "<gray>Gear endgame & resep totem</gray>",
                                () -> openChapter(player, 4),
                                null
                        ),
                        new ApexsionsCoreAPI.DialogButton(
                                "<green><bold>Buka Codex Visual Web</bold></green>",
                                "<gray>Filter 48 ikan 3D & 15 joran di browser</gray>",
                                null,
                                WEB_CODEX_URL
                        )
                );
                api.showMultiActionDialog(
                        player,
                        "<#38bdf8><bold>Panduan Memancing 3D Apexsions</bold></#38bdf8>",
                        chapterLines(0),
                        new ItemStack(Material.KNOWLEDGE_BOOK),
                        buttons,
                        2,
                        chatFallback
                );
                return;
            }
        } catch (Throwable ignored) {}
        chatFallback.run();
    }

    public void openChapter(@NotNull Player player, int chapter) {
        int clamped = Math.max(1, Math.min(4, chapter));
        Runnable chatFallback = () -> sendChatChapter(player, clamped);
        try {
            ApexsionsCoreAPI api = ApexsionsCoreProvider.get();
            if (api != null) {
                api.showNoticeDialog(
                        player,
                        chapterTitle(clamped),
                        chapterLines(clamped),
                        new ItemStack(clamped == 2 ? Material.BLAZE_POWDER : clamped == 3 ? Material.AMETHYST_SHARD : clamped == 4 ? Material.SEA_LANTERN : Material.FISHING_ROD),
                        "<gold>Mengerti</gold>",
                        chatFallback
                );
                player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.8f, 1.1f);
                return;
            }
        } catch (Throwable ignored) {}
        chatFallback.run();
    }

    public boolean tryTriggerStep(@Nullable Player player, int stepBit) {
        if (player == null || plugin == null || plugin.getVaultStorage() == null) {
            return false;
        }
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        if (!shouldTriggerFor(stats, stepBit)) {
            return false;
        }
        stats.markGuideStep(stepBit);
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
        try {
            ApexsionsCoreAPI api = ApexsionsCoreProvider.get();
            if (api != null) {
                Material iconMat = switch (stepBit) {
                    case STEP_CAST -> Material.FISHING_ROD;
                    case STEP_CATCH -> Material.COD;
                    case STEP_SELL_GUT -> Material.AMETHYST_SHARD;
                    default -> Material.NETHER_STAR;
                };
                api.sendToast(player, "task", new ItemStack(iconMat), stepTitle(stepBit), stepDesc(stepBit));
                return true;
            }
        } catch (Throwable ignored) {}
        player.sendMessage(mm.deserialize(stepTitle(stepBit) + " <dark_gray>·</dark_gray> " + stepDesc(stepBit)));
        return true;
    }

    public static boolean shouldTriggerFor(@NotNull PlayerFishingStats stats, int stepBit) {
        if (stepBit < 0 || stepBit > 3) return false;
        if (stats.getTotalFishCaught() >= VETERAN_CATCH_THRESHOLD) {
            return false;
        }
        return !stats.hasGuideStep(stepBit);
    }

    private void sendChatGuideMenu(@NotNull Player player) {
        player.sendMessage(mm.deserialize("<#38bdf8><bold>━━━ Panduan Memancing 3D Apexsions ━━━</bold></#38bdf8>"));
        player.sendMessage(mm.deserialize("<yellow><click:run_command:'/fish guide 1'>[1 · Mulai & Minigame]</click></yellow>  <gold><click:run_command:'/fish guide 2'>[2 · Air, Lava & Void]</click></gold>"));
        player.sendMessage(mm.deserialize("<light_purple><click:run_command:'/fish guide 3'>[3 · Entropy & Upgrade]</click></light_purple>  <aqua><click:run_command:'/fish guide 4'>[4 · Radar, Armor & Totem]</click></aqua>"));
        player.sendMessage(mm.deserialize("<green><bold><click:open_url:'" + WEB_CODEX_URL + "'>▸ Buka Codex Visual Web (" + WEB_CODEX_URL + ")</click></bold></green>"));
    }

    private void sendChatChapter(@NotNull Player player, int chapter) {
        player.sendMessage(mm.deserialize(chapterTitle(chapter)));
        for (String line : chapterLines(chapter)) {
            player.sendMessage(mm.deserialize("  " + line));
        }
        player.sendMessage(mm.deserialize("<gray>Daftar lengkap 48 ikan 3D:</gray> <aqua><click:open_url:'" + WEB_CODEX_URL + "'>" + WEB_CODEX_URL + "</click></aqua>"));
    }
}
