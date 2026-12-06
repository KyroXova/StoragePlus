package com.kyroxova.storageplus.cabinets.container;

import com.kyroxova.storageplus.cabinets.CabinetType;
import com.kyroxova.storageplus.cabinets.data.CabinetItemEntry;
import com.kyroxova.storageplus.cabinets.tile.TileEntityAdvancedUtilityCabinet;
import com.kyroxova.storageplus.cabinets.tile.TileEntityUtilityCabinet;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

public class ContainerCabinet extends Container {

    private final TileEntityUtilityCabinet tileEntity;
    private final CabinetType type;
    private int scrollRow = 0;

    // Tracked fields for sync
    private int lastTotalCount = -1;
    private int lastVoidFilter = -1;
    private int lastUniversalMode = -1;
    private int lastMatchNbt = -1;
    private int lastMatchMeta = -1;

    public ContainerCabinet(InventoryPlayer playerInventory, TileEntityUtilityCabinet tileEntity) {
        this.tileEntity = tileEntity;
        this.type = tileEntity.getType();

        // 54 Cabinet Slots (6 rows x 9 cols) at (8, 18)
        for (int row = 0; row < CabinetType.VISIBLE_ROWS; row++) {
            for (int col = 0; col < CabinetType.VISIBLE_COLS; col++) {
                int slotIndex = col + row * CabinetType.VISIBLE_COLS;
                this.addSlotToContainer(new SlotCabinet(this, tileEntity, slotIndex, 8 + col * 18, 18 + row * 18));
            }
        }

        // Player Inventory (3 rows x 9 cols) at (8, 140)
        int playerInvX = 8;
        int playerInvY = 140;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlotToContainer(new Slot(playerInventory, col + row * 9 + 9, playerInvX + col * 18, playerInvY + row * 18));
            }
        }

        // Player Hotbar (9 slots) at (8, 198)
        int hotbarY = 198;
        for (int col = 0; col < 9; col++) {
            this.addSlotToContainer(new Slot(playerInventory, col, playerInvX + col * 18, hotbarY));
        }
    }

    public TileEntityUtilityCabinet getTileEntity() {
        return tileEntity;
    }

    public CabinetType getType() {
        return type;
    }

    private int categoryFilter = 0;

    public int getCategoryFilter() {
        return categoryFilter;
    }

    public void setCategoryFilter(int categoryFilter) {
        this.categoryFilter = Math.max(0, Math.min(4, categoryFilter));
        this.scrollRow = 0;
    }

    public List<CabinetItemEntry> getFilteredEntries() {
        List<CabinetItemEntry> all = tileEntity.getEntries();
        if (categoryFilter == 0) {
            return all;
        }
        List<CabinetItemEntry> filtered = new java.util.ArrayList<>();
        for (CabinetItemEntry entry : all) {
            if (com.kyroxova.storageplus.cabinets.data.MaterialHelper.matchesCategory(entry.getPrototype(), categoryFilter)) {
                filtered.add(entry);
            }
        }
        return filtered;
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
    public boolean canInteractWith(EntityPlayer playerIn) {
        return tileEntity.isUsableByPlayer(playerIn);
    }

    @Override
    public ItemStack slotClick(int slotId, int dragType, ClickType clickType, EntityPlayer player) {
        if (slotId >= 0 && slotId < CabinetType.VISIBLE_SLOTS) {
            Slot slot = this.inventorySlots.get(slotId);
            if (slot instanceof SlotCabinet) {
                SlotCabinet slotCab = (SlotCabinet) slot;
                int entryIndex = slotCab.getRealEntryIndex();
                ItemStack heldStack = player.inventory.getItemStack();
                List<CabinetItemEntry> filtered = getFilteredEntries();

                // 1. Shift-Click to move from cabinet to player inventory
                if (clickType == ClickType.QUICK_MOVE) {
                    if (entryIndex >= 0 && entryIndex < filtered.size()) {
                        CabinetItemEntry entry = filtered.get(entryIndex);
                        int realIndex = tileEntity.getEntries().indexOf(entry);
                        if (realIndex >= 0) {
                            ItemStack extracted = tileEntity.extractItem(realIndex, 1, false);
                            if (!extracted.isEmpty()) {
                                if (!this.mergeItemStack(extracted, CabinetType.VISIBLE_SLOTS, this.inventorySlots.size(), true)) {
                                    tileEntity.insertItem(extracted, false);
                                }
                            }
                        }
                    }
                    this.detectAndSendChanges();
                    return ItemStack.EMPTY;
                }

                // 2. Drop item with Q
                if (clickType == ClickType.THROW) {
                    if (entryIndex >= 0 && entryIndex < filtered.size()) {
                        CabinetItemEntry entry = filtered.get(entryIndex);
                        int realIndex = tileEntity.getEntries().indexOf(entry);
                        if (realIndex >= 0) {
                            ItemStack extracted = tileEntity.extractItem(realIndex, 1, false);
                            if (!extracted.isEmpty()) {
                                player.dropItem(extracted, true);
                            }
                        }
                    }
                    this.detectAndSendChanges();
                    return ItemStack.EMPTY;
                }

                // 3. Normal Pickup / Place Click
                if (clickType == ClickType.PICKUP) {
                    if (!heldStack.isEmpty()) {
                        // Deposit held item into cabinet
                        if (tileEntity.canAccept(heldStack)) {
                            ItemStack remainder = tileEntity.insertItem(heldStack, false);
                            player.inventory.setItemStack(remainder);
                        }
                    } else {
                        // Extract item from cabinet to cursor
                        if (entryIndex >= 0 && entryIndex < filtered.size()) {
                            CabinetItemEntry entry = filtered.get(entryIndex);
                            int realIndex = tileEntity.getEntries().indexOf(entry);
                            if (realIndex >= 0) {
                                int toExtract = (dragType == 1) ? 1 : entry.getPrototype().getMaxStackSize();
                                ItemStack extracted = tileEntity.extractItem(realIndex, toExtract, false);
                                player.inventory.setItemStack(extracted);
                            }
                        }
                    }
                    this.detectAndSendChanges();
                    return player.inventory.getItemStack();
                }
            }
        }

        return super.slotClick(slotId, dragType, clickType, player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer playerIn, int index) {
        Slot slot = this.inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }

        ItemStack original = slot.getStack();
        ItemStack copy = original.copy();

        if (index >= CabinetType.VISIBLE_SLOTS) {
            // Player clicked inventory slot -> insert into cabinet
            if (tileEntity.canAccept(original)) {
                ItemStack remainder = tileEntity.insertItem(original, false);
                slot.putStack(remainder);
                if (remainder.isEmpty()) {
                    slot.onSlotChanged();
                }
                this.detectAndSendChanges();
                return remainder;
            }
            return ItemStack.EMPTY;
        } else {
            // Player clicked cabinet slot -> transfer to player inventory
            int entryIndex = ((SlotCabinet) slot).getRealEntryIndex();
            List<CabinetItemEntry> filtered = getFilteredEntries();
            if (entryIndex >= 0 && entryIndex < filtered.size()) {
                CabinetItemEntry entry = filtered.get(entryIndex);
                int realIndex = tileEntity.getEntries().indexOf(entry);
                if (realIndex >= 0) {
                    ItemStack extracted = tileEntity.extractItem(realIndex, 1, false);
                    if (!extracted.isEmpty()) {
                        if (!this.mergeItemStack(extracted, CabinetType.VISIBLE_SLOTS, this.inventorySlots.size(), true)) {
                            tileEntity.insertItem(extracted, false);
                            return ItemStack.EMPTY;
                        }
                    }
                }
            }
            this.detectAndSendChanges();
            return copy;
        }
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();

        for (IContainerListener listener : this.listeners) {
            if (this.lastTotalCount != tileEntity.getTotalCount()) {
                listener.sendWindowProperty(this, 0, tileEntity.getTotalCount());
            }

            if (tileEntity instanceof TileEntityAdvancedUtilityCabinet) {
                TileEntityAdvancedUtilityCabinet adv = (TileEntityAdvancedUtilityCabinet) tileEntity;
                if (this.lastVoidFilter != adv.getVoidFilterIndex()) {
                    listener.sendWindowProperty(this, 1, adv.getVoidFilterIndex());
                }
                if (this.lastUniversalMode != (adv.isUniversalMode() ? 1 : 0)) {
                    listener.sendWindowProperty(this, 2, adv.isUniversalMode() ? 1 : 0);
                }
                if (this.lastMatchNbt != (adv.isMatchNbt() ? 1 : 0)) {
                    listener.sendWindowProperty(this, 3, adv.isMatchNbt() ? 1 : 0);
                }
                if (this.lastMatchMeta != (adv.isMatchMeta() ? 1 : 0)) {
                    listener.sendWindowProperty(this, 4, adv.isMatchMeta() ? 1 : 0);
                }
            }
        }

        this.lastTotalCount = tileEntity.getTotalCount();
        if (tileEntity instanceof TileEntityAdvancedUtilityCabinet) {
            TileEntityAdvancedUtilityCabinet adv = (TileEntityAdvancedUtilityCabinet) tileEntity;
            this.lastVoidFilter = adv.getVoidFilterIndex();
            this.lastUniversalMode = adv.isUniversalMode() ? 1 : 0;
            this.lastMatchNbt = adv.isMatchNbt() ? 1 : 0;
            this.lastMatchMeta = adv.isMatchMeta() ? 1 : 0;
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void updateProgressBar(int id, int data) {
        if (id == 0) {
            // totalCount sync if needed
        } else if (tileEntity instanceof TileEntityAdvancedUtilityCabinet) {
            TileEntityAdvancedUtilityCabinet adv = (TileEntityAdvancedUtilityCabinet) tileEntity;
            if (id == 1) adv.setVoidFilterIndex(data);
            if (id == 2) adv.setUniversalMode(data == 1);
            if (id == 3) adv.setMatchNbt(data == 1);
            if (id == 4) adv.setMatchMeta(data == 1);
        }
    }
}
