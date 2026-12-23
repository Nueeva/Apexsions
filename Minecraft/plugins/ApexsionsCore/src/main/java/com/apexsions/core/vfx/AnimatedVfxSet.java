package com.apexsions.core.vfx;

import com.apexsions.core.weapons.WeaponElement;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Exact CMD registry for Apexsions V6.4 Multi-Frame 3D Animated Combat VFX
 * (minecraft:amethyst_shard CustomModelData 6101..6357), matching
 * scripts/build_v64_brutal_vfx_pack.py 1:1.
 */
public final class AnimatedVfxSet {

    private AnimatedVfxSet() {}

    public static int elementIndex(WeaponElement el) {
        if (el == null) return 0;
        return switch (el) {
            case STORM -> 0;
            case SOLAR -> 1;
            case VERDANT -> 2;
            case VOID -> 3;
            case COSMIC -> 4;
            case CRIMSON -> 5;
            case FROST -> 6;
        };
    }

    private static int[] range(int start, int count) {
        int[] out = new int[count];
        for (int i = 0; i < count; i++) {
            out[i] = start + i;
        }
        return out;
    }

    /** 7-frame 3D curved slash (6101..6149). */
    public static int[] slashFrames(WeaponElement el) {
        return range(6101 + elementIndex(el) * 7, 7);
    }

    /** 5-frame 360-degree 3D whirlwind (6151..6185). */
    public static int[] whirlwindFrames(WeaponElement el) {
        return range(6151 + elementIndex(el) * 5, 5);
    }

    /** 6-frame forward 3D thrust/pierce cone (6191..6232). */
    public static int[] pierceFrames(WeaponElement el) {
        return range(6191 + elementIndex(el) * 6, 6);
    }

    /** 5-frame forward charge wind cone (6241..6275). */
    public static int[] chargeFrames(WeaponElement el) {
        return range(6241 + elementIndex(el) * 5, 5);
    }

    /** 4-frame giant falling judgement sword (6281..6296). */
    public static int[] judgementSwordFrames(WeaponElement el) {
        int slot = switch (el != null ? el : WeaponElement.SOLAR) {
            case SOLAR, VERDANT -> 0;
            case VOID, COSMIC -> 1;
            case STORM, FROST -> 2;
            case CRIMSON -> 3;
        };
        return range(6281 + slot * 4, 4);
    }

    /** 4-frame hexagonal shield barrier (6301..6304). */
    public static int[] shieldBarrierFrames() {
        return range(6301, 4);
    }

    /** 3-frame animated ground magic/water rune seal (6311..6325). */
    public static int[] groundRuneFrames(WeaponElement el) {
        int slot = switch (el != null ? el : WeaponElement.STORM) {
            case STORM, FROST -> 0;
            case SOLAR -> 1;
            case VOID, COSMIC -> 2;
            case CRIMSON -> 3;
            case VERDANT -> 4;
        };
        return range(6311 + slot * 3, 3);
    }

    /** 5-frame chain hook (6331..6335). */
    public static int[] chainHookFrames() {
        return range(6331, 5);
    }

    /** Sculpted tidal wave model (6341..6343). */
    public static int tidalWaveCmd(WeaponElement el) {
        return switch (el != null ? el : WeaponElement.STORM) {
            case CRIMSON, SOLAR -> 6342;
            case VOID, COSMIC -> 6343;
            default -> 6341;
        };
    }

    /** Razor-sharp glowing anime judgment-cut laser beam (6351..6357). */
    public static int animeCutBeamCmd(WeaponElement el) {
        return 6351 + elementIndex(el);
    }

    public static ItemStack createShardItem(int cmd) {
        ItemStack stack = new ItemStack(Material.AMETHYST_SHARD);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setCustomModelData(cmd);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
