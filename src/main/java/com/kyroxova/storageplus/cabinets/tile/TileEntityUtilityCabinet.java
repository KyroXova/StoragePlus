package com.kyroxova.storageplus.cabinets.tile;

import com.kyroxova.storageplus.cabinets.CabinetType;
import com.kyroxova.storageplus.cabinets.data.CabinetItemEntry;
import com.kyroxova.storageplus.cabinets.data.MaterialHelper;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class TileEntityUtilityCabinet extends TileEntity {

    protected CabinetType type;
    protected final List<CabinetItemEntry> entries = new ArrayList<>();
    protected int totalCount = 0;
    protected String boundIdentifier = null;

    protected final IItemHandler itemHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return entries.size() + 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (slot >= 0 && slot < entries.size()) {
                CabinetItemEntry entry = entries.get(slot);
                int limit = Math.min(entry.getPrototype().getMaxStackSize(), entry.getCount());
                return entry.createExtractionStack(limit);
            }
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return TileEntityUtilityCabinet.this.insertItem(stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot >= 0 && slot < entries.size()) {
                return TileEntityUtilityCabinet.this.extractItem(slot, amount, simulate);
            }
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }
    };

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
        if (stack.getItem().getRegistryName() != null) {
            return stack.getItem().getRegistryName().toString();
        }
        return stack.getItem().getTranslationKey();
    }

    public ItemStack insertItem(ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !canAccept(stack)) {
            return stack;
        }

        int availableSpace = getMaxCapacity() - totalCount;
        if (availableSpace <= 0) {
            return stack;
        }

        int toInsert = Math.min(stack.getCount(), availableSpace);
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

        if (toInsert >= stack.getCount()) {
            return ItemStack.EMPTY;
        } else {
            ItemStack remainder = stack.copy();
            remainder.shrink(toInsert);
            return remainder;
        }
    }

    public ItemStack extractItem(int slotIndex, int maxAmount, boolean simulate) {
        if (slotIndex < 0 || slotIndex >= entries.size() || maxAmount <= 0) {
            return ItemStack.EMPTY;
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
        if (world != null && !world.isRemote) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    public void sortItems(int sortMode) {
        if (entries.size() <= 1) return;
        entries.sort((a, b) -> {
            switch (sortMode) {
                case 0: // Count descending
                    int c = Integer.compare(b.getCount(), a.getCount());
                    if (c != 0) return c;
                    return a.getPrototype().getDisplayName().compareToIgnoreCase(b.getPrototype().getDisplayName());
                case 1: // Name A-Z
                    int n = a.getPrototype().getDisplayName().compareToIgnoreCase(b.getPrototype().getDisplayName());
                    if (n != 0) return n;
                    return Integer.compare(b.getCount(), a.getCount());
                case 2: // Durability (least damaged first)
                    int d = Integer.compare(a.getPrototype().getItemDamage(), b.getPrototype().getItemDamage());
                    if (d != 0) return d;
                    return a.getPrototype().getDisplayName().compareToIgnoreCase(b.getPrototype().getDisplayName());
                case 3: // ID / Mod
                default:
                    net.minecraft.util.ResourceLocation idA = a.getPrototype().getItem().getRegistryName();
                    net.minecraft.util.ResourceLocation idB = b.getPrototype().getItem().getRegistryName();
                    String sA = idA != null ? idA.toString() : "";
                    String sB = idB != null ? idB.toString() : "";
                    return sA.compareToIgnoreCase(sB);
            }
        });
        markDirtyAndSync();
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return true;
        }
        return super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(itemHandler);
        }
        return super.getCapability(capability, facing);
    }

    public boolean isUsableByPlayer(EntityPlayer player) {
        if (world == null || world.getTileEntity(pos) != this) {
            return false;
        }
        return player.getDistanceSq((double) pos.getX() + 0.5D, (double) pos.getY() + 0.5D, (double) pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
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
        return compound;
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
            this.entries.add(CabinetItemEntry.readFromNBT(entryTag));
        }

        checkAutoUnbind();
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 1, getUpdateTag());
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        readFromNBT(pkt.getNbtCompound());
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newSate) {
        return oldState.getBlock() != newSate.getBlock();
    }
}
