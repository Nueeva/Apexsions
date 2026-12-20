package com.apexsions.core.ui;

import com.apexsions.core.ApexsionsCorePlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Interactive 36-slot /hud Toggle Menu (V5.5 + V5.6) using the upgraded 4-row painted HUD frame
 * (`U+E406`) on Java RP clients and clean cyan/dark glass fallback on Bedrock & non-RP clients.
 *
 * Row 1 (slots 10..16): Kompas · Jam & Cuaca · Wilayah & Banner · Ikon Saldo · Emoji Chat · Minimalis · Reset
 * Row 2 (slots 19..25): Damage 3D · Toast Popup · Kombo & CD · Musik RPG · Dialog Native · Info/Links · Tutup
 */
public class HudToggleGUI implements InventoryHolder {

    private static final int SIZE = 36;
    // Row 1 — V5.5 HUD & Chat Controls
    private static final int SLOT_COMPASS = 10;
    private static final int SLOT_CLOCK = 11;
    private static final int SLOT_BANNER = 12;
    private static final int SLOT_CURRENCY = 13;
    private static final int SLOT_EMOJI = 14;
    private static final int SLOT_MINIMAL = 15;
    private static final int SLOT_RESET = 16;
    // Row 2 — V5.6 Native Java RPG UX Controls
    private static final int SLOT_DAMAGE_NUMBERS = 19;
    private static final int SLOT_TOASTS = 20;
    private static final int SLOT_COMBAT_BAR = 21;
    private static final int SLOT_MUSIC = 22;
    private static final int SLOT_DIALOGS = 23;
    private static final int SLOT_INFO_LINKS = 24;
    private static final int SLOT_CLOSE = 25;

    private final ApexsionsCorePlugin plugin;
    private final HudPreferenceStore store;
    private final ApexsionsHudManager hudManager;
    private final Player player;
    private final boolean viewerHasPack;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public HudToggleGUI(
            @NotNull ApexsionsCorePlugin plugin,
            @NotNull HudPreferenceStore store,
            @NotNull ApexsionsHudManager hudManager,
            @NotNull Player player
    ) {
        this.plugin = plugin;
        this.store = store;
        this.hudManager = hudManager;
        this.player = player;
        this.viewerHasPack = plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(player.getUniqueId());
        Component title = UiHudGlyphs.buildPaintedMenuTitle(
                "hud",
                "<#1e293b><bold>Pengaturan HUD Apexsions</bold></#1e293b>",
                viewerHasPack
        );
        this.inventory = Bukkit.createInventory(this, SIZE, title);
        render();
    }

    public void open() {
        render();
        player.openInventory(inventory);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.55f, 1.15f);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public void render() {
        inventory.clear();
        ItemStack border = UiHudGlyphs.createMenuFiller(viewerHasPack, Material.CYAN_STAINED_GLASS_PANE);
        ItemStack inner = UiHudGlyphs.createMenuFiller(viewerHasPack, Material.GRAY_STAINED_GLASS_PANE);
        for (int i = 0; i < SIZE; i++) {
            boolean isEdge = i < 9 || i >= 27 || i % 9 == 0 || i % 9 == 8;
            inventory.setItem(i, isEdge ? border : inner);
        }

        HudPreferenceStore.Prefs prefs = store.get(player.getUniqueId());

        // Row 1 — V5.5
        inventory.setItem(SLOT_COMPASS, buildToggleItem(
                Material.COMPASS,
                "<#f5c542><bold>Kompas RPG Atas</bold></#f5c542>",
                prefs.isCompassEnabled(),
                "Menampilkan kompas arah mata angin geser halus di bagian atas layar."
        ));
        inventory.setItem(SLOT_CLOCK, buildToggleItem(
                Material.CLOCK,
                "<aqua><bold>Jam & Cuaca Dunia</bold></aqua>",
                prefs.isClockEnabled(),
                "Menampilkan jam Minecraft (HH:mm) dan ikon cuaca Cerah/Malam/Hujan/Badai."
        ));
        inventory.setItem(SLOT_BANNER, buildToggleItem(
                Material.GOLD_BLOCK,
                "<gold><bold>Wilayah & Banner Pita</bold></gold>",
                prefs.isRegionEnabled() && prefs.isBannerEnabled(),
                "Menampilkan nama wilayah aktif di HUD atas + banner pita saat masuk kerajaan/Boss."
        ));
        inventory.setItem(SLOT_CURRENCY, buildToggleItem(
                Material.EMERALD,
                "<green><bold>Ikon Mata Uang</bold></green>",
                prefs.isCurrencyIconsEnabled(),
                "Menampilkan ikon pixel koin Rp, permata Diamond, dan kristal Entropy di Scoreboard."
        ));
        inventory.setItem(SLOT_EMOJI, buildToggleItem(
                Material.NETHER_STAR,
                "<light_purple><bold>Emoji Pixel Chat</bold></light_purple>",
                prefs.isChatEmojiEnabled(),
                "Mengubah kode seperti :gg:, :fire:, :crown:, :fish: menjadi emoji pixel di chat."
        ));
        inventory.setItem(SLOT_MINIMAL, buildToggleItem(
                Material.FEATHER,
                "<white><bold>Mode Minimalis</bold></white>",
                prefs.isMinimalMode(),
                "Sembunyikan HUD atas, banner, angka damage & bar kombo saat PvP/build."
        ));
        inventory.setItem(SLOT_RESET, makeSimple(
                Material.SPYGLASS,
                "<#fde047><bold>Reset Default</bold></#fde047>",
                List.of("<gray>Aktifkan kembali seluruh 11 fitur HUD & RPG ke bawaan.</gray>", "<yellow>Klik untuk reset</yellow>")
        ));

        // Row 2 — V5.6 Native Java RPG UX
        inventory.setItem(SLOT_DAMAGE_NUMBERS, buildToggleItem(
                Material.IRON_SWORD,
                "<#fb923c><bold>Angka Damage 3D</bold></#fb923c>",
                prefs.isDamageNumbersEnabled(),
                "Menampilkan angka serangan elemen, Crit ✦, Heal & Block melayang di udara."
        ));
        inventory.setItem(SLOT_TOASTS, buildToggleItem(
                Material.MAP,
                "<#c084fc><bold>Notifikasi Toast</bold></#c084fc>",
                prefs.isToastsEnabled(),
                "Kartu notifikasi pojok kanan atas (maks 2 tumpuk, anti-tabrak Scoreboard)."
        ));
        inventory.setItem(SLOT_COMBAT_BAR, buildToggleItem(
                Material.BLAZE_POWDER,
                "<#ef4444><bold>Bar Kombo & Cooldown</bold></#ef4444>",
                prefs.isCombatBarEnabled(),
                "Menampilkan kombo tebasan I·II·III & sisa cooldown skill tepat di atas hotbar."
        ));
        inventory.setItem(SLOT_MUSIC, buildToggleItem(
                Material.MUSIC_DISC_CAT,
                "<#38bdf8><bold>Musik Wilayah & Boss</bold></#38bdf8>",
                prefs.isMusicEnabled(),
                "Musik latar otomatis untuk Lobby, 3 Kerajaan & arena World Boss (60 blok)."
        ));
        inventory.setItem(SLOT_DIALOGS, buildToggleItem(
                Material.WRITABLE_BOOK,
                "<#4ade80><bold>Dialog Popup Native</bold></#4ade80>",
                prefs.isNativeDialogsEnabled(),
                "Jendela popup asli Java 1.21.6+ untuk konfirmasi, panduan & aturan server."
        ));
        inventory.setItem(SLOT_INFO_LINKS, makeSimple(
                Material.BOOK,
                "<#5eead4><bold>Tautan Resmi Server</bold></#5eead4>",
                List.of(
                        "<gray>Website, Webstore, Discord & BlueMap 3D.</gray>",
                        "<gray>Juga tersedia langsung di menu Pause <white>ESC</white>!</gray>",
                        "<yellow>Klik untuk membuka /links</yellow>"
                )
        ));
        inventory.setItem(SLOT_CLOSE, makeSimple(
                Material.BARRIER,
                "<red><bold>Tutup Pengaturan</bold></red>",
                List.of("<gray>Semua perubahan otomatis tersimpan.</gray>")
        ));
    }

    private ItemStack buildToggleItem(Material mat, String title, boolean active, String desc) {
        List<String> lore = new ArrayList<>();
        lore.add("<gray>" + desc + "</gray>");
        lore.add("");
        lore.add(active
                ? "<green><bold>● STATUS: AKTIF</bold></green>"
                : "<red><bold>● STATUS: NONAKTIF</bold></red>");
        lore.add("<yellow>Klik untuk mengubah status</yellow>");
        ItemStack item = makeSimple(mat, title, lore);
        ItemMeta meta = item.getItemMeta();
        if (meta != null && active) {
            meta.setEnchantmentGlintOverride(true);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack makeSimple(Material mat, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + name));
            List<Component> lore = new ArrayList<>(loreLines.size());
            for (String line : loreLines) {
                lore.add(mm.deserialize("<!i>" + line));
            }
            meta.lore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            item.setItemMeta(meta);
        }
        return item;
    }

    public void handleClick(int slot) {
        HudPreferenceStore.Prefs prefs = store.get(player.getUniqueId());
        switch (slot) {
            case SLOT_COMPASS -> prefs.setCompassEnabled(!prefs.isCompassEnabled());
            case SLOT_CLOCK -> prefs.setClockEnabled(!prefs.isClockEnabled());
            case SLOT_BANNER -> {
                boolean next = !(prefs.isRegionEnabled() && prefs.isBannerEnabled());
                prefs.setRegionEnabled(next);
                prefs.setBannerEnabled(next);
            }
            case SLOT_CURRENCY -> prefs.setCurrencyIconsEnabled(!prefs.isCurrencyIconsEnabled());
            case SLOT_EMOJI -> prefs.setChatEmojiEnabled(!prefs.isChatEmojiEnabled());
            case SLOT_MINIMAL -> prefs.setMinimalMode(!prefs.isMinimalMode());
            case SLOT_RESET -> store.reset(player.getUniqueId());
            case SLOT_DAMAGE_NUMBERS -> prefs.setDamageNumbersEnabled(!prefs.isDamageNumbersEnabled());
            case SLOT_TOASTS -> prefs.setToastsEnabled(!prefs.isToastsEnabled());
            case SLOT_COMBAT_BAR -> prefs.setCombatBarEnabled(!prefs.isCombatBarEnabled());
            case SLOT_MUSIC -> {
                boolean nextMusic = !prefs.isMusicEnabled();
                prefs.setMusicEnabled(nextMusic);
                if (!nextMusic && plugin.getAudioManager() != null) {
                    plugin.getAudioManager().stopCurrentTrack(player);
                }
            }
            case SLOT_DIALOGS -> prefs.setNativeDialogsEnabled(!prefs.isNativeDialogsEnabled());
            case SLOT_INFO_LINKS -> {
                player.closeInventory();
                player.performCommand("links");
                return;
            }
            case SLOT_CLOSE -> {
                player.closeInventory();
                return;
            }
            default -> {
                return;
            }
        }
        if (slot != SLOT_RESET) {
            store.saveAsync();
        }
        hudManager.refreshPlayer(player, true);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.25f);
        render();
    }

    public static class GuiListener implements Listener {
        @EventHandler
        public void onClick(InventoryClickEvent event) {
            if (!(event.getInventory().getHolder() instanceof HudToggleGUI gui)) return;
            event.setCancelled(true);
            if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) {
                return;
            }
            gui.handleClick(event.getSlot());
        }

        @EventHandler
        public void onDrag(InventoryDragEvent event) {
            if (event.getInventory().getHolder() instanceof HudToggleGUI) {
                event.setCancelled(true);
            }
        }
    }
}
