package com.apexsions.fishing.listener;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.service.AutoCatchRodManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Safely preserves custom fishing rod PDC tags, unbreakable flag, CustomModelData, and legal enchantments
 * in Anvils while respecting ApexsionsCustomEnchants' CustomAnvilListener and blocking illegal merges
 * or MiniMessage injection via rename text.
 */
public class RodAnvilMergeListener implements Listener {

    private static final Set<Enchantment> LEGAL_ROD_ENCHANTS = Set.of(
            Enchantment.LURE,
            Enchantment.LUCK_OF_THE_SEA,
            Enchantment.UNBREAKING,
            Enchantment.MENDING,
            Enchantment.VANISHING_CURSE
    );

    private final ApexsionsFishing plugin;
    private final PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();
    private final String fishingNamespace;

    public RodAnvilMergeListener(ApexsionsFishing plugin) {
        this.plugin = plugin;
        this.fishingNamespace = plugin.getName().toLowerCase(Locale.ROOT);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        AnvilInventory inv = event.getInventory();
        ItemStack first = inv.getItem(0);
        ItemStack second = inv.getItem(1);

        if (first == null || first.getType() != Material.FISHING_ROD) {
            return;
        }

        AutoCatchRodManager mgr = plugin.getRodManager();
        boolean firstIsCustom = mgr.isCustomRod(first);
        boolean secondPresent = second != null && !second.getType().isAir();
        boolean secondIsCustom = secondPresent && mgr.isCustomRod(second);

        if (!firstIsCustom && !secondIsCustom) {
            return;
        }

        String renameText = inv.getRenameText();

        // Case 1: Rename-only (second slot empty)
        if (!secondPresent) {
            ItemStack existing = event.getResult();
            if (existing == null || existing.getType().isAir()) {
                return;
            }
            ItemStack renamed = existing.clone();
            ItemMeta meta = renamed.getItemMeta();
            ItemMeta firstMeta = first.getItemMeta();
            if (meta != null && firstMeta != null) {
                applySafeRename(meta, firstMeta, firstMeta, renameText);
                renamed.setItemMeta(meta);
                event.setResult(renamed);
            }
            return;
        }

        // Case 2: If second is a custom enchant book (non-fishing PDC keys, e.g. ApexsionsCustomEnchants),
        // DO NOT overwrite event.getResult() prepared by CustomAnvilListener!
        if (second.getType() == Material.ENCHANTED_BOOK && hasForeignPdcKeys(second)) {
            return;
        }

        // Only allow merging with another FISHING_ROD or a vanilla ENCHANTED_BOOK with legal rod enchantments
        if (second.getType() != Material.FISHING_ROD && second.getType() != Material.ENCHANTED_BOOK) {
            return;
        }

        Map<Enchantment, Integer> legalEnchantsToMerge = extractLegalRodEnchants(second);
        if (second.getType() == Material.ENCHANTED_BOOK && legalEnchantsToMerge.isEmpty()) {
            // Never allow illegal enchant books (Sharpness, Protection, etc.) on custom rods
            return;
        }

        // Determine template rod holding custom rod metadata
        ItemStack baseTemplate = firstIsCustom ? first : second;
        ItemMeta templateMeta = baseTemplate.getItemMeta();
        ItemMeta firstMeta = first.getItemMeta();
        if (templateMeta == null || firstMeta == null) return;

        // Respect existing event.getResult() (e.g., if CustomAnvilListener merged custom enchants from rod+rod!)
        ItemStack existingResult = event.getResult();
        boolean hadCustomResult = existingResult != null && !existingResult.getType().isAir();
        ItemStack result = hadCustomResult ? existingResult.clone() : first.clone();
        ItemMeta resultMeta = result.getItemMeta();
        if (resultMeta == null) return;

        // Copy all Fishing Rod PDC tags from baseTemplate without erasing any existing CustomEnchants PDC keys
        copyCustomRodPdc(mgr, templateMeta.getPersistentDataContainer(), resultMeta.getPersistentDataContainer());

        // Copy unbreakable & CustomModelData properly (crucial when slot 0 is vanilla rod and slot 1 is custom rod)
        if (templateMeta.isUnbreakable()) {
            resultMeta.setUnbreakable(true);
        }
        if (templateMeta.hasCustomModelData()) {
            resultMeta.setCustomModelData(templateMeta.getCustomModelData());
        }

        // Merge ONLY legal fishing rod enchantments from the secondary item
        boolean anyEnchantChange = false;
        for (Map.Entry<Enchantment, Integer> entry : legalEnchantsToMerge.entrySet()) {
            Enchantment ench = entry.getKey();
            int newLvl = entry.getValue();
            int curLvl = resultMeta.getEnchantLevel(ench);
            int finalLvl;
            if (curLvl > 0) {
                finalLvl = (curLvl == newLvl) ? Math.min(ench.getMaxLevel(), curLvl + 1) : Math.max(curLvl, newLvl);
            } else {
                finalLvl = Math.min(ench.getMaxLevel(), newLvl);
            }
            if (finalLvl != curLvl) {
                resultMeta.addEnchant(ench, finalLvl, false);
                anyEnchantChange = true;
            }
        }

        // Repair durability when combining two fishing rods (if not unbreakable)
        boolean repaired = false;
        if (second.getType() == Material.FISHING_ROD
                && !resultMeta.isUnbreakable()
                && resultMeta instanceof Damageable resDmg
                && second.getItemMeta() instanceof Damageable secDmg) {
            int maxDur = Material.FISHING_ROD.getMaxDurability();
            int curDmg = resDmg.getDamage();
            if (curDmg > 0) {
                int secDur = maxDur - secDmg.getDamage();
                int bonus = (int) (maxDur * 0.12);
                int newDmg = Math.max(0, curDmg - (secDur + bonus));
                if (newDmg != curDmg) {
                    resDmg.setDamage(newDmg);
                    repaired = true;
                }
            }
        }

        // Preserve lore without clobbering CustomEnchants lore prepared on event.getResult()
        if (!firstIsCustom && secondIsCustom && templateMeta.hasLore()) {
            List<Component> templateLore = templateMeta.lore();
            if (templateLore != null && !templateLore.isEmpty()) {
                if (!resultMeta.hasLore()) {
                    resultMeta.lore(new ArrayList<>(templateLore));
                } else if (!hasForeignPdcKeys(result)) {
                    resultMeta.lore(new ArrayList<>(templateLore));
                } else {
                    // Merge CustomEnchants lore lines already on result with custom rod template lore
                    List<Component> mergedLore = new ArrayList<>(resultMeta.lore());
                    mergedLore.add(Component.empty());
                    mergedLore.addAll(templateLore);
                    resultMeta.lore(mergedLore);
                }
            }
        } else if (!resultMeta.hasLore() && templateMeta.hasLore()) {
            resultMeta.lore(templateMeta.lore());
        }

        // Sanitize rename text with plain Component.text() (never mm.deserialize!)
        boolean renamed = applySafeRename(resultMeta, templateMeta, firstMeta, renameText);

        // Ensure an actual operation occurred
        if (!hadCustomResult && !anyEnchantChange && !repaired && !renamed && firstIsCustom == secondIsCustom) {
            if (second.getType() == Material.ENCHANTED_BOOK) {
                return;
            }
        }

        result.setItemMeta(resultMeta);
        event.setResult(result);
        inv.setRepairCost(Math.max(1, inv.getRepairCost()));
    }

    private boolean hasForeignPdcKeys(@Nullable ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        for (NamespacedKey key : meta.getPersistentDataContainer().getKeys()) {
            String ns = key.getNamespace().toLowerCase(Locale.ROOT);
            if (!ns.equals(fishingNamespace) && !ns.equals("minecraft")) {
                // Allow apexsions:min_level on fishing rods, treat all other namespaces/keys (e.g. apexsionscustomenchants) as foreign
                if (ns.equals("apexsions") && key.getKey().equals("min_level")) {
                    continue;
                }
                return true;
            }
        }
        return false;
    }

    private Map<Enchantment, Integer> extractLegalRodEnchants(ItemStack item) {
        Map<Enchantment, Integer> source;
        if (item.getItemMeta() instanceof EnchantmentStorageMeta bookMeta) {
            source = bookMeta.getStoredEnchants();
        } else if (item.hasItemMeta()) {
            source = item.getItemMeta().getEnchants();
        } else {
            return Map.of();
        }

        Map<Enchantment, Integer> legal = new LinkedHashMap<>();
        for (Map.Entry<Enchantment, Integer> entry : source.entrySet()) {
            if (LEGAL_ROD_ENCHANTS.contains(entry.getKey()) && entry.getValue() != null && entry.getValue() > 0) {
                legal.put(entry.getKey(), entry.getValue());
            }
        }
        return legal;
    }

    private void copyCustomRodPdc(AutoCatchRodManager mgr, PersistentDataContainer src, PersistentDataContainer dst) {
        if (src.has(mgr.keyAutoCatch, PersistentDataType.BYTE)) {
            Byte val = src.get(mgr.keyAutoCatch, PersistentDataType.BYTE);
            if (val != null) dst.set(mgr.keyAutoCatch, PersistentDataType.BYTE, val);
        }
        if (src.has(mgr.keyLuckBonus, PersistentDataType.DOUBLE)) {
            Double val = src.get(mgr.keyLuckBonus, PersistentDataType.DOUBLE);
            if (val != null) dst.set(mgr.keyLuckBonus, PersistentDataType.DOUBLE, val);
        }
        if (src.has(mgr.keyWeightBonus, PersistentDataType.DOUBLE)) {
            Double val = src.get(mgr.keyWeightBonus, PersistentDataType.DOUBLE);
            if (val != null) dst.set(mgr.keyWeightBonus, PersistentDataType.DOUBLE, val);
        }
        if (src.has(mgr.keyCatchSpeed, PersistentDataType.INTEGER)) {
            Integer val = src.get(mgr.keyCatchSpeed, PersistentDataType.INTEGER);
            if (val != null) dst.set(mgr.keyCatchSpeed, PersistentDataType.INTEGER, val);
        }
        if (src.has(mgr.keyOrigin, PersistentDataType.STRING)) {
            String val = src.get(mgr.keyOrigin, PersistentDataType.STRING);
            if (val != null) dst.set(mgr.keyOrigin, PersistentDataType.STRING, val);
        }
        if (src.has(mgr.keyRodId, PersistentDataType.STRING)) {
            String val = src.get(mgr.keyRodId, PersistentDataType.STRING);
            if (val != null) dst.set(mgr.keyRodId, PersistentDataType.STRING, val);
        }
        if (src.has(mgr.keyMinLevel, PersistentDataType.INTEGER)) {
            Integer val = src.get(mgr.keyMinLevel, PersistentDataType.INTEGER);
            if (val != null) dst.set(mgr.keyMinLevel, PersistentDataType.INTEGER, val);
        }
    }

    /**
     * Applies plain-text rename using Component.text() ONLY if the player actually typed a new name.
     * Prevents MiniMessage injection while preserving original styled display names on enchant-only merges.
     */
    private boolean applySafeRename(ItemMeta resultMeta, ItemMeta templateMeta, ItemMeta firstMeta, @Nullable String renameText) {
        String templatePlain = templateMeta.hasDisplayName() && templateMeta.displayName() != null
                ? plain.serialize(templateMeta.displayName())
                : "";
        String firstPlain = firstMeta.hasDisplayName() && firstMeta.displayName() != null
                ? plain.serialize(firstMeta.displayName())
                : "";

        if (renameText != null && !renameText.isBlank()
                && !renameText.equals(templatePlain)
                && !renameText.equals(firstPlain)) {
            resultMeta.displayName(Component.text(renameText));
            return true;
        }
        if (templateMeta.hasDisplayName()) {
            resultMeta.displayName(templateMeta.displayName());
        }
        return false;
    }
}
