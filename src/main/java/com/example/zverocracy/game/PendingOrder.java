package com.example.zverocracy.game;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PendingOrder {

    public UUID attackerId;
    public CardInstance card;
    public String orderKind = "attack";
    public UUID targetPlayerId;
    public int targetSlot = -1;
    public boolean targetIsOp = false;
    public final List<Integer> extraSlots = new ArrayList<>();
    public final List<UUID> reactionQueue = new ArrayList<>();
    public int queueIndex = 0;
    public int deadlineTick = 0;
    public int startTick = 0;

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        if (attackerId != null) tag.putUUID("attackerId", attackerId);
        if (card != null) tag.put("card", card.toTag());
        tag.putString("orderKind", orderKind);
        if (targetPlayerId != null) tag.putUUID("targetPlayerId", targetPlayerId);
        tag.putInt("targetSlot", targetSlot);
        tag.putBoolean("targetIsOp", targetIsOp);

        ListTag extraTag = new ListTag();
        for (int s : extraSlots) {
            CompoundTag t = new CompoundTag();
            t.putInt("slot", s);
            extraTag.add(t);
        }
        tag.put("extraSlots", extraTag);

        ListTag queueTag = new ListTag();
        for (UUID uuid : reactionQueue) {
            CompoundTag t = new CompoundTag();
            t.putUUID("uuid", uuid);
            queueTag.add(t);
        }
        tag.put("reactionQueue", queueTag);

        tag.putInt("queueIndex", queueIndex);
        tag.putInt("deadlineTick", deadlineTick);
        tag.putInt("startTick", startTick);
        return tag;
    }

    public static PendingOrder fromTag(CompoundTag tag) {
        PendingOrder order = new PendingOrder();
        if (tag.contains("attackerId")) order.attackerId = tag.getUUID("attackerId");
        if (tag.contains("card")) order.card = CardInstance.fromTag(tag.getCompound("card"));
        order.orderKind = tag.getString("orderKind");
        if (order.orderKind.isEmpty()) order.orderKind = "attack";
        if (tag.contains("targetPlayerId")) order.targetPlayerId = tag.getUUID("targetPlayerId");
        order.targetSlot = tag.getInt("targetSlot");
        order.targetIsOp = tag.getBoolean("targetIsOp");

        ListTag extraTag = tag.getList("extraSlots", Tag.TAG_COMPOUND);
        for (int i = 0; i < extraTag.size(); i++) order.extraSlots.add(extraTag.getCompound(i).getInt("slot"));

        ListTag queueTag = tag.getList("reactionQueue", Tag.TAG_COMPOUND);
        for (int i = 0; i < queueTag.size(); i++) order.reactionQueue.add(queueTag.getCompound(i).getUUID("uuid"));

        order.queueIndex = tag.getInt("queueIndex");
        order.deadlineTick = tag.getInt("deadlineTick");
        order.startTick = tag.getInt("startTick");
        return order;
    }
}