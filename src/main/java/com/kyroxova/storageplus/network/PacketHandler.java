package com.kyroxova.storageplus.network;

import com.kyroxova.storageplus.reference.Reference;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public class PacketHandler {

    public static final SimpleNetworkWrapper INSTANCE = NetworkRegistry.INSTANCE.newSimpleChannel(Reference.MOD_ID);

    private static int packetId = 0;

    public static void init() {
        INSTANCE.registerMessage(MessageChangePage.class, MessageChangePage.class, packetId++, Side.SERVER);
        INSTANCE.registerMessage(MessageCabinetScroll.class, MessageCabinetScroll.class, packetId++, Side.SERVER);
        INSTANCE.registerMessage(MessageCabinetAction.class, MessageCabinetAction.class, packetId++, Side.SERVER);
    }
}
