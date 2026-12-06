package com.kyroxova.storageplus.cabinets.data;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;

public class CabinetItemEntry {

    private final ItemStack prototype;
    private int count;

    public CabinetItemEntry(ItemStack stack, int count) {
        this.prototype = stack.copy();
        this.prototype.setCount(1);
        this.count = count;
    }

    public ItemStack getPrototype() {
        return prototype;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public void addCount(int amount) {
        this.count += amount;
    }

    public void shrinkCount(int amount) {
        this.count -= amount;
        if (this.count < 0) {
            this.count = 0;
        }
    }

    public boolean matches(ItemStack other, boolean matchNbt, boolean matchDamage) {
        if (other.isEmpty() || other.getItem() != prototype.getItem()) {
            return false;
        }
        if (matchDamage && other.getDamageValue() != prototype.getDamageValue()) {
            return false;
        }
        if (matchNbt) {
            return ItemStack.tagMatches(prototype, other);
        }
        return true;
    }

    public ItemStack getSingleStack() {
        ItemStack copy = prototype.copy();
        copy.setCount(1);
        return copy;
    }

    public ItemStack createExtractionStack(int maxAmount) {
        int extract = Math.min(maxAmount, count);
        ItemStack copy = prototype.copy();
        copy.setCount(extract);
        return copy;
    }

    public CompoundNBT writeToNBT(CompoundNBT tag) {
        CompoundNBT itemTag = new CompoundNBT();
        prototype.save(itemTag);
        tag.put("Item", itemTag);
        tag.putInt("Count", count);
        return tag;
    }

    public static CabinetItemEntry readFromNBT(CompoundNBT tag) {
        CompoundNBT itemTag = tag.getCompound("Item");
        ItemStack stack = ItemStack.of(itemTag);
        int count = tag.getInt("Count");
        if (count <= 0) {
            count = stack.getCount();
        }
        return new CabinetItemEntry(stack, count);
    }
}
