package com.example.zverocracy.game;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TerritorySlot {

    public UUID owner;
    public int slotIndex;
    public TerritoryType type;
    public boolean revealed;
    public boolean destroyed;

    public int maxHp;
    public int currentHp;

    public BlockPos visualPos = null;
    public String lastVisual = "";

    public final List<CardInstance> damageCards = new ArrayList<>();
    public final List<CardInstance> shields = new ArrayList<>();

    public TerritorySlot(UUID owner, int slotIndex, TerritoryType type) {
        this.owner = owner;
        this.slotIndex = slotIndex;
        this.type = type;
        this.revealed = false;
        this.destroyed = false;
        this.maxHp = type.getMaxHp();
        this.currentHp = type.getMaxHp();
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("owner", owner);
        tag.putInt("slotIndex", slotIndex);
        tag.putString("type", type.name());
        tag.putBoolean("revealed", revealed);
        tag.putBoolean("destroyed", destroyed);
        tag.putInt("maxHp", maxHp);
        tag.putInt("currentHp", currentHp);
        tag.putString("lastVisual", lastVisual);

        if (visualPos != null) {
            tag.putLong("visualPos", visualPos.asLong());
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

    public static TerritorySlot fromTag(CompoundTag tag) {
        TerritorySlot slot = new TerritorySlot(
                tag.getUUID("owner"),
                tag.getInt("slotIndex"),
                TerritoryType.valueOf(tag.getString("type"))
        );
        slot.revealed = tag.getBoolean("revealed");
        slot.destroyed = tag.getBoolean("destroyed");
        slot.maxHp = tag.getInt("maxHp");
        slot.currentHp = tag.getInt("currentHp");
        slot.lastVisual = tag.getString("lastVisual");

        if (tag.contains("visualPos")) {
            slot.visualPos = BlockPos.of(tag.getLong("visualPos"));
        }

        ListTag damageTag = tag.getList("damageCards", Tag.TAG_COMPOUND);
        for (int i = 0; i < damageTag.size(); i++) {
            slot.damageCards.add(CardInstance.fromTag(damageTag.getCompound(i)));
        }

        ListTag shieldsTag = tag.getList("shields", Tag.TAG_COMPOUND);
        for (int i = 0; i < shieldsTag.size(); i++) {
            slot.shields.add(CardInstance.fromTag(shieldsTag.getCompound(i)));
        }

        return slot;
    }
}