package com.apexsions.core.kiosk;

import com.apexsions.core.kiosk.KioskBoardSpec.KioskCard;
import com.apexsions.core.kiosk.KioskBoardSpec.KioskTab;
import com.apexsions.core.kiosk.KioskBoardSpec.KioskView;
import com.apexsions.core.kiosk.KioskGeometry.BoardTransform;
import com.apexsions.core.kiosk.KioskGeometry.Facing;
import com.apexsions.core.kiosk.KioskGeometry.Hitbox;
import com.apexsions.core.kiosk.KioskGeometry.Rect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WorldKioskEngineTest {

    private static KioskView sampleGridView() {
        List<KioskTab> tabs = List.of(
                new KioskTab("rods", "JORAN", 0x38BDF8),
                new KioskTab("bait", "UMPAN", 0x22C55E),
                new KioskTab("bobbers", "PELAMPUNG", 0xC084FC),
                new KioskTab("market", "PASAR", 0xF5C542)
        );
        List<KioskCard> cards = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            cards.add(new KioskCard(
                    "item_" + i,
                    "Joran Samudra " + i,
                    "Level " + (i + 1) * 5,
                    "Rp " + ((i + 1) * 1000),
                    "LV " + (i + 1) * 5,
                    0x38BDF8,
                    null,
                    List.of("Keberuntungan +20%", "Kontrol +0.10"),
                    "Beli (Rupiah)",
                    "Beli (DM)",
                    true,
                    true
            ));
        }
        return new KioskView("Kios Dermaga", "Rp 50,000 | 10 DM", tabs, "rods", cards, null, 0, 2, null);
    }

    @Test
    @DisplayName("Raycast maps center and corners across all 4 cardinal facings and rejects out-of-range/miss")
    void raycastAcrossAllFacings() {
        for (Facing f : Facing.values()) {
            BoardTransform bt = new BoardTransform(10, 66, 10, f);
            double[] center = bt.pixelToWorld(256.0, 192.0, 0.0);
            double eyeX = center[0] + f.nx * 3.0;
            double eyeY = center[1] + f.ny * 3.0;
            double eyeZ = center[2] + f.nz * 3.0;
            int[] hit = bt.raycastToPixel(eyeX, eyeY, eyeZ, -f.nx, -f.ny, -f.nz);
            assertNotNull(hit, "Center ray must hit for facing " + f);
            assertTrue(Math.abs(hit[0] - 256) <= 1 && Math.abs(hit[1] - 192) <= 1, "Expected near (256,192), got " + hit[0] + "," + hit[1]);

            // Corner near top-left (px=16, py=16)
            double[] corner = bt.pixelToWorld(16.0, 16.0, 0.0);
            int[] cornerHit = bt.raycastToPixel(corner[0] + f.nx * 2.5, corner[1], corner[2] + f.nz * 2.5, -f.nx, 0.0, -f.nz);
            assertNotNull(cornerHit, "Top-left corner ray must hit for facing " + f);
            assertTrue(Math.abs(cornerHit[0] - 16) <= 1 && Math.abs(cornerHit[1] - 16) <= 1);

            // Out of range (t > 6.8)
            assertNull(bt.raycastToPixel(center[0] + f.nx * 8.0, center[1], center[2] + f.nz * 8.0, -f.nx, 0.0, -f.nz));

            // Looking from behind
            assertNull(bt.raycastToPixel(center[0] - f.nx * 2.0, center[1], center[2] - f.nz * 2.0, f.nx, 0.0, f.nz));

            // Miss outside board
            double[] outside = bt.pixelToWorld(600.0, 192.0, 0.0);
            assertNull(bt.raycastToPixel(outside[0] + f.nx * 2.0, outside[1], outside[2] + f.nz * 2.0, -f.nx, 0.0, -f.nz));
        }
    }

    @Test
    @DisplayName("Grid card showcase iconRect and textRect never overlap")
    void cardIconAndTextBoxesNeverOverlap() {
        for (int i = 0; i < 6; i++) {
            Rect card = KioskGeometry.gridCardRect(i);
            Rect icon = KioskGeometry.iconRectForCard(card);
            Rect text = KioskGeometry.textRectForCard(card);
            assertTrue(icon.y() + icon.h() < text.y(), "Card " + i + " icon overlaps text");
            assertTrue(text.y() + text.h() <= card.y() + card.h(), "Card " + i + " text overflows bottom");
        }
    }

    @Test
    @DisplayName("KioskCanvasRenderer outputs 12x16384 tiles and diffs only hovered dirty tiles")
    void rendererProducesTilesAndMinimalDirtyDiff() {
        KioskView grid = sampleGridView();
        List<Hitbox> hitboxes = KioskGeometry.computeHitboxes(grid);

        byte[][] baseTiles = KioskCanvasRenderer.renderTiles(grid, hitboxes, null, true, null);
        assertEquals(KioskBoardSpec.TOTAL_TILES, baseTiles.length);
        for (byte[] tile : baseTiles) {
            assertEquals(16_384, tile.length);
        }

        byte[][] identical = KioskCanvasRenderer.renderTiles(grid, hitboxes, null, true, null);
        assertTrue(KioskCanvasRenderer.diffDirtyTiles(baseTiles, identical).isEmpty());

        byte[][] hovered = KioskCanvasRenderer.renderTiles(grid, hitboxes, "card:item_0", true, null);
        List<Integer> dirty = KioskCanvasRenderer.diffDirtyTiles(baseTiles, hovered);
        assertFalse(dirty.isEmpty(), "Hovering a card must repaint at least 1 tile");
        assertTrue(dirty.size() <= 4, "Hovering card 0 should repaint <=4 tiles, got " + dirty.size());

        // Detail mode also renders 12 valid tiles
        KioskCard focus = grid.pageCards().get(0);
        KioskView detail = new KioskView(grid.title(), grid.subtitle(), grid.tabs(), grid.activeTabId(),
                grid.pageCards(), focus, 0, 2, null);
        List<Hitbox> detailBoxes = KioskGeometry.computeHitboxes(detail);
        byte[][] detailTiles = KioskCanvasRenderer.renderTiles(detail, detailBoxes, "detail:primary", false, null);
        assertEquals(12, detailTiles.length);
    }

    @Test
    @DisplayName("Double-sneak exit window is 450ms and default hint contains no redundant 3D label")
    void doubleSneakAndUxCopyRule() {
        assertTrue(KioskGeometry.isDoubleSneakClose(1_000L, 1_450L));
        assertFalse(KioskGeometry.isDoubleSneakClose(1_000L, 1_451L));
        assertFalse(KioskGeometry.isDoubleSneakClose(0L, 200L));
        assertFalse(KioskBoardSpec.DEFAULT_HINT.toUpperCase().contains("3D"));
    }
}
