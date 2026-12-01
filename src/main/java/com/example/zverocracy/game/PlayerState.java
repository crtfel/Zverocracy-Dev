package com.example.zverocracy.game;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PlayerState {

    public UUID playerId;
    public String name = "";
    public boolean isBot = false;
    public int faction = 0;
    public boolean placed = false;
    public boolean eliminated = false;
    public boolean usedOrderThisTurn = false;
    public final List<CardInstance> hand = new ArrayList<>();
    public final List<OperationState> operations = new ArrayList<>();
    public final List<TerritorySlot> territories = new ArrayList<>();
    public BlockPos siloPos;
    public BlockPos samPos;
    public BlockPos radarPos;
    public BlockPos spawnPos;

    public PlayerState() {}

    public PlayerState(UUID playerId, String name) {
        this.playerId = playerId;
        this.name = name;
    }

    public boolean hasAliveObject(TerritoryType type) {
        for (TerritorySlot t : territories) if (t.type == type && !t.destroyed) return true;
        return false;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("playerId", playerId);
        tag.putString("name", name);
        tag.putBoolean("isBot", isBot);
        tag.putInt("faction", faction);
        tag.putBoolean("placed", placed);
        tag.putBoolean("eliminated", eliminated);
        tag.putBoolean("usedOrderThisTurn", usedOrderThisTurn);
        ListTag handTag = new ListTag();
        for (CardInstance c : hand) handTag.add(c.toTag());
        tag.put("hand", handTag);
        ListTag opsTag = new ListTag();
        for (OperationState o : operations) opsTag.add(o.toTag());
        tag.put("operations", opsTag);
        ListTag terrTag = new ListTag();
        for (TerritorySlot t : territories) terrTag.add(t.toTag());
        tag.put("territories", terrTag);
        if (siloPos != null) tag.putLong("siloPos", siloPos.asLong());
        if (samPos != null) tag.putLong("samPos", samPos.asLong());
        if (radarPos != null) tag.putLong("radarPos", radarPos.asLong());
        if (spawnPos != null) tag.putLong("spawnPos", spawnPos.asLong());
        return tag;
    }

    public static PlayerState fromTag(CompoundTag tag) {
        PlayerState state = new PlayerState();
        state.playerId = tag.getUUID("playerId");
        state.name = tag.getString("name");
        state.isBot = tag.getBoolean("isBot");
        state.faction = tag.getInt("faction");
        state.placed = tag.getBoolean("placed");
        state.eliminated = tag.getBoolean("eliminated");
        state.usedOrderThisTurn = tag.getBoolean("usedOrderThisTurn");
        ListTag handTag = tag.getList("hand", Tag.TAG_COMPOUND);
        for (int i = 0; i < handTag.size(); i++) state.hand.add(CardInstance.fromTag(handTag.getCompound(i)));
        ListTag opsTag = tag.getList("operations", Tag.TAG_COMPOUND);
        for (int i = 0; i < opsTag.size(); i++) state.operations.add(OperationState.fromTag(opsTag.getCompound(i)));
        ListTag terrTag = tag.getList("territories", Tag.TAG_COMPOUND);
        for (int i = 0; i < terrTag.size(); i++) state.territories.add(TerritorySlot.fromTag(terrTag.getCompound(i)));
        if (tag.contains("siloPos")) state.siloPos = BlockPos.of(tag.getLong("siloPos"));
        if (tag.contains("samPos")) state.samPos = BlockPos.of(tag.getLong("samPos"));
        if (tag.contains("radarPos")) state.radarPos = BlockPos.of(tag.getLong("radarPos"));
        if (tag.contains("spawnPos")) state.spawnPos = BlockPos.of(tag.getLong("spawnPos"));
        return state;
    }
}