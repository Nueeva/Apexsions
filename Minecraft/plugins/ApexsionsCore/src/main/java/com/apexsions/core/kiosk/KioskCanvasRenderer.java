package com.apexsions.core.kiosk;

import com.apexsions.core.kiosk.KioskBoardSpec.KioskCard;
import com.apexsions.core.kiosk.KioskBoardSpec.KioskTab;
import com.apexsions.core.kiosk.KioskBoardSpec.KioskView;
import com.apexsions.core.kiosk.KioskGeometry.Hitbox;
import com.apexsions.core.kiosk.KioskGeometry.Rect;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Obsidian-Gold async Graphics2D renderer for the 512x384 (4x3) WorldKioskEngine.
 * Uses strict per-field ellipsis clipping so text never overflows card/column bounds.
 */
public final class KioskCanvasRenderer {

    private static final Color COL_BG_TOP = new Color(0x0D, 0x10, 0x17);
    private static final Color COL_BG_BOT = new Color(0x13, 0x19, 0x24);
    private static final Color COL_PANEL = new Color(0x16, 0x1C, 0x27);
    private static final Color COL_CARD = new Color(0x1C, 0x24, 0x33);
    private static final Color COL_CARD_WELL = new Color(0x10, 0x15, 0x20);
    private static final Color COL_BORDER = new Color(0x36, 0x43, 0x59);
    private static final Color COL_GOLD = new Color(0xC9, 0xA4, 0x5C);
    private static final Color COL_GOLD_HI = new Color(0xF5, 0xC5, 0x42);
    private static final Color COL_TEXT = new Color(0xF4, 0xEF, 0xE6);
    private static final Color COL_MUTED = new Color(0x94, 0xA3, 0xB8);
    private static final Color COL_DISABLED = new Color(0x47, 0x55, 0x69);

    private static final Font FONT_TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 16);
    private static final Font FONT_SUB = new Font(Font.SANS_SERIF, Font.PLAIN, 10);
    private static final Font FONT_TAB = new Font(Font.SANS_SERIF, Font.BOLD, 11);
    private static final Font FONT_CARD_TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 11);
    private static final Font FONT_CARD_SUB = new Font(Font.SANS_SERIF, Font.PLAIN, 9);
    private static final Font FONT_PRICE = new Font(Font.SANS_SERIF, Font.BOLD, 10);
    private static final Font FONT_DETAIL_TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 15);
    private static final Font FONT_DETAIL_BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 10);
    private static final Font FONT_BTN = new Font(Font.SANS_SERIF, Font.BOLD, 10);

    private KioskCanvasRenderer() {}

    public static byte[][] renderTiles(
            @NotNull KioskView view,
            @NotNull List<Hitbox> hitboxes,
            @Nullable String hoveredHitboxId,
            boolean bedrockViewer,
            @Nullable String statusToast
    ) {
        BufferedImage img = new BufferedImage(KioskBoardSpec.BOARD_WIDTH, KioskBoardSpec.BOARD_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // Background + outer obsidian-gold frame
            g.setPaint(new GradientPaint(0, 0, COL_BG_TOP, 0, KioskBoardSpec.BOARD_HEIGHT, COL_BG_BOT));
            g.fillRect(0, 0, KioskBoardSpec.BOARD_WIDTH, KioskBoardSpec.BOARD_HEIGHT);
            g.setColor(COL_GOLD);
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(4, 4, KioskBoardSpec.BOARD_WIDTH - 9, KioskBoardSpec.BOARD_HEIGHT - 9, 12, 12);

            drawHeader(g, view, hoveredHitboxId);
            drawTabs(g, view, hitboxes, hoveredHitboxId);

            KioskCard detail = view.focusedDetail();
            if (detail != null) {
                drawDetailView(g, detail, hitboxes, hoveredHitboxId, bedrockViewer);
            } else {
                drawGridView(g, view, hoveredHitboxId, bedrockViewer);
            }

            drawFooter(g, view, hoveredHitboxId, statusToast);
        } finally {
            g.dispose();
        }
        return sliceToTiles(img);
    }

    private static void drawHeader(Graphics2D g, KioskView view, @Nullable String hoveredId) {
        g.setColor(COL_PANEL);
        g.fillRoundRect(14, 12, 484, 34, 8, 8);
        g.setColor(COL_BORDER);
        g.setStroke(new BasicStroke(1f));
        g.drawRoundRect(14, 12, 484, 34, 8, 8);

        g.setColor(COL_GOLD_HI);
        g.fillRect(22, 19, 3, 20);

        g.setFont(FONT_TITLE);
        g.setColor(COL_TEXT);
        g.drawString(ellipsis(g.getFontMetrics(), view.title(), 330), 32, 29);

        g.setFont(FONT_SUB);
        g.setColor(COL_MUTED);
        g.drawString(ellipsis(g.getFontMetrics(), view.subtitle(), 330), 32, 41);

        drawButton(g, KioskGeometry.CLASSIC_MENU_RECT, "Menu", "btn:classic".equals(hoveredId), COL_BORDER, COL_TEXT, true);
        drawButton(g, KioskGeometry.CLOSE_RECT, "Tutup", "btn:close".equals(hoveredId), new Color(0x7F, 0x1D, 0x1D), COL_TEXT, true);
    }

    private static void drawTabs(Graphics2D g, KioskView view, List<Hitbox> hitboxes, @Nullable String hoveredId) {
        for (Hitbox hb : hitboxes) {
            if (hb.kind() != KioskGeometry.HitboxKind.TAB || hb.targetId() == null) continue;
            KioskTab tab = findTab(view.tabs(), hb.targetId());
            if (tab == null) continue;
            boolean active = tab.id().equals(view.activeTabId());
            boolean hover = hb.id().equals(hoveredId);
            Rect r = hb.bounds();

            Color fill = active ? new Color(0x23, 0x2C, 0x3F) : COL_PANEL;
            Color stroke = hover ? COL_GOLD_HI : (active ? new Color(tab.accentRgb()) : COL_BORDER);
            g.setColor(fill);
            g.fillRoundRect(r.x(), r.y(), r.w(), r.h(), 7, 7);
            g.setColor(stroke);
            g.setStroke(new BasicStroke(active || hover ? 2f : 1f));
            g.drawRoundRect(r.x(), r.y(), r.w(), r.h(), 7, 7);

            if (active) {
                g.setColor(new Color(tab.accentRgb()));
                g.fillRect(r.x() + 10, r.y() + r.h() - 3, Math.max(8, r.w() - 20), 3);
            }

            g.setFont(FONT_TAB);
            g.setColor(active || hover ? COL_TEXT : COL_MUTED);
            String label = ellipsis(g.getFontMetrics(), tab.label(), r.w() - 12);
            int tw = g.getFontMetrics().stringWidth(label);
            g.drawString(label, r.x() + (r.w() - tw) / 2, r.y() + 19);
        }
    }

    private static void drawGridView(Graphics2D g, KioskView view, @Nullable String hoveredId, boolean bedrockViewer) {
        List<KioskCard> cards = view.pageCards();
        int count = Math.min(6, cards.size());
        if (count == 0) {
            g.setFont(FONT_TITLE);
            g.setColor(COL_MUTED);
            String empty = "Belum ada item pada tab ini.";
            int ew = g.getFontMetrics().stringWidth(empty);
            g.drawString(empty, (KioskBoardSpec.BOARD_WIDTH - ew) / 2, 218);
            return;
        }
        for (int i = 0; i < count; i++) {
            KioskCard c = cards.get(i);
            Rect r = KioskGeometry.gridCardRect(i);
            Rect iconR = KioskGeometry.iconRectForCard(r);
            Rect textR = KioskGeometry.textRectForCard(r);
            boolean hover = ("card:" + c.id()).equals(hoveredId);
            Color accent = new Color(c.accentRgb());

            g.setColor(hover ? new Color(0x25, 0x2F, 0x42) : COL_CARD);
            g.fillRoundRect(r.x(), r.y(), r.w(), r.h(), 8, 8);
            g.setColor(hover ? COL_GOLD_HI : COL_BORDER);
            g.setStroke(new BasicStroke(hover ? 2f : 1f));
            g.drawRoundRect(r.x(), r.y(), r.w(), r.h(), 8, 8);

            // Top showcase well (reserved for Java ItemDisplay at Z=+0.06 or Bedrock 2D emblem)
            g.setColor(COL_CARD_WELL);
            g.fillRoundRect(iconR.x(), iconR.y(), iconR.w(), iconR.h(), 6, 6);
            g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 120));
            g.setStroke(new BasicStroke(1f));
            g.drawRoundRect(iconR.x(), iconR.y(), iconR.w(), iconR.h(), 6, 6);

            if (bedrockViewer || c.previewItem() == null) {
                draw2DEmblem(g, iconR, c.title(), accent);
            }

            if (c.badge() != null && !c.badge().isBlank()) {
                g.setFont(FONT_CARD_SUB);
                String b = ellipsis(g.getFontMetrics(), c.badge(), iconR.w() - 10);
                int bw = g.getFontMetrics().stringWidth(b) + 8;
                g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 210));
                g.fillRoundRect(iconR.x() + iconR.w() - bw - 3, iconR.y() + 3, bw, 13, 4, 4);
                g.setColor(COL_BG_TOP);
                g.drawString(b, iconR.x() + iconR.w() - bw + 1, iconR.y() + 13);
            }

            // Bottom text area (strictly separated from iconRect)
            g.setFont(FONT_CARD_TITLE);
            g.setColor(COL_TEXT);
            g.drawString(ellipsis(g.getFontMetrics(), c.title(), textR.w()), textR.x(), textR.y() + 12);

            g.setFont(FONT_CARD_SUB);
            g.setColor(COL_MUTED);
            g.drawString(ellipsis(g.getFontMetrics(), c.subtitle(), textR.w()), textR.x(), textR.y() + 26);

            g.setFont(FONT_PRICE);
            g.setColor(hover ? COL_GOLD_HI : COL_GOLD);
            g.drawString(ellipsis(g.getFontMetrics(), c.priceLine(), textR.w()), textR.x(), textR.y() + 42);
        }
    }

    private static void drawDetailView(
            Graphics2D g,
            KioskCard detail,
            List<Hitbox> hitboxes,
            @Nullable String hoveredId,
            boolean bedrockViewer
    ) {
        Color accent = new Color(detail.accentRgb());
        Rect left = KioskGeometry.DETAIL_SHOWCASE_RECT;
        Rect right = KioskGeometry.DETAIL_INFO_RECT;

        // Left showcase box
        g.setColor(COL_CARD_WELL);
        g.fillRoundRect(left.x(), left.y(), left.w(), left.h(), 10, 10);
        g.setColor(accent);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(left.x(), left.y(), left.w(), left.h(), 10, 10);
        if (bedrockViewer || detail.previewItem() == null) {
            draw2DEmblem(g, new Rect(left.x() + 26, left.y() + 46, left.w() - 52, 104), detail.title(), accent);
        }
        if (detail.badge() != null && !detail.badge().isBlank()) {
            g.setFont(FONT_TAB);
            String badge = ellipsis(g.getFontMetrics(), detail.badge(), left.w() - 24);
            int bw = g.getFontMetrics().stringWidth(badge) + 14;
            g.setColor(accent);
            g.fillRoundRect(left.x() + (left.w() - bw) / 2, left.y() + left.h() - 28, bw, 18, 6, 6);
            g.setColor(COL_BG_TOP);
            g.drawString(badge, left.x() + (left.w() - bw) / 2 + 7, left.y() + left.h() - 15);
        }

        // Right info panel
        g.setColor(COL_PANEL);
        g.fillRoundRect(right.x(), right.y(), right.w(), right.h(), 10, 10);
        g.setColor(COL_BORDER);
        g.setStroke(new BasicStroke(1f));
        g.drawRoundRect(right.x(), right.y(), right.w(), right.h(), 10, 10);

        int tx = right.x() + 14;
        int maxW = right.w() - 28;
        g.setFont(FONT_DETAIL_TITLE);
        g.setColor(COL_TEXT);
        g.drawString(ellipsis(g.getFontMetrics(), detail.title(), maxW), tx, right.y() + 26);

        g.setFont(FONT_CARD_SUB);
        g.setColor(accent);
        g.drawString(ellipsis(g.getFontMetrics(), detail.subtitle(), maxW), tx, right.y() + 42);

        g.setColor(COL_BORDER);
        g.drawLine(tx, right.y() + 52, right.x() + right.w() - 14, right.y() + 52);

        g.setFont(FONT_DETAIL_BODY);
        g.setColor(COL_TEXT);
        int lineY = right.y() + 70;
        for (String line : detail.detailLines()) {
            if (lineY > right.y() + right.h() - 34) break;
            g.drawString(ellipsis(g.getFontMetrics(), line, maxW), tx, lineY);
            lineY += 16;
        }

        g.setFont(FONT_TAB);
        g.setColor(COL_GOLD_HI);
        g.drawString(ellipsis(g.getFontMetrics(), detail.priceLine(), maxW), tx, right.y() + right.h() - 14);

        // Buttons
        drawButton(g, KioskGeometry.DETAIL_BACK_RECT, "< Kembali", "detail:back".equals(hoveredId), COL_BORDER, COL_TEXT, true);
        Hitbox primaryHb = findHitboxById(hitboxes, "detail:primary");
        if (primaryHb != null) {
            drawButton(g, primaryHb.bounds(), detail.primaryLabel(), "detail:primary".equals(hoveredId),
                    detail.primaryEnabled() ? new Color(0x14, 0x53, 0x2D) : COL_DISABLED, COL_TEXT, detail.primaryEnabled());
        }
        Hitbox secondaryHb = findHitboxById(hitboxes, "detail:secondary");
        if (secondaryHb != null && detail.secondaryLabel() != null) {
            drawButton(g, secondaryHb.bounds(), detail.secondaryLabel(), "detail:secondary".equals(hoveredId),
                    detail.secondaryEnabled() ? new Color(0x1E, 0x3A, 0x8A) : COL_DISABLED, COL_TEXT, detail.secondaryEnabled());
        }
    }

    private static void drawFooter(Graphics2D g, KioskView view, @Nullable String hoveredId, @Nullable String statusToast) {
        if (view.focusedDetail() == null && view.totalPages() > 1) {
            if (view.page() > 0) {
                drawButton(g, KioskGeometry.PREV_RECT, "< Sebelumnya", "btn:prev".equals(hoveredId), COL_BORDER, COL_TEXT, true);
            }
            if (view.page() + 1 < view.totalPages()) {
                drawButton(g, KioskGeometry.NEXT_RECT, "Lanjut >", "btn:next".equals(hoveredId), COL_BORDER, COL_TEXT, true);
            }
        }
        String hint = statusToast != null && !statusToast.isBlank()
                ? statusToast
                : (view.focusedDetail() == null && view.totalPages() > 1
                        ? "Hal " + (view.page() + 1) + "/" + view.totalPages() + "  |  " + safeHint(view.footerHint())
                        : safeHint(view.footerHint()));
        g.setFont(FONT_SUB);
        g.setColor(statusToast != null && !statusToast.isBlank() ? COL_GOLD_HI : COL_MUTED);
        String clipped = ellipsis(g.getFontMetrics(), hint, 290);
        int hw = g.getFontMetrics().stringWidth(clipped);
        g.drawString(clipped, (KioskBoardSpec.BOARD_WIDTH - hw) / 2, 367);
    }

    private static String safeHint(@Nullable String hint) {
        return (hint == null || hint.isBlank()) ? KioskBoardSpec.DEFAULT_HINT : hint;
    }

    private static void drawButton(Graphics2D g, Rect r, String label, boolean hover, Color baseFill, Color textCol, boolean enabled) {
        Color fill = enabled ? (hover ? baseFill.brighter() : baseFill) : new Color(0x1F, 0x29, 0x37);
        g.setColor(fill);
        g.fillRoundRect(r.x(), r.y(), r.w(), r.h(), 6, 6);
        g.setColor(hover && enabled ? COL_GOLD_HI : (enabled ? COL_GOLD : COL_DISABLED));
        g.setStroke(new BasicStroke(hover && enabled ? 2f : 1f));
        g.drawRoundRect(r.x(), r.y(), r.w(), r.h(), 6, 6);

        g.setFont(FONT_BTN);
        g.setColor(enabled ? textCol : COL_MUTED);
        String s = ellipsis(g.getFontMetrics(), label, r.w() - 10);
        int sw = g.getFontMetrics().stringWidth(s);
        g.drawString(s, r.x() + (r.w() - sw) / 2, r.y() + (r.h() + 8) / 2);
    }

    private static void draw2DEmblem(Graphics2D g, Rect box, String title, Color accent) {
        int s = Math.max(18, Math.min(box.w(), box.h()) - 14);
        int cx = box.centerX() - s / 2;
        int cy = box.centerY() - s / 2;
        g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 60));
        g.fillOval(cx - 4, cy - 4, s + 8, s + 8);
        g.setColor(accent);
        g.fillOval(cx, cy, s, s);
        g.setColor(COL_BG_TOP);
        g.setStroke(new BasicStroke(2f));
        g.drawOval(cx + 2, cy + 2, s - 4, s - 4);
        String mono = title.isBlank() ? "A" : title.substring(0, 1).toUpperCase();
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(12, s / 2)));
        int mw = g.getFontMetrics().stringWidth(mono);
        g.drawString(mono, box.centerX() - mw / 2, box.centerY() + s / 6);
    }

    private static @Nullable KioskTab findTab(List<KioskTab> tabs, String id) {
        for (KioskTab t : tabs) {
            if (t.id().equals(id)) return t;
        }
        return null;
    }

    private static @Nullable Hitbox findHitboxById(List<Hitbox> hitboxes, String id) {
        for (Hitbox h : hitboxes) {
            if (h.id().equals(id)) return h;
        }
        return null;
    }

    static @NotNull String ellipsis(@NotNull FontMetrics fm, @NotNull String text, int maxPx) {
        if (maxPx <= 8 || text.isEmpty()) return "";
        if (fm.stringWidth(text) <= maxPx) return text;
        String dots = "..";
        int end = text.length();
        while (end > 0 && fm.stringWidth(text.substring(0, end) + dots) > maxPx) {
            end--;
        }
        return end <= 0 ? "" : text.substring(0, end) + dots;
    }

    public static byte[][] sliceToTiles(@NotNull BufferedImage img) {
        byte[][] tiles = new byte[KioskBoardSpec.TOTAL_TILES][KioskBoardSpec.TILE_PX * KioskBoardSpec.TILE_PX];
        for (int row = 0; row < KioskBoardSpec.BOARD_ROWS; row++) {
            for (int col = 0; col < KioskBoardSpec.BOARD_COLS; col++) {
                int idx = row * KioskBoardSpec.BOARD_COLS + col;
                byte[] out = tiles[idx];
                int ox = col * KioskBoardSpec.TILE_PX;
                int oy = row * KioskBoardSpec.TILE_PX;
                for (int y = 0; y < KioskBoardSpec.TILE_PX; y++) {
                    int rowOff = y * KioskBoardSpec.TILE_PX;
                    for (int x = 0; x < KioskBoardSpec.TILE_PX; x++) {
                        out[rowOff + x] = KioskMapPalette.matchColor(img.getRGB(ox + x, oy + y));
                    }
                }
            }
        }
        return tiles;
    }

    /** Returns tile indices 0..11 whose map byte arrays differ from {@code prev}. */
    public static @NotNull List<Integer> diffDirtyTiles(byte @Nullable [][] prev, byte @NotNull [][] next) {
        List<Integer> dirty = new ArrayList<>();
        for (int i = 0; i < KioskBoardSpec.TOTAL_TILES; i++) {
            if (prev == null || prev.length <= i || prev[i] == null || !java.util.Arrays.equals(prev[i], next[i])) {
                dirty.add(i);
            }
        }
        return dirty;
    }
}
