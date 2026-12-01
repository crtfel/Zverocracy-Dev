package com.example.zverocracy;

import com.example.zverocracy.command.ZveroCommand;
import com.example.zverocracy.game.ZveroGame;
import com.example.zverocracy.item.ModItems;
import com.example.zverocracy.network.GameViewBuilder;
import com.example.zverocracy.network.ModNetwork;
import com.example.zverocracy.world.ArenaManager;
import com.example.zverocracy.sounds.ModSounds;
import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.minecraftforge.server.command.ConfigCommand;
import org.slf4j.Logger;

@Mod(ZverocracyMod.MOD_ID)
@Mod.EventBusSubscriber(modid = ZverocracyMod.MOD_ID)
public class ZverocracyMod {

    public static final String MOD_ID = "zverocracy";

    private static final Logger LOGGER = LogUtils.getLogger();

    public ZverocracyMod() {
        LOGGER.info("Zverocracy: конструктор мода вызван");

        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(this::commonSetup);

        ModItems.ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ModItems.TABS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ModSounds.register(modEventBus);

        MinecraftForge.EVENT_BUS.register(this);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        LOGGER.info("Zverocracy: common setup выполнен");
        ModNetwork.register();
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        ZveroCommand.register(event.getDispatcher());
        ConfigCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }

        ServerLevel level = server.overworld();
        ZveroGame game = ZveroGame.get(level);
        game.tick(level);
        ArenaManager.syncVisuals(level, game);

        if (server.getTickCount() % 20 == 0) {
            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), GameViewBuilder.build(sp, game));
            }
        }
    }
}