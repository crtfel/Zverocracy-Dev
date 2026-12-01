package com.example.zverocracy.game;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CardInstance {

    public UUID uuid;
    public String cardId;
    public CardType type;
    public String subType;
    public AttackColor color;
    public int value;

    public int currentHp = 0;
    public int effectiveDamage = 0;
    public AttackColor hitColor = AttackColor.NONE;

    public final List<CardInstance> damageCards = new ArrayList<>();

    public CardInstance(String cardId, CardType type, String subType, AttackColor color, int value) {
        this.uuid = UUID.randomUUID();
        this.cardId = cardId;
        this.type = type;
        this.subType = subType;
        this.color = color;
        this.value = value;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("uuid", uuid);
        tag.putString("cardId", cardId);
        tag.putString("type", type.name());
        tag.putString("subType", subType == null ? "" : subType);
        tag.putString("color", color.name());
        tag.putInt("value", value);
        tag.putInt("currentHp", currentHp);
        tag.putInt("effectiveDamage", effectiveDamage);
        tag.putString("hitColor", hitColor.name());

        ListTag damageTag = new ListTag();
        for (CardInstance card : damageCards) {
            damageTag.add(card.toTag());
        }
        tag.put("damageCards", damageTag);

        return tag;
    }

    public static CardInstance fromTag(CompoundTag tag) {
        CardInstance card = new CardInstance(
                tag.getString("cardId"),
                CardType.valueOf(tag.getString("type")),
                tag.getString("subType"),
                AttackColor.valueOf(tag.getString("color")),
                tag.getInt("value")
        );
        card.uuid = tag.getUUID("uuid");
        card.currentHp = tag.getInt("currentHp");
        card.effectiveDamage = tag.getInt("effectiveDamage");
        card.hitColor = AttackColor.valueOf(tag.getString("hitColor"));

        ListTag damageTag = tag.getList("damageCards", Tag.TAG_COMPOUND);
        for (int i = 0; i < damageTag.size(); i++) {
            card.damageCards.add(CardInstance.fromTag(damageTag.getCompound(i)));
        }

        return card;
    }

    public String getDisplayName() {
        switch (type) {
            case ATTACK: {
                if ("attack_nuke".equals(cardId)) {
                    return "Ядерный удар";
                }
                String colorName = switch (color) {
                    case BLUE -> "синяя";
                    case RED -> "красная";
                    case GREEN -> "зелёная";
                    case UNIVERSAL -> "универсальная";
                    default -> "???";
                };
                return "Атака (" + colorName + "), номинал " + value;
            }
            case ACTION: {
                return switch (subType) {
                    case "defense" -> "Защита " + value;
                    case "camouflage" -> "Маскировка " + value;
                    case "repair" -> "Ремонт " + value;
                    case "recon" -> "Разведка " + value;
                    case "sabotage" -> "Саботаж " + value;
                    default -> "Действие";
                };
            }
            case REACTION: {
                if ("pro".equals(subType)) return "ПРО";
                if ("cancel".equals(subType)) return "Отмена действия";
                return "Реакция";
            }
            case OPERATION: {
                return "Операция " + Operations.get(cardId).name;
            }
            default:
                return cardId;
        }
    }
}