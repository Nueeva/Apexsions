package com.apexsions.core.kiosk;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Public cross-plugin specification for interactive per-player in-world map kiosks.
 * All PacketEvents transport details remain encapsulated inside ApexsionsCore.
 */
public final class KioskBoardSpec {

    public static final int TILE_PX = 128;
    public static final int BOARD_COLS = 4;
    public static final int BOARD_ROWS = 3;
    public static final int BOARD_WIDTH = TILE_PX * BOARD_COLS;   // 512
    public static final int BOARD_HEIGHT = TILE_PX * BOARD_ROWS; // 384
    public static final int TOTAL_TILES = BOARD_COLS * BOARD_ROWS; // 12
    public static final String DEFAULT_HINT = "Klik: Pilih \u00B7 Shift 2x: Tutup";

    private KioskBoardSpec() {}

    public record KioskTab(
            @NotNull String id,
            @NotNull String label,
            int accentRgb
    ) {}

    public record KioskCard(
            @NotNull String id,
            @NotNull String title,
            @NotNull String subtitle,
            @NotNull String priceLine,
            @Nullable String badge,
            int accentRgb,
            @Nullable ItemStack previewItem,
            @NotNull List<String> detailLines,
            @NotNull String primaryLabel,
            @Nullable String secondaryLabel,
            boolean primaryEnabled,
            boolean secondaryEnabled
    ) {}

    public record KioskView(
            @NotNull String title,
            @NotNull String subtitle,
            @NotNull List<KioskTab> tabs,
            @NotNull String activeTabId,
            @NotNull List<KioskCard> pageCards,
            @Nullable KioskCard focusedDetail,
            int page,
            int totalPages,
            @Nullable String footerHint
    ) {}

    public static final class KioskSessionState {
        private volatile String activeTabId;
        private volatile int page;
        private volatile @Nullable String selectedDetailCardId;
        private volatile @Nullable String hoveredHitboxId;
        private volatile @Nullable String statusMessage;
        private volatile long statusExpiresAtMs;

        public KioskSessionState(@NotNull String initialTabId) {
            this.activeTabId = initialTabId;
            this.page = 0;
        }

        public @NotNull String getActiveTabId() {
            return activeTabId;
        }

        public void setActiveTabId(@NotNull String activeTabId) {
            this.activeTabId = activeTabId;
        }

        public int getPage() {
            return page;
        }

        public void setPage(int page) {
            this.page = Math.max(0, page);
        }

        public @Nullable String getSelectedDetailCardId() {
            return selectedDetailCardId;
        }

        public void setSelectedDetailCardId(@Nullable String selectedDetailCardId) {
            this.selectedDetailCardId = selectedDetailCardId;
        }

        public @Nullable String getHoveredHitboxId() {
            return hoveredHitboxId;
        }

        public void setHoveredHitboxId(@Nullable String hoveredHitboxId) {
            this.hoveredHitboxId = hoveredHitboxId;
        }

        public @Nullable String getActiveStatusMessage(long nowMs) {
            String msg = statusMessage;
            if (msg == null || msg.isBlank() || nowMs > statusExpiresAtMs) {
                return null;
            }
            return msg;
        }

        public void setStatusMessage(@Nullable String msg, long durationMs) {
            this.statusMessage = msg;
            this.statusExpiresAtMs = msg == null ? 0L : System.currentTimeMillis() + Math.max(500L, durationMs);
        }
    }

    public interface KioskProvider {
        @NotNull String getKioskId();

        @NotNull KioskView buildView(@NotNull Player player, @NotNull KioskSessionState state);

        /** Invoked on the server main thread when the player activates the detail primary button. */
        void onCardPrimaryAction(@NotNull Player player, @NotNull KioskSessionState state, @NotNull String cardId);

        /** Optional secondary detail action (e.g. Diamond purchase). */
        default void onCardSecondaryAction(@NotNull Player player, @NotNull KioskSessionState state, @NotNull String cardId) {}

        /** Classic chest GUI fallback invoked by the [Menu] button or when PacketEvents is absent. */
        default void onFallbackChestOpen(@NotNull Player player) {}
    }
}
