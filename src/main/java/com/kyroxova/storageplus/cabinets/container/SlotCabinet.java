package com.kyroxova.storageplus.cabinets.container;

import com.kyroxova.storageplus.cabinets.data.CabinetItemEntry;
import com.kyroxova.storageplus.cabinets.tile.TileEntityUtilityCabinet;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import java.util.List;

public class SlotCabinet extends Slot {

    private final ContainerCabinet container;
    private final TileEntityUtilityCabinet tileEntity;
    private final int slotIndexInWindow;

    private static final IInventory DUMMY_INV = new InventoryBasic("CabinetDummy", false, 54);

    public SlotCabinet(ContainerCabinet container, TileEntityUtilityCabinet tileEntity, int slotIndexInWindow, int xPosition, int yPosition) {
        super(DUMMY_INV, slotIndexInWindow, xPosition, yPosition);
        this.container = container;
        this.tileEntity = tileEntity;
        this.slotIndexInWindow = slotIndexInWindow;
    }

    public int getRealEntryIndex() {
        return container.getScrollRow() * 9 + slotIndexInWindow;
    }

    @Override
    public ItemStack getStack() {
        int index = getRealEntryIndex();
        List<CabinetItemEntry> entries = container.getFilteredEntries();
        if (index >= 0 && index < entries.size()) {
            CabinetItemEntry entry = entries.get(index);
            ItemStack stack = entry.getPrototype().copy();
            stack.setCount(entry.getCount());
            return stack;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void putStack(ItemStack stack) {
        // Virtual slots are handled via ContainerCabinet
    }

    @Override
    public ItemStack decrStackSize(int amount) {
        int index = getRealEntryIndex();
        List<CabinetItemEntry> entries = container.getFilteredEntries();
        if (index >= 0 && index < entries.size()) {
            CabinetItemEntry entry = entries.get(index);
            int realIndex = tileEntity.getEntries().indexOf(entry);
            if (realIndex >= 0) {
                return tileEntity.extractItem(realIndex, amount, false);
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isItemValid(ItemStack stack) {
        return tileEntity.canAccept(stack);
    }

    @Override
    public boolean canTakeStack(EntityPlayer playerIn) {
        int index = getRealEntryIndex();
        return index >= 0 && index < container.getFilteredEntries().size();
    }
}
