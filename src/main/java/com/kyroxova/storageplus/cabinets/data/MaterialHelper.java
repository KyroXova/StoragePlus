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
        if (item instanceof PotionItem || item instanceof SplashPotionItem || item instanceof LingeringPotionItem) {
            return true;
        }
        if (item instanceof EnchantedBookItem) {
            return true;
        }
        return stack.getMaxStackSize() == 1;
    }

    public static boolean isPotion(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item instanceof PotionItem || item instanceof SplashPotionItem || item instanceof LingeringPotionItem;
    }

    public static boolean isEnchantedBook(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.getItem() instanceof EnchantedBookItem;
    }

    public static boolean isWeaponOrTool(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item instanceof SwordItem || item instanceof ToolItem || item instanceof ShootableItem
                || item instanceof FishingRodItem || item instanceof ShearsItem
                || item instanceof TridentItem || item instanceof ShieldItem
                || (stack.isDamageableItem() && !isArmor(stack));
    }

    public static boolean isArmor(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.getItem() instanceof ArmorItem;
    }

    public static boolean matchesCategory(ItemStack stack, int category) {
        if (stack.isEmpty()) return false;
        switch (category) {
            case 0: // ALL
                return true;
            case 1: // Weapons & Tools
                return isWeaponOrTool(stack);
            case 2: // Armor
                return isArmor(stack);
            case 3: // Potions
                return isPotion(stack);
            case 4: // Enchanted Books
                return isEnchantedBook(stack);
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

        if (item instanceof ArmorItem) {
            IArmorMaterial mat = ((ArmorItem) item).getMaterial();
            if (mat != null) {
                return mat.getName().toUpperCase();
            }
        }

        if (item instanceof TieredItem) {
            IItemTier tier = ((TieredItem) item).getTier();
            if (tier != null) {
                return tier.toString().toUpperCase();
            }
        }

        ResourceLocation reg = item.getRegistryName();
        if (reg != null) {
            String path = reg.getPath().toLowerCase();
            if (path.contains("diamond")) return "DIAMOND";
            if (path.contains("golden") || path.contains("gold")) return "GOLD";
            if (path.contains("netherite")) return "NETHERITE";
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

            return path.toUpperCase();
        }

        return "GEAR";
    }

    public static double getDurabilityRatio(ItemStack stack) {
        if (!stack.isDamageableItem() || stack.getMaxDamage() <= 0) {
            return 1.0;
        }
        int remaining = stack.getMaxDamage() - stack.getDamageValue();
        return Math.max(0.0, (double) remaining / (double) stack.getMaxDamage());
    }

    public static boolean shouldVoid(ItemStack stack, int voidFilterIndex) {
        if (voidFilterIndex <= 0 || !stack.isDamageableItem()) {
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
