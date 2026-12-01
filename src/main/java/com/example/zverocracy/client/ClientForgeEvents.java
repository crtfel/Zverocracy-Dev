package com.example.zverocracy.client;

import com.example.zverocracy.ZverocracyMod;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ZverocracyMod.MOD_ID, value = Dist.CLIENT)
public class ClientForgeEvents {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (ClientModEvents.TABLET_KEY.consumeClick()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.screen == null && !ClientGameView.nukeActive) mc.setScreen(new TabletScreen());
        }
    }

    @SubscribeEvent
    public static void onGuiRender(RenderGuiOverlayEvent.Post event) {
        ReactionHud.render(event.getGuiGraphics());
    }

    @SubscribeEvent
    public static void onMouse(InputEvent.MouseButton.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        double mx = mc.mouseHandler.xpos();
        double my = mc.mouseHandler.ypos();
        if (ReactionHud.onMouse(event.getButton(), mx, my)) {
            event.setCanceled(true);
        }
    }
}