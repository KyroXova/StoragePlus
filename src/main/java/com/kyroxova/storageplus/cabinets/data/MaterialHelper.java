package com.kyroxova.storageplus.cabinets.data;

import net.minecraft.item.*;
import net.minecraft.util.ResourceLocation;

public class MaterialHelper {

    public static final String[] VOID_FILTER_LABELS = {
            "Void: OFF",
            "Void: <=99%",
            "Void: <=75%",
            "Void: <=50%",
            "Void: <=25%",
            "Void: <=1%"
    };

    public static boolean isQualifyingCabinetItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        if (item instanceof ItemPotion || item instanceof ItemSplashPotion || item instanceof ItemLingeringPotion) {
            return true;
        }
        if (item instanceof ItemEnchantedBook) {
            return true;
        }
        // General non-stackable rule
        return stack.getMaxStackSize() == 1;
    }

    public static boolean isPotion(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item instanceof ItemPotion || item instanceof ItemSplashPotion || item instanceof ItemLingeringPotion;
    }

    public static boolean isEnchantedBook(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.getItem() instanceof ItemEnchantedBook;
    }

    public static boolean isWeaponOrTool(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item instanceof ItemSword || item instanceof ItemTool || item instanceof ItemBow || item instanceof ItemHoe || item instanceof ItemShears || item instanceof ItemFishingRod || item instanceof ItemShield;
    }

    public static boolean isArmor(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.getItem() instanceof ItemArmor;
    }

    public static boolean matchesCategory(ItemStack stack, int category) {
        if (stack.isEmpty()) return false;
        switch (category) {
            case 1: // Weapons & Tools
                return isWeaponOrTool(stack);
            case 2: // Armor
                return isArmor(stack);
            case 3: // Potions
                return isPotion(stack);
            case 4: // Enchanted Books
                return isEnchantedBook(stack);
            case 0: // All
            default:
                return true;
        }
    }

    public static String getMaterialKind(ItemStack stack) {
        if (stack.isEmpty()) {
            return "UNKNOWN";
        }
        if (isPotion(stack)) {
            return "POTION";
        }
        if (isEnchantedBook(stack)) {
            return "ENCHANTED_BOOK";
        }

        Item item = stack.getItem();

        // 1. Armor
        if (item instanceof ItemArmor) {
            ItemArmor.ArmorMaterial mat = ((ItemArmor) item).getArmorMaterial();
            if (mat != null) {
                return mat.getName().toUpperCase();
            }
        }

        // 2. Swords & Tools
        if (item instanceof ItemSword) {
            return ((ItemSword) item).getToolMaterialName().toUpperCase();
        }
        if (item instanceof ItemTool) {
            return ((ItemTool) item).getToolMaterialName().toUpperCase();
        }
        if (item instanceof ItemHoe) {
            return ((ItemHoe) item).getMaterialName().toUpperCase();
        }

        // 3. Fallback Heuristics via Registry Name
        ResourceLocation reg = item.getRegistryName();
        if (reg != null) {
            String path = reg.getPath().toLowerCase();
            if (path.contains("diamond")) return "DIAMOND";
            if (path.contains("golden") || path.contains("gold")) return "GOLD";
            if (path.contains("iron")) return "IRON";
            if (path.contains("chain")) return "CHAIN";
            if (path.contains("leather")) return "LEATHER";
            if (path.contains("wooden") || path.contains("wood")) return "WOOD";
            if (path.contains("stone")) return "STONE";
            if (path.contains("copper")) return "COPPER";
            if (path.contains("bronze")) return "BRONZE";
            if (path.contains("steel")) return "STEEL";
            if (path.contains("silver")) return "SILVER";
            if (path.contains("tin")) return "TIN";
            if (path.contains("lead")) return "LEAD";
            if (path.contains("nickel")) return "NICKEL";
            if (path.contains("platinum")) return "PLATINUM";
            if (path.contains("electrum")) return "ELECTRUM";
            if (path.contains("invar")) return "INVAR";
            if (path.contains("thaumium")) return "THAUMIUM";
            if (path.contains("voidmetal")) return "VOIDMETAL";
            if (path.contains("manasteel")) return "MANASTEEL";
            if (path.contains("terrasteel")) return "TERRASTEEL";
            if (path.contains("elementium")) return "ELEMENTIUM";
            if (path.contains("netherite")) return "NETHERITE";

            return path.toUpperCase();
        }

        return "GEAR";
    }

    public static double getDurabilityRatio(ItemStack stack) {
        if (!stack.isItemStackDamageable() || stack.getMaxDamage() <= 0) {
            return 1.0;
        }
        int remaining = stack.getMaxDamage() - stack.getItemDamage();
        return Math.max(0.0, (double) remaining / (double) stack.getMaxDamage());
    }

    public static boolean shouldVoid(ItemStack stack, int voidFilterIndex) {
        if (voidFilterIndex <= 0 || !stack.isItemStackDamageable()) {
            return false;
        }
        double ratio = getDurabilityRatio(stack);
        switch (voidFilterIndex) {
            case 1: // Void <= 99% (i.e. even 1% damaged)
                return ratio < 0.9999;
            case 2: // Void <= 75%
                return ratio <= 0.7501;
            case 3: // Void <= 50%
                return ratio <= 0.5001;
            case 4: // Void <= 25%
                return ratio <= 0.2501;
            case 5: // Void <= 1%
                return ratio <= 0.0101;
            default:
                return false;
        }
    }
}
