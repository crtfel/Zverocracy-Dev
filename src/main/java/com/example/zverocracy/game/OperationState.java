package com.example.zverocracy.game;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class OperationState {

    public UUID uuid;
    public String operationId;
    public UUID owner;
    public int maxResistance;
    public int currentResistance;
    public boolean used;
    public CardInstance stashed = null;

    public final List<CardInstance> damageCards = new ArrayList<>();
    public final List<CardInstance> shields = new ArrayList<>();

    public OperationState(String operationId, UUID owner) {
        this.uuid = UUID.randomUUID();
        this.operationId = operationId;
        this.owner = owner;
        Operations.OperationDef def = Operations.get(operationId);
        this.maxResistance = def.resistance;
        this.currentResistance = def.resistance;
        this.used = false;
    }

    public String getName() {
        return Operations.get(operationId).name;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("uuid", uuid);
        tag.putString("operationId", operationId);
        tag.putUUID("owner", owner);
        tag.putInt("maxResistance", maxResistance);
        tag.putInt("currentResistance", currentResistance);
        tag.putBoolean("used", used);

        if (stashed != null) {
            tag.put("stashed", stashed.toTag());
        }

        ListTag damageTag = new ListTag();
        for (CardInstance card : damageCards) {
            damageTag.add(card.toTag());
        }
        tag.put("damageCards", damageTag);

        ListTag shieldsTag = new ListTag();
        for (CardInstance card : shields) {
            shieldsTag.add(card.toTag());
        }
        tag.put("shields", shieldsTag);

        return tag;
    }

    public static OperationState fromTag(CompoundTag tag) {
        OperationState op = new OperationState(tag.getString("operationId"), tag.getUUID("owner"));
        op.uuid = tag.getUUID("uuid");
        op.maxResistance = tag.getInt("maxResistance");
        op.currentResistance = tag.getInt("currentResistance");
        op.used = tag.getBoolean("used");

        if (tag.contains("stashed")) {
            op.stashed = CardInstance.fromTag(tag.getCompound("stashed"));
        }

        ListTag damageTag = tag.getList("damageCards", Tag.TAG_COMPOUND);
        for (int i = 0; i < damageTag.size(); i++) {
            op.damageCards.add(CardInstance.fromTag(damageTag.getCompound(i)));
        }

        ListTag shieldsTag = tag.getList("shields", Tag.TAG_COMPOUND);
        for (int i = 0; i < shieldsTag.size(); i++) {
            op.shields.add(CardInstance.fromTag(shieldsTag.getCompound(i)));
        }

        return op;
    }
}