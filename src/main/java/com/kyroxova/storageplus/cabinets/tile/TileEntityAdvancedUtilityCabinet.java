package com.kyroxova.storageplus.cabinets.tile;

import com.kyroxova.storageplus.cabinets.CabinetType;
import com.kyroxova.storageplus.cabinets.data.CabinetItemEntry;
import com.kyroxova.storageplus.cabinets.data.MaterialHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

public class TileEntityAdvancedUtilityCabinet extends TileEntityUtilityCabinet {

    private int voidFilterIndex = 0;
    private boolean universalMode = false;
    private boolean matchNbt = true;
    private boolean matchMeta = true;

    public TileEntityAdvancedUtilityCabinet() {
        this(CabinetType.ADVANCED_UTILITY);
    }

    public TileEntityAdvancedUtilityCabinet(CabinetType type) {
        super(type);
    }

    public int getVoidFilterIndex() {
        return voidFilterIndex;
    }

    public void setVoidFilterIndex(int voidFilterIndex) {
        this.voidFilterIndex = Math.max(0, Math.min(voidFilterIndex, MaterialHelper.VOID_FILTER_LABELS.length - 1));
        markDirtyAndSync();
    }

    public void cycleVoidFilter() {
        this.voidFilterIndex = (this.voidFilterIndex + 1) % MaterialHelper.VOID_FILTER_LABELS.length;
        markDirtyAndSync();
    }

    public boolean isUniversalMode() {
        return universalMode;
    }

    public void setUniversalMode(boolean universalMode) {
        this.universalMode = universalMode;
        markDirtyAndSync();
    }

    public void toggleUniversalMode() {
        this.universalMode = !this.universalMode;
        markDirtyAndSync();
    }

    public boolean isMatchNbt() {
        return matchNbt;
    }

    public void setMatchNbt(boolean matchNbt) {
        this.matchNbt = matchNbt;
        markDirtyAndSync();
    }

    public void toggleMatchNbt() {
        this.matchNbt = !this.matchNbt;
        markDirtyAndSync();
    }

    public boolean isMatchMeta() {
        return matchMeta;
    }

    public void setMatchMeta(boolean matchMeta) {
        this.matchMeta = matchMeta;
        markDirtyAndSync();
    }

    public void toggleMatchMeta() {
        this.matchMeta = !this.matchMeta;
        markDirtyAndSync();
    }

    @Override
    public boolean canAccept(ItemStack stack) {
        if (!MaterialHelper.isQualifyingCabinetItem(stack)) {
            return false;
        }

        if (MaterialHelper.shouldVoid(stack, voidFilterIndex)) {
            return true;
        }

        if (totalCount >= getMaxCapacity()) {
            return false;
        }

        if (universalMode) {
            return true;
        }

        if (!isBound()) {
            return true;
        }

        String itemMaterial = MaterialHelper.getMaterialKind(stack);
        return boundIdentifier.equals(itemMaterial);
    }

    @Override
    public ItemStack insertItem(ItemStack stack, boolean simulate) {
        if (stack == null || !canAccept(stack)) {
            return stack;
        }

        if (MaterialHelper.shouldVoid(stack, voidFilterIndex)) {
            if (!simulate) {
                markDirtyAndSync();
            }
            return null;
        }

        int availableSpace = getMaxCapacity() - totalCount;
        if (availableSpace <= 0) {
            return stack;
        }

        int toInsert = Math.min(stack.stackSize, availableSpace);
        if (!simulate) {
            if (!universalMode && !isBound()) {
                this.boundIdentifier = MaterialHelper.getMaterialKind(stack);
            }

            boolean merged = false;
            for (CabinetItemEntry entry : entries) {
                if (entry.matches(stack, matchNbt, matchMeta)) {
                    entry.addCount(toInsert);
                    merged = true;
                    break;
                }
            }

            if (!merged) {
                entries.add(new CabinetItemEntry(stack, toInsert));
            }

            totalCount += toInsert;
            markDirtyAndSync();
        }

        if (toInsert >= stack.stackSize) {
            return null;
        } else {
            ItemStack remainder = stack.copy();
            remainder.stackSize -= toInsert;
            return remainder;
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setInteger("VoidFilterIndex", voidFilterIndex);
        compound.setBoolean("UniversalMode", universalMode);
        compound.setBoolean("MatchNbt", matchNbt);
        compound.setBoolean("MatchMeta", matchMeta);
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        this.voidFilterIndex = compound.getInteger("VoidFilterIndex");
        this.universalMode = compound.getBoolean("UniversalMode");
        this.matchNbt = !compound.hasKey("MatchNbt") || compound.getBoolean("MatchNbt");
        this.matchMeta = !compound.hasKey("MatchMeta") || compound.getBoolean("MatchMeta");
    }
}
