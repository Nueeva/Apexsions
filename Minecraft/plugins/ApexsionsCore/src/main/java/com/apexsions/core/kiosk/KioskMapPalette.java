package com.apexsions.core.kiosk;

/**
 * Fast 15-bit (32x32x32) RGB -> Minecraft MapPalette byte lookup table.
 * Initializes against Bukkit's official MapPalette on live Paper servers, with a
 * self-contained fallback palette table so headless JUnit 5 tests never fail.
 */
@SuppressWarnings("deprecation")
public final class KioskMapPalette {

    private static final int LUT_SIZE = 32 * 32 * 32;
    private static volatile byte[] cache;

    // Canonical base colors (multiplied by 180/255, 220/255, 255/255, 135/255 for the 4 map shades)
    private static final int[] FALLBACK_BASE_RGB = {
            0x7FB238, 0xF7E9A3, 0xC7C7C7, 0xFF0000, 0xA0A0FF, 0xA7A7A7, 0x007C00, 0xFFFFFF,
            0xA4A8B8, 0x976D4D, 0x707070, 0x4040FF, 0x8F7748, 0xFFFCF5, 0xD87F33, 0xB24CD8,
            0x6699D8, 0xE5E533, 0x7FCC19, 0xF27FA5, 0x4C4C4C, 0x999999, 0x4C7F99, 0x7F3FB2,
            0x334CB2, 0x664C33, 0x667F33, 0x993333, 0x191919, 0xFAEE4D, 0x5CDBD5, 0x4A80FF,
            0x00D93A, 0x815631, 0x700200, 0xD1B1A1, 0x9F5224, 0x95576C, 0x706C8A, 0xBA8524,
            0x677535, 0xA04D4E, 0x392923, 0x876B62, 0x575C5C, 0x7A4958, 0x4C3E5C, 0x4C3223,
            0x4C522A, 0x8E3C2E, 0x251610, 0xBD3031, 0x943F61, 0x5C191D, 0x167E86, 0x3A8E8C,
            0x562C3E, 0x14B485, 0x646464, 0xD8AF93, 0x7FA796
    };
    private static final int[] SHADE_MULTS = {180, 220, 255, 135};

    private KioskMapPalette() {}

    public static byte matchColor(int argb) {
        int alpha = (argb >>> 24) & 0xFF;
        if (alpha < 128) {
            return 0; // TRANSPARENT
        }
        byte[] lut = getOrBuildLut();
        int r5 = ((argb >>> 16) & 0xFF) >>> 3;
        int g5 = ((argb >>> 8) & 0xFF) >>> 3;
        int b5 = (argb & 0xFF) >>> 3;
        return lut[(r5 << 10) | (g5 << 5) | b5];
    }

    private static byte[] getOrBuildLut() {
        byte[] existing = cache;
        if (existing != null) {
            return existing;
        }
        synchronized (KioskMapPalette.class) {
            existing = cache;
            if (existing != null) {
                return existing;
            }
            byte[] built = new byte[LUT_SIZE];
            boolean useBukkit = true;
            try {
                org.bukkit.map.MapPalette.matchColor(0, 0, 0);
            } catch (Throwable ignored) {
                useBukkit = false;
            }
            if (useBukkit) {
                for (int r = 0; r < 32; r++) {
                    int red = (r * 255) / 31;
                    for (int g = 0; g < 32; g++) {
                        int green = (g * 255) / 31;
                        for (int b = 0; b < 32; b++) {
                            int blue = (b * 255) / 31;
                            built[(r << 10) | (g << 5) | b] = org.bukkit.map.MapPalette.matchColor(red, green, blue);
                        }
                    }
                }
            } else {
                int count = FALLBACK_BASE_RGB.length * 4;
                int[] pr = new int[count];
                int[] pg = new int[count];
                int[] pb = new int[count];
                for (int i = 0; i < FALLBACK_BASE_RGB.length; i++) {
                    int base = FALLBACK_BASE_RGB[i];
                    int br = (base >>> 16) & 0xFF;
                    int bg = (base >>> 8) & 0xFF;
                    int bb = base & 0xFF;
                    for (int s = 0; s < 4; s++) {
                        int idx = i * 4 + s;
                        pr[idx] = (br * SHADE_MULTS[s]) / 255;
                        pg[idx] = (bg * SHADE_MULTS[s]) / 255;
                        pb[idx] = (bb * SHADE_MULTS[s]) / 255;
                    }
                }
                for (int r = 0; r < 32; r++) {
                    int red = (r * 255) / 31;
                    for (int g = 0; g < 32; g++) {
                        int green = (g * 255) / 31;
                        for (int b = 0; b < 32; b++) {
                            int blue = (b * 255) / 31;
                            int bestIdx = 4;
                            int bestDist = Integer.MAX_VALUE;
                            for (int i = 0; i < count; i++) {
                                int dr = red - pr[i];
                                int dg = green - pg[i];
                                int db = blue - pb[i];
                                int dist = dr * dr * 2 + dg * dg * 4 + db * db * 3;
                                if (dist < bestDist) {
                                    bestDist = dist;
                                    bestIdx = i + 4; // indices 0..3 are transparent
                                }
                            }
                            built[(r << 10) | (g << 5) | b] = (byte) bestIdx;
                        }
                    }
                }
            }
            cache = built;
            return built;
        }
    }
}
