package com.kyroxova.storageplus.cabinets.tile;

import com.kyroxova.storageplus.cabinets.CabinetType;
import com.kyroxova.storageplus.cabinets.data.CabinetItemEntry;
import com.kyroxova.storageplus.cabinets.data.MaterialHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.List;

public class TileEntityUtilityCabinet extends TileEntity implements ISidedInventory {

    protected CabinetType type;
    protected final List<CabinetItemEntry> entries = new ArrayList<CabinetItemEntry>();
    protected int totalCount = 0;
    protected String boundIdentifier = null;

    public TileEntityUtilityCabinet() {
        this(CabinetType.UTILITY);
    }

    public TileEntityUtilityCabinet(CabinetType type) {
        this.type = type;
    }

    public CabinetType getType() {
        return type;
    }

    public List<CabinetItemEntry> getEntries() {
        return entries;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public int getMaxCapacity() {
        return type != null ? type.getMaxCapacity() : 108;
    }

    public String getBoundIdentifier() {
        return boundIdentifier;
    }

    public boolean isBound() {
        return boundIdentifier != null && !boundIdentifier.isEmpty();
    }

    public boolean canAccept(ItemStack stack) {
        if (!MaterialHelper.isQualifyingCabinetItem(stack)) {
            return false;
        }
        if (totalCount >= getMaxCapacity()) {
            return false;
        }
        if (!isBound()) {
            return true;
        }

        String itemBinding = getStackBindingKey(stack);
        return boundIdentifier.equals(itemBinding);
    }

    protected String getStackBindingKey(ItemStack stack) {
        if (MaterialHelper.isPotion(stack)) {
            return "POTION";
        }
        if (MaterialHelper.isEnchantedBook(stack)) {
            return "ENCHANTED_BOOK";
        }
        String name = Item.itemRegistry.getNameForObject(stack.getItem());
        if (name != null) {
            return name;
        }
        return stack.getItem().getUnlocalizedName();
    }

    public ItemStack insertItem(ItemStack stack, boolean simulate) {
        if (stack == null || !canAccept(stack)) {
            return stack;
        }

        int availableSpace = getMaxCapacity() - totalCount;
        if (availableSpace <= 0) {
            return stack;
        }

        int toInsert = Math.min(stack.stackSize, availableSpace);
        if (!simulate) {
            if (!isBound()) {
                this.boundIdentifier = getStackBindingKey(stack);
            }

            boolean merged = false;
            for (CabinetItemEntry entry : entries) {
                if (entry.matches(stack, true, true)) {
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

    public ItemStack extractItem(int slotIndex, int maxAmount, boolean simulate) {
        if (slotIndex < 0 || slotIndex >= entries.size() || maxAmount <= 0) {
            return null;
        }

        CabinetItemEntry entry = entries.get(slotIndex);
        int extract = Math.min(maxAmount, entry.getCount());
        ItemStack result = entry.createExtractionStack(extract);

        if (!simulate) {
            entry.shrinkCount(extract);
            totalCount -= extract;
            if (entry.getCount() <= 0) {
                entries.remove(slotIndex);
            }
            checkAutoUnbind();
            markDirtyAndSync();
        }

        return result;
    }

    public void checkAutoUnbind() {
        if (totalCount <= 0 || entries.isEmpty()) {
            totalCount = 0;
            entries.clear();
            boundIdentifier = null;
        }
    }

    public void markDirtyAndSync() {
        markDirty();
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    @Override
    public int getSizeInventory() {
        return entries.size() + 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (slot >= 0 && slot < entries.size()) {
            CabinetItemEntry entry = entries.get(slot);
            int limit = Math.min(entry.getPrototype().getMaxStackSize(), entry.getCount());
            return entry.createExtractionStack(limit);
        }
        return null;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        if (slot >= 0 && slot < entries.size()) {
            return extractItem(slot, amount, false);
        }
        return null;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (stack != null) {
            insertItem(stack, false);
        }
    }

    @Override
    public String getInventoryName() {
        return type != null ? "tile.storageplus." + type.getRegistryName() + ".name" : "Utility Cabinet";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        if (worldObj == null || worldObj.getTileEntity(xCoord, yCoord, zCoord) != this) {
            return false;
        }
        return player.getDistanceSq((double) xCoord + 0.5D, (double) yCoord + 0.5D, (double) zCoord + 0.5D) <= 64.0D;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return canAccept(stack);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        int[] slots = new int[entries.size() + 1];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = i;
        }
        return slots;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return canAccept(stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return slot >= 0 && slot < entries.size();
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        if (type != null) {
            compound.setString("CabinetType", type.name());
        }
        compound.setInteger("TotalCount", totalCount);
        if (boundIdentifier != null) {
            compound.setString("BoundIdentifier", boundIdentifier);
        }

        NBTTagList list = new NBTTagList();
        for (CabinetItemEntry entry : entries) {
            NBTTagCompound entryTag = new NBTTagCompound();
            entry.writeToNBT(entryTag);
            list.appendTag(entryTag);
        }
        compound.setTag("Entries", list);
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        if (compound.hasKey("CabinetType")) {
            try {
                this.type = CabinetType.valueOf(compound.getString("CabinetType"));
            } catch (IllegalArgumentException ignored) {}
        }
        this.totalCount = compound.getInteger("TotalCount");
        if (compound.hasKey("BoundIdentifier")) {
            this.boundIdentifier = compound.getString("BoundIdentifier");
        } else {
            this.boundIdentifier = null;
        }

        this.entries.clear();
        NBTTagList list = compound.getTagList("Entries", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entryTag = list.getCompoundTagAt(i);
            CabinetItemEntry entry = CabinetItemEntry.readFromNBT(entryTag);
            if (entry != null) {
                this.entries.add(entry);
            }
        }

        checkAutoUnbind();
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        readFromNBT(pkt.func_148857_g());
    }

    public void sortItems(final int sortMode) {
        if (entries.size() <= 1) return;
        java.util.Collections.sort(entries, new java.util.Comparator<CabinetItemEntry>() {
            @Override
            public int compare(CabinetItemEntry a, CabinetItemEntry b) {
                switch (sortMode) {
                    case 0: // Count descending
                        int c = Integer.compare(b.getCount(), a.getCount());
                        if (c != 0) return c;
                        return a.getPrototype().getDisplayName().compareToIgnoreCase(b.getPrototype().getDisplayName());
                    case 1: // Name A-Z
                        int n = a.getPrototype().getDisplayName().compareToIgnoreCase(b.getPrototype().getDisplayName());
                        if (n != 0) return n;
                        return Integer.compare(b.getCount(), a.getCount());
                    case 2: // Durability
                        int d = Integer.compare(a.getPrototype().getItemDamage(), b.getPrototype().getItemDamage());
                        if (d != 0) return d;
                        return a.getPrototype().getDisplayName().compareToIgnoreCase(b.getPrototype().getDisplayName());
                    case 3: // ID / Mod
                    default:
                        String idA = net.minecraft.item.Item.itemRegistry.getNameForObject(a.getPrototype().getItem());
                        String idB = net.minecraft.item.Item.itemRegistry.getNameForObject(b.getPrototype().getItem());
                        if (idA == null) idA = "";
                        if (idB == null) idB = "";
                        return idA.compareToIgnoreCase(idB);
                }
            }
        });
        markDirtyAndSync();
    }
}
