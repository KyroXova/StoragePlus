package com.kyroxova.storageplus.network;

import com.kyroxova.storageplus.cabinets.container.ContainerCabinet;
import com.kyroxova.storageplus.cabinets.tile.TileEntityAdvancedUtilityCabinet;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class MessageCabinetAction implements IMessage, IMessageHandler<MessageCabinetAction, IMessage> {

    public static final int ACTION_CYCLE_VOID = 0;
    public static final int ACTION_TOGGLE_UNIVERSAL = 1;
    public static final int ACTION_TOGGLE_NBT = 2;
    public static final int ACTION_TOGGLE_META = 3;
    public static final int ACTION_SET_CATEGORY = 4;
    public static final int ACTION_SORT = 5;

    private int actionType;
    private int dataValue;

    public MessageCabinetAction() {
    }

    public MessageCabinetAction(int actionType) {
        this(actionType, 0);
    }

    public MessageCabinetAction(int actionType, int dataValue) {
        this.actionType = actionType;
        this.dataValue = dataValue;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.actionType = buf.readInt();
        this.dataValue = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.actionType);
        buf.writeInt(this.dataValue);
    }

    @Override
    public IMessage onMessage(MessageCabinetAction message, MessageContext ctx) {
        EntityPlayerMP player = ctx.getServerHandler().player;
        if (player != null && player.openContainer instanceof ContainerCabinet) {
            player.getServerWorld().addScheduledTask(() -> {
                if (player.openContainer instanceof ContainerCabinet) {
                    ContainerCabinet container = (ContainerCabinet) player.openContainer;
                    if (message.actionType == ACTION_SET_CATEGORY) {
                        container.setCategoryFilter(message.dataValue);
                        container.detectAndSendChanges();
                    } else if (message.actionType == ACTION_SORT) {
                        container.getTileEntity().sortItems(message.dataValue);
                        container.detectAndSendChanges();
                    } else if (container.getTileEntity() instanceof TileEntityAdvancedUtilityCabinet) {
                        TileEntityAdvancedUtilityCabinet adv = (TileEntityAdvancedUtilityCabinet) container.getTileEntity();
                        switch (message.actionType) {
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
                        container.detectAndSendChanges();
                    }
                }
            });
        }
        return null;
    }
}
