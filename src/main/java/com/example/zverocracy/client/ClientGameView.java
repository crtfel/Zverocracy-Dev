package com.example.zverocracy.client;

import com.example.zverocracy.network.ClientboundGameViewPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

public class ClientGameView {
    public static volatile boolean inGame;
    public static volatile boolean gameOver;
    public static volatile boolean myReactionTurn;
    public static volatile boolean myPlaced;
    public static volatile int deckCount;
    public static volatile int myFaction;
    public static volatile int[] factionCounts = new int[6];
    public static volatile String phase = "play";
    public static volatile String currentTurnName = "";
    public static volatile String winnerName = "";
    public static volatile String myName = "";
    public static volatile String reactionNeeded = "";
    public static volatile String orderText = "";
    public static volatile String orderKind = "";
    public static volatile String orderSub = "";
    public static volatile String attackerName = "";
    public static volatile String targetName = "";
    public static volatile String dispKind = "";
    public static volatile String dispSub = "";
    public static volatile String dispAttacker = "";
    public static volatile String dispTarget = "";
    public static volatile int secondsLeft;
    public static volatile String fx = "";
    public static volatile long fxId;
    public static volatile String fxMsg = "";
    public static volatile long fxStartMs;
    public static volatile long launchStartMs;
    public static volatile long impactStartMs;
    public static volatile boolean nukeActive;
    public static volatile int nukeRemainTicks;
    public static volatile int nukeTotalTicks = 200;
    public static volatile String nukeBanner = "";
    public static volatile long nukeDetectMs;
    public static volatile boolean reconPending;
    public static volatile String reconActorName = "";
    public static volatile String reconTargetName = "";
    public static volatile int reconCount;
    public static volatile boolean camoPending;
    public static volatile String camoActorName = "";
    public static volatile String camoTargetName = "";
    public static volatile int camoCount;
    public static volatile List<ClientboundGameViewPacket.HandEntry> hand = new ArrayList<>();
    public static volatile List<ClientboundGameViewPacket.HandEntry> discard = new ArrayList<>();
    public static volatile List<String> ownTerr = new ArrayList<>();
    public static volatile List<String> ownOps = new ArrayList<>();
    public static volatile List<ClientboundGameViewPacket.OppView> opponents = new ArrayList<>();

    public static void apply(ClientboundGameViewPacket msg) {
        inGame = msg.inGame;
        gameOver = msg.gameOver;
        currentTurnName = msg.currentTurnName;
        winnerName = msg.winnerName;
        myName = msg.myName;
        myReactionTurn = msg.myReactionTurn;
        myPlaced = msg.myPlaced;
        deckCount = msg.deckCount;
        myFaction = msg.myFaction;
        factionCounts = msg.factionCounts;
        phase = msg.phase;
        reactionNeeded = msg.reactionNeeded;
        orderText = msg.orderText;
        orderKind = msg.orderKind;
        orderSub = msg.orderSub;
        attackerName = msg.attackerName;
        targetName = msg.targetName;
        secondsLeft = msg.secondsLeft;
        long now = System.currentTimeMillis();
        fx = msg.fx;
        if (msg.fxId != fxId) {
            fxId = msg.fxId;
            fxStartMs = now;
            if ("launch".equals(msg.fx) || msg.fx.startsWith("action_")) {
                launchStartMs = now;
                fxMsg = "";
            } else if ("intercept".equals(msg.fx)) {
                fxMsg = "🛡 Приказ отменён!";
            } else {
                fxMsg = msg.fxMsg;
                impactStartMs = now;
            }
        }
        if (!msg.orderKind.isEmpty()) {
            dispKind = msg.orderKind;
            dispSub = msg.orderSub;
            dispAttacker = msg.attackerName;
            dispTarget = msg.targetName;
        }
        if (msg.nukeActive && !nukeActive) {
            nukeDetectMs = now;
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.BEACON_AMBIENT, 1f, 1f));
        }
        if (!msg.nukeActive && nukeActive) {
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.GENERIC_EXPLODE, 0.8f, 1f));
        }
        nukeActive = msg.nukeActive;
        nukeRemainTicks = msg.nukeRemainTicks;
        nukeTotalTicks = msg.nukeTotalTicks;
        nukeBanner = msg.nukeBanner;
        reconPending = msg.reconPending;
        reconActorName = msg.reconActorName;
        reconTargetName = msg.reconTargetName;
        reconCount = msg.reconCount;
        camoPending = msg.camoPending;
        camoActorName = msg.camoActorName;
        camoTargetName = msg.camoTargetName;
        camoCount = msg.camoCount;
        hand = msg.hand;
        discard = msg.discard;
        ownTerr = msg.ownTerr;
        ownOps = msg.ownOps;
        opponents = msg.opponents;
    }
}