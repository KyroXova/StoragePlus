package com.kyroxova.storageplus.network;

import com.kyroxova.storageplus.cabinets.container.ContainerCabinet;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class MessageCabinetScroll {

    private final int scrollRow;

    public MessageCabinetScroll(int scrollRow) {
        this.scrollRow = scrollRow;
    }

    public static void encode(MessageCabinetScroll msg, PacketBuffer buffer) {
        buffer.writeInt(msg.scrollRow);
    }

    public static MessageCabinetScroll decode(PacketBuffer buffer) {
        return new MessageCabinetScroll(buffer.readInt());
    }

    public static void handle(MessageCabinetScroll msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayerEntity player = ctx.getSender();
            if (player != null && player.containerMenu instanceof ContainerCabinet) {
                ContainerCabinet container = (ContainerCabinet) player.containerMenu;
                container.setScrollRow(msg.scrollRow);
                container.broadcastChanges();
            }
        });
        ctx.setPacketHandled(true);
    }
}
