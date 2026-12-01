package com.example.zverocracy.network;

import com.example.zverocracy.game.AttackColor;
import com.example.zverocracy.game.CardInstance;
import com.example.zverocracy.game.OperationState;
import com.example.zverocracy.game.PlayerState;
import com.example.zverocracy.game.TerritorySlot;
import com.example.zverocracy.game.ZveroGame;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class GameViewBuilder {

    public static ClientboundGameViewPacket build(ServerPlayer player, ZveroGame game) {
        ClientboundGameViewPacket msg = new ClientboundGameViewPacket();
        msg.myName = player.getName().getString();
        msg.phase = game.phase;
        msg.factionCounts = game.factionCounts();
        msg.fx = game.fx;
        msg.fxId = game.fxId;
        msg.fxMsg = game.fxMsg;
        msg.nukeActive = game.nukePending;
        msg.nukeTotalTicks = game.nukeTotalTicks;
        if (game.nukePending) {
            MinecraftServer srv = ServerLifecycleHooks.getCurrentServer();
            int nowT = srv == null ? 0 : srv.getTickCount();
            msg.nukeRemainTicks = Math.max(0, game.nukeEndTick - nowT);
            PlayerState atk = game.getPlayer(game.nukeAttacker);
            PlayerState tgt = game.getPlayer(game.nukeTarget);
            msg.nukeBanner = (atk == null ? "?" : atk.name) + " -> " + (tgt == null ? "?" : tgt.name);
        }
        msg.reconPending = game.reconPending;
        msg.camoPending = game.camoPending;
        if (game.reconPending) {
            PlayerState ra = game.getPlayer(game.reconActor);
            PlayerState rt = game.getPlayer(game.reconTarget);
            msg.reconActorName = ra == null ? "" : ra.name;
            msg.reconTargetName = rt == null ? "" : rt.name;
            msg.reconCount = game.reconCount;
        }
        if (game.camoPending) {
            PlayerState ca = game.getPlayer(game.camoActor);
            PlayerState ct = game.getPlayer(game.camoTarget);
            msg.camoActorName = ca == null ? "" : ca.name;
            msg.camoTargetName = ct == null ? "" : ct.name;
            msg.camoCount = game.camoCount;
        }
        if (!game.gameStarted) {
            msg.inGame = false;
            return msg;
        }
        msg.inGame = true;
        msg.gameOver = game.gameOver;
        msg.deckCount = game.deck.size();
        PlayerState current = game.getCurrentPlayer();
        msg.currentTurnName = current == null ? "?" : current.name;
        if (game.gameOver && game.winnerId != null) {
            PlayerState w = game.getPlayer(game.winnerId);
            msg.winnerName = w == null ? "" : w.name;
        }
        for (CardInstance card : game.discard) msg.discard.add(entry(card));
        PlayerState me = game.getPlayer(player.getUUID());
        if (me != null) {
            msg.myFaction = me.faction;
            msg.myPlaced = me.placed;
            for (CardInstance card : me.hand) msg.hand.add(entry(card));
            msg.ownTerr = territoryLines(me);
            msg.ownOps = operationLines(me);
        }
        for (UUID id : game.turnOrder) {
            PlayerState other = game.getPlayer(id);
            if (other == null || (me != null && other.playerId.equals(me.playerId))) continue;
            ClientboundGameViewPacket.OppView o = new ClientboundGameViewPacket.OppView();
            o.name = other.name;
            o.eliminated = other.eliminated;
            o.terr = territoryLines(other);
            o.ops = operationLines(other);
            msg.opponents.add(o);
        }
        if (game.pendingOrder != null && !game.pendingOrder.reactionQueue.isEmpty()) {
            UUID reactorId = game.pendingOrder.reactionQueue.get(game.pendingOrder.queueIndex);
            PlayerState reactor = game.getPlayer(reactorId);
            PlayerState attacker = game.getPlayer(game.pendingOrder.attackerId);
            PlayerState target = game.getPlayer(game.pendingOrder.targetPlayerId);
            msg.orderText = (attacker == null ? "?" : attacker.name) + ": " + game.pendingOrder.card.getDisplayName();
            msg.reactionNeeded = game.pendingOrder.orderKind.equals("attack") ? "ПРО" : "Отмена действия";
            msg.myReactionTurn = me != null && reactor != null && reactor.playerId.equals(me.playerId);
            msg.orderKind = game.pendingOrder.orderKind;
            msg.orderSub = game.pendingOrder.card.subType == null ? "" : game.pendingOrder.card.subType;
            msg.attackerName = attacker == null ? "?" : attacker.name;
            msg.targetName = target == null ? "?" : target.name;
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            int nowTick = server == null ? 0 : server.getTickCount();
            msg.secondsLeft = (int) Math.max(0L, (game.pendingOrder.deadlineTick - nowTick) / 20L);
        }
        return msg;
    }

    private static ClientboundGameViewPacket.HandEntry entry(CardInstance card) {
        ClientboundGameViewPacket.HandEntry e = new ClientboundGameViewPacket.HandEntry();
        e.name = card.getDisplayName();
        e.type = card.type.name();
        e.sub = card.subType == null ? "" : card.subType;
        e.color = card.color == null ? "" : card.color.name();
        e.value = card.value;
        return e;
    }

    private static List<String> territoryLines(PlayerState p) {
        List<String> lines = new ArrayList<>();
        for (TerritorySlot slot : p.territories) {
            if (slot.destroyed) {
                lines.add("[" + (slot.slotIndex + 1) + "] УНИЧТОЖЕНО: " + slot.type.getDisplayName());
            } else if (slot.revealed) {
                String line = "[" + (slot.slotIndex + 1) + "] " + slot.type.getDisplayName();
                if (slot.type.isMilitaryObject()) {
                    line += " ХП " + slot.currentHp + "/" + slot.maxHp + " (" + slot.type.getColorsRu() + ")";
                }
                if (!slot.shields.isEmpty()) {
                    CardInstance top = slot.shields.get(slot.shields.size() - 1);
                    line += " | щит " + top.currentHp + "/" + top.value;
                }
                lines.add(line);
            } else {
                lines.add("[" + (slot.slotIndex + 1) + "] скрыта");
            }
        }
        return lines;
    }

    private static List<String> operationLines(PlayerState p) {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < p.operations.size(); i++) {
            OperationState op = p.operations.get(i);
            String line = "Оп[" + (i + 1) + "] " + op.getName();
            if (op.maxResistance > 0) line += " " + op.currentResistance + "/" + op.maxResistance;
            if (op.used) line += " (исп.)";
            if (op.stashed != null) line += " (стэш)";
            lines.add(line);
        }
        return lines;
    }
}