package com.kyroxova.storageplus.cabinets.tile;

import com.kyroxova.storageplus.cabinets.CabinetType;
import com.kyroxova.storageplus.cabinets.container.ContainerCabinet;
import com.kyroxova.storageplus.cabinets.data.CabinetItemEntry;
import com.kyroxova.storageplus.cabinets.data.MaterialHelper;
import com.kyroxova.storageplus.init.ModTileEntities;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.Direction;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class TileEntityUtilityCabinet extends TileEntity implements INamedContainerProvider {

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

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            return canAccept(stack);
        }
    };

    protected final LazyOptional<IItemHandler> handlerHolder = LazyOptional.of(() -> itemHandler);

    public TileEntityUtilityCabinet() {
        this(CabinetType.UTILITY);
    }

    public TileEntityUtilityCabinet(CabinetType type) {
        this(ModTileEntities.UTILITY_CABINET.get(), type);
    }

    public TileEntityUtilityCabinet(TileEntityType<?> tileEntityType, CabinetType type) {
        super(tileEntityType);
        this.type = type;
    }

    public CabinetType getCabinetType() {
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
        return stack.getItem().getDescriptionId();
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
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = level.getBlockState(worldPosition);
            level.sendBlockUpdated(worldPosition, state, state, 3);
        }
    }

    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
        if (cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return handlerHolder.cast();
        }
        return super.getCapability(cap, side);
    }

    public boolean isUsableByPlayer(PlayerEntity player) {
        if (level == null || level.getBlockEntity(worldPosition) != this) {
            return false;
        }
        return player.distanceToSqr((double) worldPosition.getX() + 0.5D, (double) worldPosition.getY() + 0.5D, (double) worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TranslationTextComponent("block.storageplus." + (type != null ? type.getRegistryName() : "utility_cabinet"));
    }

    @Nullable
    @Override
    public Container createMenu(int id, PlayerInventory inv, PlayerEntity p) {
        return new ContainerCabinet(id, inv, this);
    }

    @Override
    public CompoundNBT save(CompoundNBT compound) {
        super.save(compound);
        if (type != null) {
            compound.putString("CabinetType", type.name());
        }
        compound.putInt("TotalCount", totalCount);
        if (boundIdentifier != null) {
            compound.putString("BoundIdentifier", boundIdentifier);
        }

        ListNBT list = new ListNBT();
        for (CabinetItemEntry entry : entries) {
            CompoundNBT entryTag = new CompoundNBT();
            entry.writeToNBT(entryTag);
            list.add(entryTag);
        }
        compound.put("Entries", list);
        return compound;
    }

    @Override
    public void load(BlockState state, CompoundNBT compound) {
        super.load(state, compound);
        if (compound.contains("CabinetType")) {
            try {
                this.type = CabinetType.valueOf(compound.getString("CabinetType"));
            } catch (IllegalArgumentException ignored) {}
        }
        this.totalCount = compound.getInt("TotalCount");
        if (compound.contains("BoundIdentifier")) {
            this.boundIdentifier = compound.getString("BoundIdentifier");
        } else {
            this.boundIdentifier = null;
        }

        this.entries.clear();
        ListNBT list = compound.getList("Entries", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundNBT entryTag = list.getCompound(i);
            this.entries.add(CabinetItemEntry.readFromNBT(entryTag));
        }

        checkAutoUnbind();
    }

    @Nullable
    @Override
    public SUpdateTileEntityPacket getUpdatePacket() {
        return new SUpdateTileEntityPacket(worldPosition, 1, getUpdateTag());
    }

    @Override
    public CompoundNBT getUpdateTag() {
        return save(new CompoundNBT());
    }

    @Override
    public void onDataPacket(NetworkManager net, SUpdateTileEntityPacket pkt) {
        if (pkt != null && pkt.getTag() != null) {
            load(getBlockState(), pkt.getTag());
        }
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
                        return a.getPrototype().getHoverName().getString().compareToIgnoreCase(b.getPrototype().getHoverName().getString());
                    case 1: // Name A-Z
                        int n = a.getPrototype().getHoverName().getString().compareToIgnoreCase(b.getPrototype().getHoverName().getString());
                        if (n != 0) return n;
                        return Integer.compare(b.getCount(), a.getCount());
                    case 2: // Durability
                        int d = Integer.compare(a.getPrototype().getDamageValue(), b.getPrototype().getDamageValue());
                        if (d != 0) return d;
                        return a.getPrototype().getHoverName().getString().compareToIgnoreCase(b.getPrototype().getHoverName().getString());
                    case 3: // Item ID / Mod
                        String idA = a.getPrototype().getItem().getRegistryName() != null ? a.getPrototype().getItem().getRegistryName().toString() : "";
                        String idB = b.getPrototype().getItem().getRegistryName() != null ? b.getPrototype().getItem().getRegistryName().toString() : "";
                        int idCmp = idA.compareToIgnoreCase(idB);
                        if (idCmp != 0) return idCmp;
                        return Integer.compare(b.getCount(), a.getCount());
                    default:
                        return 0;
                }
            }
        });
        markDirtyAndSync();
    }
}
