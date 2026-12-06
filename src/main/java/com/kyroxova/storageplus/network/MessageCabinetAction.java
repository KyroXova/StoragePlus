package com.kyroxova.storageplus.network;

import com.kyroxova.storageplus.cabinets.container.ContainerCabinet;
import com.kyroxova.storageplus.cabinets.tile.TileEntityAdvancedUtilityCabinet;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class MessageCabinetAction {

    public static final int ACTION_CYCLE_VOID = 0;
    public static final int ACTION_TOGGLE_UNIVERSAL = 1;
    public static final int ACTION_TOGGLE_NBT = 2;
    public static final int ACTION_TOGGLE_META = 3;
    public static final int ACTION_SET_CATEGORY = 4;
    public static final int ACTION_SORT = 5;

    private final int actionType;
    private final int dataValue;

    public MessageCabinetAction(int actionType) {
        this(actionType, 0);
    }

    public MessageCabinetAction(int actionType, int dataValue) {
        this.actionType = actionType;
        this.dataValue = dataValue;
    }

    public static void encode(MessageCabinetAction msg, PacketBuffer buffer) {
        buffer.writeInt(msg.actionType);
        buffer.writeInt(msg.dataValue);
    }

    public static MessageCabinetAction decode(PacketBuffer buffer) {
        int action = buffer.readInt();
        int data = 0;
        if (buffer.isReadable()) {
            data = buffer.readInt();
        }
        return new MessageCabinetAction(action, data);
    }

    public static void handle(MessageCabinetAction msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayerEntity player = ctx.getSender();
            if (player != null && player.containerMenu instanceof ContainerCabinet) {
                ContainerCabinet container = (ContainerCabinet) player.containerMenu;
                if (msg.actionType == ACTION_SET_CATEGORY) {
                    container.setCategoryFilter(msg.dataValue);
                    return;
                } else if (msg.actionType == ACTION_SORT) {
                    if (container.getTileEntity() != null) {
                        container.getTileEntity().sortItems(msg.dataValue);
                        container.broadcastChanges();
                    }
                    return;
                }

                if (container.getTileEntity() instanceof TileEntityAdvancedUtilityCabinet) {
                    TileEntityAdvancedUtilityCabinet adv = (TileEntityAdvancedUtilityCabinet) container.getTileEntity();
                    switch (msg.actionType) {
                        case ACTION_CYCLE_VOID:
                            adv.cycleVoidFilter();
                            break;
                        case ACTION_TOGGLE_UNIVERSAL:
                            adv.toggleUniversalMode();
                            break;
                        case ACTION_TOGGLE_NBT:
                            adv.toggleMatchNbt();
                            break;
                        case ACTION_TOGGLE_META:
                            adv.toggleMatchMeta();
                            break;
                    }
                    container.broadcastChanges();
                }
            }
        });
        ctx.setPacketHandled(true);
    }
}
