package com.kyroxova.storageplus.cabinets.container;

import com.kyroxova.storageplus.cabinets.CabinetType;
import com.kyroxova.storageplus.cabinets.data.CabinetItemEntry;
import com.kyroxova.storageplus.cabinets.tile.TileEntityAdvancedUtilityCabinet;
import com.kyroxova.storageplus.cabinets.tile.TileEntityUtilityCabinet;
import com.kyroxova.storageplus.init.ModContainers;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.ClickType;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.IContainerListener;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;

import com.kyroxova.storageplus.cabinets.data.MaterialHelper;
import java.util.ArrayList;
import java.util.List;

public class ContainerCabinet extends Container {

    private final TileEntityUtilityCabinet tileEntity;
    private final CabinetType type;
    private int scrollRow = 0;
    private int categoryFilter = 0; // 0: ALL, 1: Weapons/Tools, 2: Armor, 3: Potions, 4: Books

    private int lastTotalCount = -1;
    private int lastVoidFilter = -1;
    private int lastUniversalMode = -1;
    private int lastMatchNbt = -1;
    private int lastMatchMeta = -1;

    public static ContainerCabinet createClientContainer(int windowId, PlayerInventory playerInventory, PacketBuffer data) {
        BlockPos pos = data.readBlockPos();
        CabinetType type = data.readEnum(CabinetType.class);
        TileEntity te = playerInventory.player.level.getBlockEntity(pos);
        if (te instanceof TileEntityUtilityCabinet) {
            return new ContainerCabinet(windowId, playerInventory, (TileEntityUtilityCabinet) te);
        }
        return new ContainerCabinet(windowId, playerInventory, new TileEntityUtilityCabinet(type));
    }

    public ContainerCabinet(int windowId, PlayerInventory playerInventory, TileEntityUtilityCabinet tileEntity) {
        super(ModContainers.CABINET.get(), windowId);
        this.tileEntity = tileEntity;
        this.type = tileEntity.getCabinetType();

        // 54 Cabinet Slots
        for (int row = 0; row < CabinetType.VISIBLE_ROWS; row++) {
            for (int col = 0; col < CabinetType.VISIBLE_COLS; col++) {
                int slotIndex = col + row * CabinetType.VISIBLE_COLS;
                this.addSlot(new SlotCabinet(this, tileEntity, slotIndex, 8 + col * 18, 18 + row * 18));
            }
        }

        // Player Inventory
        int playerInvX = 8;
        int playerInvY = 140;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, playerInvX + col * 18, playerInvY + row * 18));
            }
        }

        // Player Hotbar
        int hotbarY = 198;
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, playerInvX + col * 18, hotbarY));
        }

        this.addDataSlot(new net.minecraft.util.IntReferenceHolder() {
            @Override
            public int get() {
                return tileEntity.getTotalCount();
            }

            @Override
            public void set(int value) {
            }
        });

        this.addDataSlot(new net.minecraft.util.IntReferenceHolder() {
            @Override
            public int get() {
                return (tileEntity instanceof TileEntityAdvancedUtilityCabinet) ? ((TileEntityAdvancedUtilityCabinet) tileEntity).getVoidFilterIndex() : 0;
            }

            @Override
            public void set(int value) {
                if (tileEntity instanceof TileEntityAdvancedUtilityCabinet) {
                    ((TileEntityAdvancedUtilityCabinet) tileEntity).setVoidFilterIndex(value);
                }
            }
        });

        this.addDataSlot(new net.minecraft.util.IntReferenceHolder() {
            @Override
            public int get() {
                return (tileEntity instanceof TileEntityAdvancedUtilityCabinet && ((TileEntityAdvancedUtilityCabinet) tileEntity).isUniversalMode()) ? 1 : 0;
            }

            @Override
            public void set(int value) {
                if (tileEntity instanceof TileEntityAdvancedUtilityCabinet) {
                    ((TileEntityAdvancedUtilityCabinet) tileEntity).setUniversalMode(value == 1);
                }
            }
        });

        this.addDataSlot(new net.minecraft.util.IntReferenceHolder() {
            @Override
            public int get() {
                return (tileEntity instanceof TileEntityAdvancedUtilityCabinet && ((TileEntityAdvancedUtilityCabinet) tileEntity).isMatchNbt()) ? 1 : 0;
            }

            @Override
            public void set(int value) {
                if (tileEntity instanceof TileEntityAdvancedUtilityCabinet) {
                    ((TileEntityAdvancedUtilityCabinet) tileEntity).setMatchNbt(value == 1);
                }
            }
        });

        this.addDataSlot(new net.minecraft.util.IntReferenceHolder() {
            @Override
            public int get() {
                return (tileEntity instanceof TileEntityAdvancedUtilityCabinet && ((TileEntityAdvancedUtilityCabinet) tileEntity).isMatchMeta()) ? 1 : 0;
            }

            @Override
            public void set(int value) {
                if (tileEntity instanceof TileEntityAdvancedUtilityCabinet) {
                    ((TileEntityAdvancedUtilityCabinet) tileEntity).setMatchMeta(value == 1);
                }
            }
        });
    }

    public TileEntityUtilityCabinet getTileEntity() {
        return tileEntity;
    }

    public CabinetType getCabinetType() {
        return type;
    }

    public int getCategoryFilter() {
        return categoryFilter;
    }

    public void setCategoryFilter(int filter) {
        this.categoryFilter = filter;
        this.scrollRow = 0;
    }

    public List<CabinetItemEntry> getFilteredEntries() {
        if (tileEntity == null) return java.util.Collections.emptyList();
        if (categoryFilter == 0) return tileEntity.getEntries();
        List<CabinetItemEntry> filtered = new ArrayList<>();
        for (CabinetItemEntry entry : tileEntity.getEntries()) {
            if (MaterialHelper.matchesCategory(entry.getPrototype(), categoryFilter)) {
                filtered.add(entry);
            }
        }
        return filtered;
    }

    public int getOriginalEntryIndex(int filteredIndex) {
        List<CabinetItemEntry> filtered = getFilteredEntries();
        if (filteredIndex < 0 || filteredIndex >= filtered.size()) return -1;
        CabinetItemEntry target = filtered.get(filteredIndex);
        return tileEntity.getEntries().indexOf(target);
    }

    public int getScrollRow() {
        return scrollRow;
    }

    public int getTotalRows() {
        int entries = getFilteredEntries().size();
        return Math.max(CabinetType.VISIBLE_ROWS, (int) Math.ceil((double) entries / 9.0));
    }

    public int getMaxScrollRow() {
        return Math.max(0, getTotalRows() - CabinetType.VISIBLE_ROWS);
    }

    public void setScrollRow(int row) {
        this.scrollRow = Math.max(0, Math.min(row, getMaxScrollRow()));
    }

    @Override
    public boolean stillValid(PlayerEntity playerIn) {
        return tileEntity.isUsableByPlayer(playerIn);
    }

    @Override
    public ItemStack clicked(int slotId, int dragType, ClickType clickTypeIn, PlayerEntity player) {
        if (slotId >= 0 && slotId < CabinetType.VISIBLE_SLOTS) {
            Slot slot = this.slots.get(slotId);
            if (slot instanceof SlotCabinet) {
                SlotCabinet slotCab = (SlotCabinet) slot;
                int filteredIndex = slotCab.getRealEntryIndex();
                int entryIndex = getOriginalEntryIndex(filteredIndex);
                ItemStack heldStack = player.inventory.getCarried();

                if (clickTypeIn == ClickType.QUICK_MOVE) {
                    if (entryIndex >= 0 && entryIndex < tileEntity.getEntries().size()) {
                        ItemStack extracted = tileEntity.extractItem(entryIndex, 1, false);
                        if (!extracted.isEmpty()) {
                            if (!this.moveItemStackTo(extracted, CabinetType.VISIBLE_SLOTS, this.slots.size(), true)) {
                                tileEntity.insertItem(extracted, false);
                            }
                        }
                    }
                    this.broadcastChanges();
                    return ItemStack.EMPTY;
                }

                if (clickTypeIn == ClickType.THROW) {
                    if (entryIndex >= 0 && entryIndex < tileEntity.getEntries().size()) {
                        ItemStack extracted = tileEntity.extractItem(entryIndex, 1, false);
                        if (!extracted.isEmpty()) {
                            player.drop(extracted, true);
                        }
                    }
                    this.broadcastChanges();
                    return ItemStack.EMPTY;
                }

                if (clickTypeIn == ClickType.PICKUP) {
                    if (!heldStack.isEmpty()) {
                        if (tileEntity.canAccept(heldStack)) {
                            ItemStack remainder = tileEntity.insertItem(heldStack, false);
                            player.inventory.setCarried(remainder);
                        }
                    } else {
                        if (entryIndex >= 0 && entryIndex < tileEntity.getEntries().size()) {
                            CabinetItemEntry entry = tileEntity.getEntries().get(entryIndex);
                            int toExtract = (dragType == 1) ? 1 : entry.getPrototype().getMaxStackSize();
                            ItemStack extracted = tileEntity.extractItem(entryIndex, toExtract, false);
                            player.inventory.setCarried(extracted);
                        }
                    }
                    this.broadcastChanges();
                    return player.inventory.getCarried();
                }
            }
        }

        return super.clicked(slotId, dragType, clickTypeIn, player);
    }

    @Override
    public ItemStack quickMoveStack(PlayerEntity playerIn, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack original = slot.getItem();
        ItemStack copy = original.copy();

        if (index >= CabinetType.VISIBLE_SLOTS) {
            if (tileEntity.canAccept(original)) {
                ItemStack remainder = tileEntity.insertItem(original, false);
                slot.set(remainder);
                if (remainder.isEmpty()) {
                    slot.setChanged();
                }
                this.broadcastChanges();
                return remainder;
            }
            return ItemStack.EMPTY;
        } else {
            int filteredIndex = ((SlotCabinet) slot).getRealEntryIndex();
            int entryIndex = getOriginalEntryIndex(filteredIndex);
            if (entryIndex >= 0 && entryIndex < tileEntity.getEntries().size()) {
                ItemStack extracted = tileEntity.extractItem(entryIndex, 1, false);
                if (!extracted.isEmpty()) {
                    if (!this.moveItemStackTo(extracted, CabinetType.VISIBLE_SLOTS, this.slots.size(), true)) {
                        tileEntity.insertItem(extracted, false);
                        return ItemStack.EMPTY;
                    }
                }
            }
            this.broadcastChanges();
            return copy;
        }
    }
}
