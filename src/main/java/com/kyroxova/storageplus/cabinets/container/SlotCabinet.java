package com.kyroxova.storageplus.cabinets.container;

import com.kyroxova.storageplus.cabinets.data.CabinetItemEntry;
import com.kyroxova.storageplus.cabinets.tile.TileEntityUtilityCabinet;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;

import java.util.List;

public class SlotCabinet extends Slot {

    private final ContainerCabinet container;
    private final TileEntityUtilityCabinet tileEntity;
    private final int slotIndexInWindow;

    private static final IInventory DUMMY_INV = new Inventory(54);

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
    public ItemStack getItem() {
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
    public void set(ItemStack stack) {
    }

    @Override
    public ItemStack remove(int amount) {
        int origIndex = container.getOriginalEntryIndex(getRealEntryIndex());
        if (origIndex < 0) return ItemStack.EMPTY;
        return tileEntity.extractItem(origIndex, amount, false);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return tileEntity.canAccept(stack);
    }

    @Override
    public boolean mayPickup(PlayerEntity playerIn) {
        int origIndex = container.getOriginalEntryIndex(getRealEntryIndex());
        return origIndex >= 0 && origIndex < tileEntity.getEntries().size();
    }
}
