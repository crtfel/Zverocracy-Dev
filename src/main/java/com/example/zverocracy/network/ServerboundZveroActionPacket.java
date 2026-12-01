package com.example.zverocracy.network;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import java.util.Set;
import java.util.function.Supplier;

import com.example.zverocracy.game.PlayerState;
import com.example.zverocracy.game.ZveroGame;


public class ServerboundZveroActionPacket {

    private static final Set<String> ALLOWED = Set.of(
            "attack", "defend", "repair", "sabotage", "recon", "camouflage",
            "dispose", "react", "op", "place", "faction", "reconpick", "camoedit");

    public String args;

    public ServerboundZveroActionPacket() {
    }

    public ServerboundZveroActionPacket(String args) {
        this.args = args;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(args);
    }

    public static ServerboundZveroActionPacket decode(FriendlyByteBuf buf) {
        return new ServerboundZveroActionPacket(buf.readUtf());
    }

    public static void handle(ServerboundZveroActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender == null) return;
            String trimmed = msg.args.trim();
            if (trimmed.isEmpty() || trimmed.length() > 64) return;
            String first = trimmed.split("\\s+")[0];
            if (!ALLOWED.contains(first)) return;
            ZveroGame game = ZveroGame.get((ServerLevel) sender.level());
            boolean freeAction = first.equals("react") || first.equals("place") || first.equals("faction")
                    || first.equals("reconpick") || first.equals("camoedit");
            if (!freeAction && game.gameStarted && !game.gameOver && !game.nukePending) {
                PlayerState cur = game.getCurrentPlayer();
                if (cur == null || !cur.playerId.equals(sender.getUUID())) {
                    sender.sendSystemMessage(Component.literal("⛔ Один ход — один игрок: сейчас ход " + (cur == null ? "?" : cur.name) + "."));
                    return;
                }
                if (cur.usedOrderThisTurn) {
                    sender.sendSystemMessage(Component.literal("⛔ Ты уже отдал приказ в этот ход."));
                    return;
                }
            }
            if (!trimmed.matches("[a-zA-Z0-9_\\s,\\-]+")) return;
            try {
                CommandDispatcher<CommandSourceStack> dispatcher =
                        sender.getServer().getCommands().getDispatcher();
                CommandSourceStack stack = sender.createCommandSourceStack();
                dispatcher.execute(dispatcher.parse("zvero " + trimmed, stack));
            } catch (Exception ignored) {
            }
        });
        ctx.get().setPacketHandled(true);
    }
}