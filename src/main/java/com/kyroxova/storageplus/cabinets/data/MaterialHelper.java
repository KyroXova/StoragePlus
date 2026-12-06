package com.kyroxova.storageplus.cabinets.data;

import net.minecraft.item.*;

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
        if (stack == null) {
            return false;
        }
        Item item = stack.getItem();
        if (item instanceof ItemPotion) {
            return true;
        }
        if (item instanceof ItemEnchantedBook) {
            return true;
        }
        return stack.getMaxStackSize() == 1;
    }

    public static boolean isPotion(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemPotion;
    }

    public static boolean isEnchantedBook(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemEnchantedBook;
    }

    public static boolean isWeaponOrTool(ItemStack stack) {
        if (stack == null) return false;
        Item item = stack.getItem();
        return item instanceof ItemSword || item instanceof ItemTool || item instanceof ItemBow || item instanceof ItemHoe || item instanceof ItemShears || item instanceof ItemFishingRod;
    }

    public static boolean isArmor(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemArmor;
    }

    public static boolean matchesCategory(ItemStack stack, int category) {
        if (stack == null) return false;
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
        if (stack == null) {
            return "UNKNOWN";
        }
        if (isPotion(stack)) {
            return "POTION";
        }
        if (isEnchantedBook(stack)) {
            return "ENCHANTED_BOOK";
        }

        Item item = stack.getItem();

        if (item instanceof ItemArmor) {
            ItemArmor.ArmorMaterial mat = ((ItemArmor) item).getArmorMaterial();
            if (mat != null) {
                return mat.name().toUpperCase();
            }
        }

        if (item instanceof ItemSword) {
            return ((ItemSword) item).getToolMaterialName().toUpperCase();
        }
        if (item instanceof ItemTool) {
            return ((ItemTool) item).getToolMaterialName().toUpperCase();
        }
        if (item instanceof ItemHoe) {
            return ((ItemHoe) item).getToolMaterialName().toUpperCase();
        }

        String name = Item.itemRegistry.getNameForObject(item);
        if (name != null) {
            String path = name.toLowerCase();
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
            if (path.contains("thaumium")) return "THAUMIUM";
            if (path.contains("voidmetal")) return "VOIDMETAL";
            if (path.contains("manasteel")) return "MANASTEEL";
            if (path.contains("terrasteel")) return "TERRASTEEL";
            if (path.contains("elementium")) return "ELEMENTIUM";

            return path.toUpperCase();
        }

        return "GEAR";
    }

    public static double getDurabilityRatio(ItemStack stack) {
        if (stack == null || !stack.isItemStackDamageable() || stack.getMaxDamage() <= 0) {
            return 1.0;
        }
        int remaining = stack.getMaxDamage() - stack.getItemDamage();
        return Math.max(0.0, (double) remaining / (double) stack.getMaxDamage());
    }

    public static boolean shouldVoid(ItemStack stack, int voidFilterIndex) {
        if (voidFilterIndex <= 0 || stack == null || !stack.isItemStackDamageable()) {
            return false;
        }
        double ratio = getDurabilityRatio(stack);
        switch (voidFilterIndex) {
            case 1:
                return ratio < 0.9999;
            case 2:
                return ratio <= 0.7501;
            case 3:
                return ratio <= 0.5001;
            case 4:
                return ratio <= 0.2501;
            case 5:
                return ratio <= 0.0101;
            default:
                return false;
        }
    }
}
