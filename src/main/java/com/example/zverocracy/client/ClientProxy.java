package com.example.zverocracy.client;

import net.minecraft.client.Minecraft;

public class ClientProxy {

    public static void openTablet() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.screen == null) {
            mc.setScreen(new TabletScreen());
        }
    }
}