package com.apexsions.core.kiosk;

import com.apexsions.core.kiosk.KioskBoardSpec.KioskCard;
import com.apexsions.core.kiosk.KioskBoardSpec.KioskTab;
import com.apexsions.core.kiosk.KioskBoardSpec.KioskView;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure layout, hitbox, cardinal orientation, and ray-plane intersection math
 * for the 4x3 (512x384) WorldKioskEngine. Zero Bukkit dependencies (fully unit-testable).
 */
public final class KioskGeometry {

    public static final double MIN_RAY_DIST = 0.4;
    public static final double MAX_RAY_DIST = 6.8;
    public static final double MAX_SESSION_DIST = 6.5;
    public static final long DOUBLE_SNEAK_WINDOW_MS = 450L;

    public static final Rect CLASSIC_MENU_RECT = new Rect(372, 16, 56, 24);
    public static final Rect CLOSE_RECT = new Rect(436, 16, 56, 24);
    public static final Rect DETAIL_SHOWCASE_RECT = new Rect(24, 96, 172, 200);
    public static final Rect DETAIL_BACK_RECT = new Rect(24, 306, 172, 30);
    public static final Rect DETAIL_INFO_RECT = new Rect(208, 96, 280, 198);
    public static final Rect DETAIL_PRIMARY_RECT = new Rect(208, 306, 168, 30);
    public static final Rect DETAIL_SECONDARY_RECT = new Rect(384, 306, 104, 30);
    public static final Rect PREV_RECT = new Rect(20, 352, 84, 22);
    public static final Rect NEXT_RECT = new Rect(408, 352, 84, 22);

    private static final int[] GRID_X = {20, 180, 340};
    private static final int[] GRID_Y = {92, 222};
    public static final int GRID_CARD_W = 152;
    public static final int GRID_CARD_H = 122;

    private KioskGeometry() {}

    public record Rect(int x, int y, int w, int h) {
        public boolean contains(int px, int py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }

        public int centerX() {
            return x + w / 2;
        }

        public int centerY() {
            return y + h / 2;
        }
    }

    public enum HitboxKind {
        TAB,
        CARD,
        DETAIL_BACK,
        DETAIL_PRIMARY,
        DETAIL_SECONDARY,
        PREV_PAGE,
        NEXT_PAGE,
        CLASSIC_MENU,
        CLOSE
    }

    public record Hitbox(
            @NotNull String id,
            @NotNull HitboxKind kind,
            @Nullable String targetId,
            @NotNull Rect bounds
    ) {}

    public enum Facing {
        NORTH(0, 0, -1, -1, 0, 0, 180f, 2),
        SOUTH(0, 0, 1, 1, 0, 0, 0f, 3),
        WEST(-1, 0, 0, 0, 0, 1, 90f, 4),
        EAST(1, 0, 0, 0, 0, -1, 270f, 5);

        public final int nx, ny, nz;
        public final int rx, ry, rz;
        public final float yawDeg;
        public final int peDirectionData;

        Facing(int nx, int ny, int nz, int rx, int ry, int rz, float yawDeg, int peDirectionData) {
            this.nx = nx;
            this.ny = ny;
            this.nz = nz;
            this.rx = rx;
            this.ry = ry;
            this.rz = rz;
            this.yawDeg = yawDeg;
            this.peDirectionData = peDirectionData;
        }
    }

    /** Returns the board Facing pointing BACK toward a viewer with the given Minecraft yaw. */
    public static @NotNull Facing snapFacingFromViewerYaw(float playerYaw) {
        float norm = ((playerYaw % 360f) + 360f) % 360f;
        if (norm >= 315f || norm < 45f) {
            return Facing.NORTH; // viewer looks SOUTH (+Z), board faces NORTH (-Z)
        } else if (norm < 135f) {
            return Facing.EAST;  // viewer looks WEST (-X), board faces EAST (+X)
        } else if (norm < 225f) {
            return Facing.SOUTH; // viewer looks NORTH (-Z), board faces SOUTH (+Z)
        } else {
            return Facing.WEST;  // viewer looks EAST (+X), board faces WEST (-X)
        }
    }

    public static @NotNull Rect gridCardRect(int slotIndex) {
        int col = slotIndex % 3;
        int row = slotIndex / 3;
        return new Rect(GRID_X[col], GRID_Y[row], GRID_CARD_W, GRID_CARD_H);
    }

    public static @NotNull Rect iconRectForCard(@NotNull Rect card) {
        return new Rect(card.x + 10, card.y + 8, card.w - 20, 54);
    }

    public static @NotNull Rect textRectForCard(@NotNull Rect card) {
        return new Rect(card.x + 8, card.y + 68, card.w - 16, 48);
    }

    public static @NotNull List<Hitbox> computeHitboxes(@NotNull KioskView view) {
        List<Hitbox> boxes = new ArrayList<>();
        boxes.add(new Hitbox("btn:classic", HitboxKind.CLASSIC_MENU, null, CLASSIC_MENU_RECT));
        boxes.add(new Hitbox("btn:close", HitboxKind.CLOSE, null, CLOSE_RECT));

        List<KioskTab> tabs = view.tabs();
        if (!tabs.isEmpty()) {
            int gap = 6;
            int totalW = 480 - gap * (tabs.size() - 1);
            int tabW = totalW / tabs.size();
            for (int i = 0; i < tabs.size(); i++) {
                KioskTab tab = tabs.get(i);
                int tx = 16 + i * (tabW + gap);
                boxes.add(new Hitbox("tab:" + tab.id(), HitboxKind.TAB, tab.id(), new Rect(tx, 52, tabW, 30)));
            }
        }

        KioskCard detail = view.focusedDetail();
        if (detail != null) {
            boxes.add(new Hitbox("detail:back", HitboxKind.DETAIL_BACK, detail.id(), DETAIL_BACK_RECT));
            if (detail.secondaryLabel() != null && !detail.secondaryLabel().isBlank()) {
                boxes.add(new Hitbox("detail:primary", HitboxKind.DETAIL_PRIMARY, detail.id(), DETAIL_PRIMARY_RECT));
                boxes.add(new Hitbox("detail:secondary", HitboxKind.DETAIL_SECONDARY, detail.id(), DETAIL_SECONDARY_RECT));
            } else {
                boxes.add(new Hitbox("detail:primary", HitboxKind.DETAIL_PRIMARY, detail.id(),
                        new Rect(DETAIL_PRIMARY_RECT.x, DETAIL_PRIMARY_RECT.y, 280, DETAIL_PRIMARY_RECT.h)));
            }
            return boxes;
        }

        List<KioskCard> cards = view.pageCards();
        int maxCards = Math.min(6, cards.size());
        for (int i = 0; i < maxCards; i++) {
            KioskCard c = cards.get(i);
            boxes.add(new Hitbox("card:" + c.id(), HitboxKind.CARD, c.id(), gridCardRect(i)));
        }

        if (view.totalPages() > 1) {
            if (view.page() > 0) {
                boxes.add(new Hitbox("btn:prev", HitboxKind.PREV_PAGE, null, PREV_RECT));
            }
            if (view.page() + 1 < view.totalPages()) {
                boxes.add(new Hitbox("btn:next", HitboxKind.NEXT_PAGE, null, NEXT_RECT));
            }
        }
        return boxes;
    }

    public static @Nullable Hitbox findHitboxAt(@NotNull List<Hitbox> hitboxes, int px, int py) {
        for (Hitbox h : hitboxes) {
            if (h.bounds().contains(px, py)) {
                return h;
            }
        }
        return null;
    }

    public static boolean isDoubleSneakClose(long prevSneakMs, long nowSneakMs) {
        if (prevSneakMs <= 0L || nowSneakMs < prevSneakMs) {
            return false;
        }
        return (nowSneakMs - prevSneakMs) <= DOUBLE_SNEAK_WINDOW_MS;
    }

    /** World-space placement and exact ray-to-pixel projection for a 4x3 kiosk board. */
    public static final class BoardTransform {
        public final int topLeftX;
        public final int topLeftY;
        public final int topLeftZ;
        public final @NotNull Facing facing;
        public final double originX;
        public final double originY;
        public final double originZ;

        public BoardTransform(int topLeftX, int topLeftY, int topLeftZ, @NotNull Facing facing) {
            this.topLeftX = topLeftX;
            this.topLeftY = topLeftY;
            this.topLeftZ = topLeftZ;
            this.facing = facing;
            // Top-left tile face sits flush against the back of block (topLeftX, topLeftY, topLeftZ)
            this.originX = (topLeftX + 0.5) - facing.rx * 0.5 - facing.nx * 0.4375;
            this.originY = (topLeftY + 0.5) + 0.5;
            this.originZ = (topLeftZ + 0.5) - facing.rz * 0.5 - facing.nz * 0.4375;
        }

        public static @NotNull BoardTransform createInFrontOf(double eyeX, double eyeY, double eyeZ, float playerYaw, double distance) {
            Facing facing = snapFacingFromViewerYaw(playerYaw);
            double forwardX = -facing.nx;
            double forwardZ = -facing.nz;
            double centerX = eyeX + forwardX * distance;
            double centerZ = eyeZ + forwardZ * distance;
            double centerY = eyeY + 0.25;

            int topLeftX = (int) Math.floor(centerX - facing.rx * 1.5);
            int topLeftZ = (int) Math.floor(centerZ - facing.rz * 1.5);
            int topLeftY = (int) Math.floor(centerY + 1.0);
            return new BoardTransform(topLeftX, topLeftY, topLeftZ, facing);
        }

        public int[] tileBlockPos(int col, int row) {
            return new int[]{
                    topLeftX + facing.rx * col,
                    topLeftY - row,
                    topLeftZ + facing.rz * col
            };
        }

        public double[] centerWorld() {
            return pixelToWorld(KioskBoardSpec.BOARD_WIDTH * 0.5, KioskBoardSpec.BOARD_HEIGHT * 0.5, 0.0);
        }

        public double[] pixelToWorld(double px, double py, double zOffset) {
            double u = px / KioskBoardSpec.TILE_PX;
            double v = py / KioskBoardSpec.TILE_PX;
            double wx = originX + facing.rx * u + facing.nx * zOffset;
            double wy = originY - v;
            double wz = originZ + facing.rz * u + facing.nz * zOffset;
            return new double[]{wx, wy, wz};
        }

        /** Intersects a viewer ray with the board plane and returns {px, py} or null on miss. */
        public int @Nullable [] raycastToPixel(double eyeX, double eyeY, double eyeZ, double dirX, double dirY, double dirZ) {
            double len = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
            if (!Double.isFinite(len) || len < 1e-6) {
                return null;
            }
            double ndx = dirX / len;
            double ndy = dirY / len;
            double ndz = dirZ / len;

            double denom = ndx * facing.nx + ndy * facing.ny + ndz * facing.nz;
            if (denom >= -1e-4) {
                return null; // parallel or looking from behind
            }
            double ox = originX - eyeX;
            double oy = originY - eyeY;
            double oz = originZ - eyeZ;
            double t = (ox * facing.nx + oy * facing.ny + oz * facing.nz) / denom;
            if (!Double.isFinite(t) || t < MIN_RAY_DIST || t > MAX_RAY_DIST) {
                return null;
            }

            double hx = eyeX + ndx * t - originX;
            double hy = eyeY + ndy * t - originY;
            double hz = eyeZ + ndz * t - originZ;

            double u = hx * facing.rx + hy * facing.ry + hz * facing.rz;
            double v = -hy;
            int px = (int) Math.floor(u * KioskBoardSpec.TILE_PX);
            int py = (int) Math.floor(v * KioskBoardSpec.TILE_PX);
            if (px < 0 || px >= KioskBoardSpec.BOARD_WIDTH || py < 0 || py >= KioskBoardSpec.BOARD_HEIGHT) {
                return null;
            }
            return new int[]{px, py};
        }
    }
}
