package com.kyroxova.storageplus.network;

import com.kyroxova.storageplus.cabinets.container.ContainerCabinet;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;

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
        EntityPlayerMP player = ctx.getServerHandler().playerEntity;
        if (player != null && player.openContainer instanceof ContainerCabinet) {
            ContainerCabinet container = (ContainerCabinet) player.openContainer;
            container.setScrollRow(message.scrollRow);
            container.detectAndSendChanges();
        }
        return null;
    }
}
