package com.kyroxova.storageplus.cabinets.data;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

public class CabinetItemEntry {

    private final ItemStack prototype;
    private int count;

    public CabinetItemEntry(ItemStack stack, int count) {
        this.prototype = stack.copy();
        this.prototype.stackSize = 1;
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
        if (other == null || other.getItem() != prototype.getItem()) {
            return false;
        }
        if (matchDamage && other.getItemDamage() != prototype.getItemDamage()) {
            return false;
        }
        if (matchNbt) {
            return ItemStack.areItemStackTagsEqual(prototype, other);
        }
        return true;
    }

    public ItemStack getSingleStack() {
        ItemStack copy = prototype.copy();
        copy.stackSize = 1;
        return copy;
    }

    public ItemStack createExtractionStack(int maxAmount) {
        int extract = Math.min(maxAmount, count);
        ItemStack copy = prototype.copy();
        copy.stackSize = extract;
        return copy;
    }

    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagCompound itemTag = new NBTTagCompound();
        prototype.writeToNBT(itemTag);
        tag.setTag("Item", itemTag);
        tag.setInteger("Count", count);
        return tag;
    }

    public static CabinetItemEntry readFromNBT(NBTTagCompound tag) {
        NBTTagCompound itemTag = tag.getCompoundTag("Item");
        ItemStack stack = ItemStack.loadItemStackFromNBT(itemTag);
        int count = tag.getInteger("Count");
        if (stack != null) {
            if (count <= 0) {
                count = stack.stackSize;
            }
            return new CabinetItemEntry(stack, count);
        }
        return null;
    }
}
