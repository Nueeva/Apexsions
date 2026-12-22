package com.apexsions.fishing.service;

import com.apexsions.fishing.model.FishingEnvironment;
import org.jetbrains.annotations.NotNull;

/**
 * Pure pixel-perfect HUD composer for the Apexsions V5.4–V5.9 Fishing Resource Pack font
 * ({@code apexsions:fishing_hud}) plus clean MiniMessage text fallbacks for Bedrock & non-RP clients.
 *
 * Exact advance widths verified empirically against {@code build_fishing_hud_v54_layer.py} & V5.9 master plan:
 * - bar10 / lava_raft / void_raft = 164px, bar11 / lava_tension / void_tension = 223px, bar_color_1..8 = 185px
 * - bar_color_rainbow = 121px, bar_qte_frame = 127px, qte_key = 19px
 * - raft_easy = 46px, raft_normal = 37px, raft_hard = 28px
 * - fish_icon / struggling_fish (Water/Lava/Void) = 15px, pointer = 6px
 */
public final class FishingHudRenderer {

    public static final String FONT_TAG_OPEN = "<font:apexsions:fishing_hud>";
    public static final String FONT_TAG_CLOSE = "</font>";

    // Bars (Water V5.4 + Rainbow/Lava/Void V5.9)
    public static final char GLYPH_BAR_RAFT = '\uE301';            // bar10.png (advance 164)
    public static final char GLYPH_BAR_TENSION = '\uE302';         // bar11.png (advance 223)
    public static final char GLYPH_BAR_RAINBOW = '\uE30C';         // bar_color_rainbow.png (advance 121)
    public static final char GLYPH_BAR_LAVA_RAFT = '\uE30D';       // bar_lava_raft.png (advance 164)
    public static final char GLYPH_BAR_LAVA_TENSION = '\uE30E';    // bar_lava_tension.png (advance 223)
    public static final char GLYPH_BAR_VOID_RAFT = '\uE30F';       // bar_void_raft.png (advance 164)
    public static final char GLYPH_BAR_LAVA_RAFT_PULSE = '\uE341'; // bar_lava_raft_pulse.png (advance 164)
    public static final char GLYPH_BAR_VOID_TENSION = '\uE342';    // bar_void_tension.png (advance 223)
    public static final char GLYPH_BAR_QTE_FRAME = '\uE343';       // bar_qte_frame.png (advance 127)
    public static final char GLYPH_BAR_VOID_RAFT_PULSE = '\uE344'; // bar_void_raft_pulse.png (advance 164)

    // Overlays
    public static final char GLYPH_POINTER = '\uE310';       // pointer.png (advance 6)
    public static final char GLYPH_FISH = '\uE311';          // fish_icon.png (advance 15)
    public static final char GLYPH_STRUGGLE_UP = '\uE312';   // struggling_fish (ascent 8)
    public static final char GLYPH_STRUGGLE_MID = '\uE313';  // struggling_fish (ascent 6)
    public static final char GLYPH_STRUGGLE_DOWN = '\uE314'; // struggling_fish (ascent 4)
    public static final char GLYPH_RAFT_EASY = '\uE315';     // judgment_area_easy (advance 46)
    public static final char GLYPH_RAFT_NORMAL = '\uE316';   // judgment_area_normal (advance 37)
    public static final char GLYPH_RAFT_HARD = '\uE317';     // judgment_area_hard (advance 28)

    // V5.9 Lava & Void fish glyphs (advance 15)
    public static final char GLYPH_FISH_LAVA = '\uE318';
    public static final char GLYPH_STRUGGLE_LAVA_UP = '\uE319';
    public static final char GLYPH_STRUGGLE_LAVA_MID = '\uE31A';
    public static final char GLYPH_STRUGGLE_LAVA_DOWN = '\uE31B';
    public static final char GLYPH_FISH_VOID = '\uE31C';
    public static final char GLYPH_STRUGGLE_VOID_UP = '\uE31D';
    public static final char GLYPH_STRUGGLE_VOID_MID = '\uE31E';
    public static final char GLYPH_STRUGGLE_VOID_DOWN = '\uE31F';

    // V5.9 Lava & Void rafts (advance 46 / 37 / 28)
    public static final char GLYPH_RAFT_LAVA_EASY = '\uE345';
    public static final char GLYPH_RAFT_LAVA_NORMAL = '\uE346';
    public static final char GLYPH_RAFT_LAVA_HARD = '\uE347';
    public static final char GLYPH_RAFT_VOID_EASY = '\uE348';
    public static final char GLYPH_RAFT_VOID_NORMAL = '\uE349';
    public static final char GLYPH_RAFT_VOID_HARD = '\uE34A';

    // V5.9 QTE Direction Dance keys (4 directions x 4 states -> E350..E35F, advance 19) & hearts
    public static final char GLYPH_QTE_KEY_BASE = '\uE350';
    public static final char GLYPH_QTE_HEART_FULL = '\uE360';
    public static final char GLYPH_QTE_HEART_EMPTY = '\uE361';

    // Fisherman Strain (1..9 -> E320..E328) & Progress (6..9 -> E329..E32C)
    public static final char GLYPH_STRAIN_BASE = '\uE320';
    public static final char GLYPH_PROGRESS_6 = '\uE329';

    // Action prompt icons
    public static final char GLYPH_LEFT_CLICK = '\uE330';
    public static final char GLYPH_RIGHT_CLICK = '\uE331';
    public static final char GLYPH_SHIFT = '\uE332';

    // Exact Minecraft BitmapProvider advance widths
    public static final int ADV_BAR_RAFT = 164;
    public static final int ADV_BAR_TENSION = 223;
    public static final int ADV_BAR_COLOR = 185;
    public static final int ADV_BAR_RAINBOW = 121;
    public static final int ADV_BAR_QTE = 127;
    public static final int ADV_QTE_KEY = 19;
    public static final int ADV_RAFT_EASY = 46;
    public static final int ADV_RAFT_NORMAL = 37;
    public static final int ADV_RAFT_HARD = 28;
    public static final int ADV_FISH = 15;
    public static final int ADV_POINTER = 6;

    public enum DanceDirection {
        UP("W", "↑"),
        LEFT("A", "←"),
        DOWN("S", "↓"),
        RIGHT("D", "→");

        private final String keyLabel;
        private final String arrowSymbol;

        DanceDirection(String keyLabel, String arrowSymbol) {
            this.keyLabel = keyLabel;
            this.arrowSymbol = arrowSymbol;
        }

        public @NotNull String getKeyLabel() {
            return keyLabel;
        }

        public @NotNull String getArrowSymbol() {
            return arrowSymbol;
        }
    }

    public enum DanceKeyState {
        DONE(0),
        CURRENT(1),
        UPCOMING(2),
        WRONG(3);

        private final int offset;

        DanceKeyState(int offset) {
            this.offset = offset;
        }

        public int getOffset() {
            return offset;
        }
    }

    /**
     * Empirically measured color zones (in bar_color_1..8 pixel coordinates x=0..183).
     */
    public record ColorBarSpec(char glyph, int[][] greenSpans, int[][] yellowSpans) {
        public HitZone evaluatePixelX(int centerX) {
            for (int[] span : greenSpans) {
                if (centerX >= span[0] && centerX <= span[1]) {
                    return HitZone.GREEN;
                }
            }
            for (int[] span : yellowSpans) {
                if (centerX >= span[0] && centerX <= span[1]) {
                    return HitZone.YELLOW;
                }
            }
            return HitZone.RED;
        }
    }

    public enum HitZone {
        GREEN,
        YELLOW,
        RED
    }

    public static final ColorBarSpec[] COLOR_BARS = new ColorBarSpec[]{
            // bar_color_1 (Easy center)
            new ColorBarSpec('\uE303', new int[][]{{84, 99}}, new int[][]{{52, 131}}),
            // bar_color_2 (Easy left-mid)
            new ColorBarSpec('\uE304', new int[][]{{52, 67}}, new int[][]{{20, 99}}),
            // bar_color_3 (Easy right-mid)
            new ColorBarSpec('\uE305', new int[][]{{116, 131}}, new int[][]{{84, 163}}),
            // bar_color_4 (Normal dual-green)
            new ColorBarSpec('\uE306', new int[][]{{84, 91}, {132, 139}}, new int[][]{{52, 155}}),
            // bar_color_5 (Normal triple-green)
            new ColorBarSpec('\uE307', new int[][]{{60, 67}, {108, 115}, {140, 147}}, new int[][]{{28, 155}}),
            // bar_color_6 (Normal clustered)
            new ColorBarSpec('\uE308', new int[][]{{68, 75}, {84, 91}, {100, 107}}, new int[][]{{10, 174}}),
            // bar_color_7 (Hard right pinpoint)
            new ColorBarSpec('\uE309', new int[][]{{156, 159}}, new int[][]{{140, 175}}),
            // bar_color_8 (Hard center pinpoint)
            new ColorBarSpec('\uE30A', new int[][]{{84, 87}}, new int[][]{{68, 107}})
    };

    private FishingHudRenderer() {}

    /**
     * Encodes an exact signed horizontal pixel cursor shift using the native Mojang space provider
     * mapped in {@code assets/apexsions/font/fishing_hud.json} ({@code \uF100..\uF108} negative,
     * {@code \uF110..\uF118} positive).
     */
    public static @NotNull String encodePixelShift(int px) {
        if (px == 0) {
            return "";
        }
        boolean neg = px < 0;
        int rem = Math.abs(px);
        StringBuilder sb = new StringBuilder();
        for (int bit = 8; bit >= 0; bit--) {
            int val = 1 << bit;
            while (rem >= val) {
                sb.append((char) ((neg ? 0xF100 : 0xF110) + bit));
                rem -= val;
            }
        }
        return sb.toString();
    }

    /**
     * Fisherman progress meter glyph for Title display (progress 0.0..1.0).
     */
    public static @NotNull String renderProgressFishermanTitle(double progress01) {
        double p = clamp01(progress01);
        int stage = (int) Math.min(8, Math.floor(p * 9.0));
        char glyph = (stage <= 4)
                ? (char) (GLYPH_STRAIN_BASE + stage)
                : (char) (GLYPH_PROGRESS_6 + (stage - 5));
        return "<white>" + FONT_TAG_OPEN + glyph + FONT_TAG_CLOSE + "</white>";
    }

    /**
     * Fisherman tension/strain warning meter glyph for Title display (strain 0.0..1.0: green -> yellow -> red).
     */
    public static @NotNull String renderStrainFishermanTitle(double strain01) {
        double s = clamp01(strain01);
        int stage = (int) Math.min(8, Math.floor(s * 9.0));
        char glyph = (char) (GLYPH_STRAIN_BASE + stage);
        return "<white>" + FONT_TAG_OPEN + glyph + FONT_TAG_CLOSE + "</white>";
    }

    /**
     * Mode 1: BALANCE_RAFT pixel-art subtitle (Water default overload).
     */
    public static @NotNull String renderBalanceRaftSubtitle(double barPos01, double barHalfWidth, double fishPos01, boolean inside, int tickCounter) {
        return renderBalanceRaftSubtitle(barPos01, barHalfWidth, fishPos01, inside, tickCounter, FishingEnvironment.WATER);
    }

    /**
     * Mode 1: BALANCE_RAFT pixel-art subtitle themed by {@link FishingEnvironment}, with
     * 2-frame pulse highlight when fish leaves the raft in Lava/Void realms.
     */
    public static @NotNull String renderBalanceRaftSubtitle(double barPos01,
                                                              double barHalfWidth,
                                                              double fishPos01,
                                                              boolean inside,
                                                              int tickCounter,
                                                              @NotNull FishingEnvironment environment) {
        boolean pulseFrame = !inside && (Math.floorMod(tickCounter / 4, 2) == 1);
        char barGlyph = switch (environment) {
            case LAVA -> pulseFrame ? GLYPH_BAR_LAVA_RAFT_PULSE : GLYPH_BAR_LAVA_RAFT;
            case VOID -> pulseFrame ? GLYPH_BAR_VOID_RAFT_PULSE : GLYPH_BAR_VOID_RAFT;
            case WATER -> GLYPH_BAR_RAFT;
        };
        char raftGlyph;
        int raftAdv;
        if (barHalfWidth >= 0.21) {
            raftAdv = ADV_RAFT_EASY;
            raftGlyph = switch (environment) {
                case LAVA -> GLYPH_RAFT_LAVA_EASY;
                case VOID -> GLYPH_RAFT_VOID_EASY;
                case WATER -> GLYPH_RAFT_EASY;
            };
        } else if (barHalfWidth >= 0.145) {
            raftAdv = ADV_RAFT_NORMAL;
            raftGlyph = switch (environment) {
                case LAVA -> GLYPH_RAFT_LAVA_NORMAL;
                case VOID -> GLYPH_RAFT_VOID_NORMAL;
                case WATER -> GLYPH_RAFT_NORMAL;
            };
        } else {
            raftAdv = ADV_RAFT_HARD;
            raftGlyph = switch (environment) {
                case LAVA -> GLYPH_RAFT_LAVA_HARD;
                case VOID -> GLYPH_RAFT_VOID_HARD;
                case WATER -> GLYPH_RAFT_HARD;
            };
        }
        int raftW = raftAdv - 1;
        int raftX = clampInt((int) Math.round(10 + clamp01(barPos01) * 143.0 - (raftW / 2.0)), 8, 154 - raftW);
        int fishX = clampInt((int) Math.round(10 + clamp01(fishPos01) * 143.0 - 7.0), 10, 153 - (ADV_FISH - 1));
        char fishGlyph = inside ? resolveFishGlyph(environment) : resolveStruggleFrame(tickCounter, environment);

        String seq = barGlyph
                + encodePixelShift(-ADV_BAR_RAFT + raftX)
                + raftGlyph
                + encodePixelShift(-(raftX + raftAdv) + fishX)
                + fishGlyph
                + encodePixelShift(ADV_BAR_RAFT - (fishX + ADV_FISH));
        return "<white>" + FONT_TAG_OPEN + seq + FONT_TAG_CLOSE + "</white>";
    }

    /**
     * Mode 2: TIMING_ANCHOR pixel-art subtitle (colored zone bar + swinging anchor pointer).
     */
    public static @NotNull String renderTimingAnchorSubtitle(int colorBarIndex, double pointerPos01) {
        ColorBarSpec spec = getColorBarSpec(colorBarIndex);
        int ptrX = computeAnchorPixelX(pointerPos01);
        String seq = spec.glyph()
                + encodePixelShift(-ADV_BAR_COLOR + ptrX)
                + GLYPH_POINTER
                + encodePixelShift(ADV_BAR_COLOR - (ptrX + ADV_POINTER));
        return "<white>" + FONT_TAG_OPEN + seq + FONT_TAG_CLOSE + "</white>";
    }

    public static int computeAnchorPixelX(double pointerPos01) {
        return clampInt((int) Math.round(8.0 + clamp01(pointerPos01) * 162.0), 8, 170);
    }

    public static @NotNull HitZone evaluateTimingAnchorHit(int colorBarIndex, double pointerPos01) {
        int centerX = computeAnchorPixelX(pointerPos01) + (ADV_POINTER / 2);
        return getColorBarSpec(colorBarIndex).evaluatePixelX(centerX);
    }

    public static @NotNull ColorBarSpec getColorBarSpec(int index) {
        int safe = Math.floorMod(index, COLOR_BARS.length);
        return COLOR_BARS[safe];
    }

    /**
     * Mode 3: TENSION_PULL pixel-art subtitle (Water default overload).
     */
    public static @NotNull String renderTensionPullSubtitle(double progress01, boolean struggling, int tickCounter) {
        return renderTensionPullSubtitle(progress01, struggling, tickCounter, FishingEnvironment.WATER);
    }

    /**
     * Mode 3: TENSION_PULL pixel-art subtitle themed by {@link FishingEnvironment}.
     */
    public static @NotNull String renderTensionPullSubtitle(double progress01,
                                                              boolean struggling,
                                                              int tickCounter,
                                                              @NotNull FishingEnvironment environment) {
        char barGlyph = switch (environment) {
            case LAVA -> GLYPH_BAR_LAVA_TENSION;
            case VOID -> GLYPH_BAR_VOID_TENSION;
            case WATER -> GLYPH_BAR_TENSION;
        };
        // Pulls fish from right (x=192) across finish line on left (x=22)
        int fishX = clampInt((int) Math.round(192.0 - clamp01(progress01) * 170.0), 20, 194);
        char fishGlyph = struggling ? resolveStruggleFrame(tickCounter, environment) : resolveFishGlyph(environment);
        String seq = barGlyph
                + encodePixelShift(-ADV_BAR_TENSION + fishX)
                + fishGlyph
                + encodePixelShift(ADV_BAR_TENSION - (fishX + ADV_FISH));
        return "<white>" + FONT_TAG_OPEN + seq + FONT_TAG_CLOSE + "</white>";
    }

    /**
     * Rainbow Secret bar banner glyph (exact 121px advance width).
     */
    public static @NotNull String renderRainbowSecretBar() {
        return "<white>" + FONT_TAG_OPEN + GLYPH_BAR_RAINBOW + FONT_TAG_CLOSE + "</white>";
    }

    /**
     * Mode 4: DIRECTION_DANCE QTE Title displaying remaining hearts (full/empty).
     */
    public static @NotNull String renderDirectionDanceTitle(int livesLeft, int maxLives) {
        int safeMax = Math.max(1, Math.min(5, maxLives));
        int safeLives = Math.max(0, Math.min(safeMax, livesLeft));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < safeMax; i++) {
            if (i > 0) sb.append(' ');
            sb.append(i < safeLives ? GLYPH_QTE_HEART_FULL : GLYPH_QTE_HEART_EMPTY);
        }
        return "<white>" + FONT_TAG_OPEN + sb + FONT_TAG_CLOSE + "</white>";
    }

    /**
     * Resolves a QTE keycap glyph from {@code U+E350..U+E35F} for (direction, state).
     */
    public static char resolveDanceKeyGlyph(@NotNull DanceDirection direction, @NotNull DanceKeyState state) {
        return (char) (GLYPH_QTE_KEY_BASE + (direction.ordinal() * 4) + state.getOffset());
    }

    /**
     * Mode 4: DIRECTION_DANCE QTE pixel-art subtitle (exact 127px net width with up to 5 visible 19px keycaps).
     */
    public static @NotNull String renderDirectionDanceSubtitle(@NotNull DanceDirection[] sequence,
                                                                 int currentIndex,
                                                                 int wrongIndex) {
        if (sequence.length == 0) {
            return "<white>" + FONT_TAG_OPEN + GLYPH_BAR_QTE_FRAME + FONT_TAG_CLOSE + "</white>";
        }
        int visibleCount = Math.min(5, sequence.length);
        int windowStart = 0;
        if (sequence.length > visibleCount) {
            windowStart = clampInt(currentIndex - (visibleCount / 2), 0, sequence.length - visibleCount);
        }
        int gap = 4;
        int totalKeysW = visibleCount * ADV_QTE_KEY + (visibleCount - 1) * gap;
        int startX = (ADV_BAR_QTE - totalKeysW) / 2;

        StringBuilder seq = new StringBuilder();
        seq.append(GLYPH_BAR_QTE_FRAME);
        seq.append(encodePixelShift(-ADV_BAR_QTE + startX));

        int cursor = startX;
        for (int i = 0; i < visibleCount; i++) {
            int idx = windowStart + i;
            DanceKeyState state;
            if (idx == wrongIndex) {
                state = DanceKeyState.WRONG;
            } else if (idx < currentIndex) {
                state = DanceKeyState.DONE;
            } else if (idx == currentIndex) {
                state = DanceKeyState.CURRENT;
            } else {
                state = DanceKeyState.UPCOMING;
            }
            if (i > 0) {
                seq.append(encodePixelShift(gap));
                cursor += gap;
            }
            seq.append(resolveDanceKeyGlyph(sequence[idx], state));
            cursor += ADV_QTE_KEY;
        }
        seq.append(encodePixelShift(ADV_BAR_QTE - cursor));
        return "<white>" + FONT_TAG_OPEN + seq + FONT_TAG_CLOSE + "</white>";
    }

    /**
     * Clean Bedrock / non-RP text fallback for Mode 4 (DIRECTION_DANCE) — zero PUA glyphs.
     */
    public static @NotNull String renderDirectionDanceTextFallback(@NotNull DanceDirection[] sequence,
                                                                     int currentIndex,
                                                                     int livesLeft,
                                                                     int maxLives,
                                                                     int wrongIndex) {
        StringBuilder sb = new StringBuilder("<gold>QTE</gold> ");
        for (int i = 0; i < sequence.length; i++) {
            DanceDirection dir = sequence[i];
            if (i == wrongIndex) {
                sb.append("<red><bold>[").append(dir.getArrowSymbol()).append("!]</bold></red> ");
            } else if (i < currentIndex) {
                sb.append("<green>[✓").append(dir.getArrowSymbol()).append("]</green> ");
            } else if (i == currentIndex) {
                sb.append("<yellow><bold>[").append(dir.getKeyLabel()).append(" ").append(dir.getArrowSymbol()).append("]</bold></yellow> ");
            } else {
                sb.append("<gray>[").append(dir.getArrowSymbol()).append("]</gray> ");
            }
        }
        int safeMax = Math.max(1, maxLives);
        int safeLives = Math.max(0, Math.min(safeMax, livesLeft));
        sb.append("<dark_gray>|</dark_gray> ");
        for (int i = 0; i < safeMax; i++) {
            sb.append(i < safeLives ? "<red>♥</red>" : "<dark_gray>♡</dark_gray>");
        }
        return sb.toString();
    }

    /**
     * Crisp ActionBar prompt with pixel-art Click/Shift icons for Java RP clients.
     */
    public static @NotNull String renderJavaControlPrompt(String modeLabel, int progressPct, @NotNull String hintText) {
        String icons = "<white>" + FONT_TAG_OPEN + GLYPH_LEFT_CLICK + " " + GLYPH_SHIFT + FONT_TAG_CLOSE + "</white>";
        return icons + " <aqua><bold>" + modeLabel + "</bold></aqua> <dark_gray>·</dark_gray> <yellow>"
                + progressPct + "%</yellow> <dark_gray>|</dark_gray> " + hintText;
    }

    /**
     * Clean Bedrock / non-RP text fallback for Mode 2 (TIMING_ANCHOR).
     */
    public static @NotNull String renderTimingAnchorTextFallback(int colorBarIndex, double pointerPos01, int progressPct) {
        int slots = 24;
        int ptrCell = clampInt((int) Math.floor(clamp01(pointerPos01) * slots), 0, slots - 1);
        ColorBarSpec spec = getColorBarSpec(colorBarIndex);
        StringBuilder sb = new StringBuilder("<dark_gray>[</dark_gray>");
        for (int i = 0; i < slots; i++) {
            int sampleX = 8 + (int) Math.round(((i + 0.5) / slots) * 166.0);
            HitZone zone = spec.evaluatePixelX(sampleX);
            if (i == ptrCell) {
                sb.append("<white><bold>▼</bold></white>");
            } else if (zone == HitZone.GREEN) {
                sb.append("<green>█</green>");
            } else if (zone == HitZone.YELLOW) {
                sb.append("<yellow>█</yellow>");
            } else {
                sb.append("<red>░</red>");
            }
        }
        sb.append("<dark_gray>]</dark_gray> <yellow>").append(progressPct)
                .append("%</yellow> <dark_gray>|</dark_gray> <green>Klik di Zona Hijau!</green>");
        return sb.toString();
    }

    /**
     * Clean Bedrock / non-RP text fallback for Mode 3 (TENSION_PULL).
     */
    public static @NotNull String renderTensionPullTextFallback(double progress01, double strain01, boolean struggling) {
        int slots = 20;
        int fishCell = clampInt((int) Math.round((1.0 - clamp01(progress01)) * (slots - 1)), 0, slots - 1);
        StringBuilder sb = new StringBuilder("<white>⚑</white><dark_gray>[</dark_gray>");
        for (int i = 0; i < slots; i++) {
            if (i == fishCell) {
                sb.append(struggling ? "<red><bold>⚡</bold></red>" : "<gold><bold>◆</bold></gold>");
            } else {
                sb.append("<#38bdf8>─</#38bdf8>");
            }
        }
        int strainPct = (int) Math.round(clamp01(strain01) * 100.0);
        String strainColor = strainPct >= 75 ? "<red>" : (strainPct >= 45 ? "<yellow>" : "<green>");
        String stateTip = struggling ? "<red><bold>LEPAS! Ikan Berontak!</bold></red>" : "<green><bold>TARIK! (Shift / Klik)</bold></green>";
        sb.append("<dark_gray>]</dark_gray> <gray>Tegang:</gray> ").append(strainColor).append(strainPct)
                .append("%</").append(strainPct >= 75 ? "red" : (strainPct >= 45 ? "yellow" : "green"))
                .append("> <dark_gray>|</dark_gray> ").append(stateTip);
        return sb.toString();
    }

    private static char resolveFishGlyph(@NotNull FishingEnvironment environment) {
        return switch (environment) {
            case LAVA -> GLYPH_FISH_LAVA;
            case VOID -> GLYPH_FISH_VOID;
            case WATER -> GLYPH_FISH;
        };
    }

    private static char resolveStruggleFrame(int tickCounter, @NotNull FishingEnvironment environment) {
        int phase = Math.floorMod(tickCounter / 2, 4);
        return switch (environment) {
            case LAVA -> switch (phase) {
                case 0 -> GLYPH_STRUGGLE_LAVA_UP;
                case 2 -> GLYPH_STRUGGLE_LAVA_DOWN;
                default -> GLYPH_STRUGGLE_LAVA_MID;
            };
            case VOID -> switch (phase) {
                case 0 -> GLYPH_STRUGGLE_VOID_UP;
                case 2 -> GLYPH_STRUGGLE_VOID_DOWN;
                default -> GLYPH_STRUGGLE_VOID_MID;
            };
            case WATER -> switch (phase) {
                case 0 -> GLYPH_STRUGGLE_UP;
                case 2 -> GLYPH_STRUGGLE_DOWN;
                default -> GLYPH_STRUGGLE_MID;
            };
        };
    }

    private static double clamp01(double v) {
        if (!Double.isFinite(v)) return 0.0;
        return Math.max(0.0, Math.min(1.0, v));
    }

    private static int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
