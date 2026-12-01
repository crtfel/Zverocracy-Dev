package com.example.zverocracy.network;

import com.example.zverocracy.client.ClientGameView;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class ClientboundGameViewPacket {

    public static class HandEntry {
        public String name = "";
        public String type = "";
        public String sub = "";
        public String color = "";
        public int value;
    }

    public static class OppView {
        public String name = "";
        public boolean eliminated;
        public List<String> terr = new ArrayList<>();
        public List<String> ops = new ArrayList<>();
    }

    public boolean inGame;
    public boolean gameOver;
    public String currentTurnName = "";
    public String winnerName = "";
    public String myName = "";
    public boolean myReactionTurn;
    public boolean myPlaced;
    public int myFaction;
    public int[] factionCounts = new int[6];
    public String phase = "play";
    public String reactionNeeded = "";
    public String orderText = "";
    public String orderKind = "";
    public String orderSub = "";
    public String attackerName = "";
    public String targetName = "";
    public int secondsLeft;
    public String fx = "";
    public long fxId;
    public String fxMsg = "";
    public boolean nukeActive;
    public int nukeRemainTicks;
    public int nukeTotalTicks = 200;
    public String nukeBanner = "";
    public boolean reconPending;
    public String reconActorName = "";
    public String reconTargetName = "";
    public int reconCount;
    public boolean camoPending;
    public String camoActorName = "";
    public String camoTargetName = "";
    public int camoCount;
    public int deckCount;
    public List<HandEntry> hand = new ArrayList<>();
    public List<HandEntry> discard = new ArrayList<>();
    public List<String> ownTerr = new ArrayList<>();
    public List<String> ownOps = new ArrayList<>();
    public List<OppView> opponents = new ArrayList<>();

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(inGame);
        buf.writeBoolean(gameOver);
        buf.writeUtf(currentTurnName);
        buf.writeUtf(winnerName);
        buf.writeUtf(myName);
        buf.writeBoolean(myReactionTurn);
        buf.writeBoolean(myPlaced);
        buf.writeInt(myFaction);
        buf.writeInt(factionCounts.length);
        for (int c : factionCounts) buf.writeInt(c);
        buf.writeUtf(phase);
        buf.writeUtf(reactionNeeded);
        buf.writeUtf(orderText);
        buf.writeUtf(orderKind);
        buf.writeUtf(orderSub);
        buf.writeUtf(attackerName);
        buf.writeUtf(targetName);
        buf.writeInt(secondsLeft);
        buf.writeUtf(fx);
        buf.writeLong(fxId);
        buf.writeUtf(fxMsg);
        buf.writeBoolean(nukeActive);
        buf.writeInt(nukeRemainTicks);
        buf.writeInt(nukeTotalTicks);
        buf.writeUtf(nukeBanner);
        buf.writeBoolean(reconPending);
        buf.writeUtf(reconActorName);
        buf.writeUtf(reconTargetName);
        buf.writeInt(reconCount);
        buf.writeBoolean(camoPending);
        buf.writeUtf(camoActorName);
        buf.writeUtf(camoTargetName);
        buf.writeInt(camoCount);
        buf.writeInt(deckCount);
        buf.writeInt(hand.size());
        for (HandEntry e : hand) writeEntry(buf, e);
        buf.writeInt(discard.size());
        for (HandEntry e : discard) writeEntry(buf, e);
        writeStrings(buf, ownTerr);
        writeStrings(buf, ownOps);
        buf.writeInt(opponents.size());
        for (OppView o : opponents) {
            buf.writeUtf(o.name);
            buf.writeBoolean(o.eliminated);
            writeStrings(buf, o.terr);
            writeStrings(buf, o.ops);
        }
    }

    private static void writeEntry(FriendlyByteBuf buf, HandEntry e) {
        buf.writeUtf(e.name);
        buf.writeUtf(e.type);
        buf.writeUtf(e.sub);
        buf.writeUtf(e.color);
        buf.writeInt(e.value);
    }

    public static ClientboundGameViewPacket decode(FriendlyByteBuf buf) {
        ClientboundGameViewPacket msg = new ClientboundGameViewPacket();
        msg.inGame = buf.readBoolean();
        msg.gameOver = buf.readBoolean();
        msg.currentTurnName = buf.readUtf();
        msg.winnerName = buf.readUtf();
        msg.myName = buf.readUtf();
        msg.myReactionTurn = buf.readBoolean();
        msg.myPlaced = buf.readBoolean();
        msg.myFaction = buf.readInt();
        int fcN = buf.readInt();
        msg.factionCounts = new int[fcN];
        for (int i = 0; i < fcN; i++) msg.factionCounts[i] = buf.readInt();
        msg.phase = buf.readUtf();
        msg.reactionNeeded = buf.readUtf();
        msg.orderText = buf.readUtf();
        msg.orderKind = buf.readUtf();
        msg.orderSub = buf.readUtf();
        msg.attackerName = buf.readUtf();
        msg.targetName = buf.readUtf();
        msg.secondsLeft = buf.readInt();
        msg.fx = buf.readUtf();
        msg.fxId = buf.readLong();
        msg.fxMsg = buf.readUtf();
        msg.nukeActive = buf.readBoolean();
        msg.nukeRemainTicks = buf.readInt();
        msg.nukeTotalTicks = buf.readInt();
        msg.nukeBanner = buf.readUtf();
        msg.reconPending = buf.readBoolean();
        msg.reconActorName = buf.readUtf();
        msg.reconTargetName = buf.readUtf();
        msg.reconCount = buf.readInt();
        msg.camoPending = buf.readBoolean();
        msg.camoActorName = buf.readUtf();
        msg.camoTargetName = buf.readUtf();
        msg.camoCount = buf.readInt();
        msg.deckCount = buf.readInt();
        int hn = buf.readInt();
        for (int i = 0; i < hn; i++) msg.hand.add(readEntry(buf));
        int dn = buf.readInt();
        for (int i = 0; i < dn; i++) msg.discard.add(readEntry(buf));
        msg.ownTerr = readStrings(buf);
        msg.ownOps = readStrings(buf);
        int on = buf.readInt();
        for (int i = 0; i < on; i++) {
            OppView o = new OppView();
            o.name = buf.readUtf();
            o.eliminated = buf.readBoolean();
            o.terr = readStrings(buf);
            o.ops = readStrings(buf);
            msg.opponents.add(o);
        }
        return msg;
    }

    private static HandEntry readEntry(FriendlyByteBuf buf) {
        HandEntry e = new HandEntry();
        e.name = buf.readUtf();
        e.type = buf.readUtf();
        e.sub = buf.readUtf();
        e.color = buf.readUtf();
        e.value = buf.readInt();
        return e;
    }

    private static void writeStrings(FriendlyByteBuf buf, List<String> list) {
        buf.writeInt(list.size());
        for (String s : list) buf.writeUtf(s);
    }

    private static List<String> readStrings(FriendlyByteBuf buf) {
        int n = buf.readInt();
        List<String> list = new ArrayList<>();
        for (int i = 0; i < n; i++) list.add(buf.readUtf());
        return list;
    }

    public static void handle(ClientboundGameViewPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientGameView.apply(msg));
        ctx.get().setPacketHandled(true);
    }
}