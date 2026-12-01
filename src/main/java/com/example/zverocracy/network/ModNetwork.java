package com.example.zverocracy.network;

import com.example.zverocracy.ZverocracyMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {

    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ZverocracyMod.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, ClientboundGameViewPacket.class,
                ClientboundGameViewPacket::encode,
                ClientboundGameViewPacket::decode,
                ClientboundGameViewPacket::handle);
        CHANNEL.registerMessage(id++, ServerboundZveroActionPacket.class,
                ServerboundZveroActionPacket::encode,
                ServerboundZveroActionPacket::decode,
                ServerboundZveroActionPacket::handle);
    }

    public static void sendAction(String args) {
        CHANNEL.sendToServer(new ServerboundZveroActionPacket(args));
    }
}