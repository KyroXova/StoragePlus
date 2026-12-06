package com.kyroxova.storageplus.network;

import com.kyroxova.storageplus.cabinets.container.ContainerCabinet;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class MessageCabinetScroll implements IMessage, IMessageHandler<MessageCabinetScroll, IMessage> {

    private int scrollRow;

    public MessageCabinetScroll() {
    }

    public MessageCabinetScroll(int scrollRow) {
        this.scrollRow = scrollRow;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.scrollRow = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.scrollRow);
    }

    @Override
    public IMessage onMessage(MessageCabinetScroll message, MessageContext ctx) {
        EntityPlayerMP player = ctx.getServerHandler().player;
        if (player != null && player.openContainer instanceof ContainerCabinet) {
            player.getServerWorld().addScheduledTask(() -> {
                if (player.openContainer instanceof ContainerCabinet) {
                    ContainerCabinet container = (ContainerCabinet) player.openContainer;
                    container.setScrollRow(message.scrollRow);
                    container.detectAndSendChanges();
                }
            });
        }
        return null;
    }
}
