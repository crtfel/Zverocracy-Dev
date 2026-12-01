package com.example.zverocracy.client;

import net.minecraft.client.Minecraft;

public class TabletItemClient {
    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.screen == null && !ClientGameView.nukeActive) {
            mc.setScreen(new TabletScreen());
        }
    }
}