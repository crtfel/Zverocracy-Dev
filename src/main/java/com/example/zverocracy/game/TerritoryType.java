package com.example.zverocracy.game;

import java.util.List;

public enum TerritoryType {

    FREE,
    HQ,
    MILITARY_BASE,
    RADIO_CENTER,
    INTEL_BUREAU,
    SUPPLY_BASE;

    public boolean isMilitaryObject() {
        return this != FREE;
    }

    public int getMaxHp() {
        switch (this) {
            case HQ: return 6;
            case MILITARY_BASE: return 5;
            case RADIO_CENTER: return 4;
            case INTEL_BUREAU: return 5;
            case SUPPLY_BASE: return 5;
            default: return 0;
        }
    }

    public List<AttackColor> getColors() {
        switch (this) {
            case HQ: return List.of(AttackColor.RED);
            case MILITARY_BASE: return List.of(AttackColor.BLUE, AttackColor.GREEN);
            case RADIO_CENTER: return List.of(AttackColor.RED, AttackColor.GREEN);
            case INTEL_BUREAU: return List.of(AttackColor.RED, AttackColor.BLUE);
            case SUPPLY_BASE: return List.of(AttackColor.BLUE, AttackColor.GREEN);
            default: return List.of();
        }
    }

    public String getColorsRu() {
        switch (this) {
            case HQ: return "красный";
            case MILITARY_BASE: return "сине-зелёный";
            case RADIO_CENTER: return "красно-зелёный";
            case INTEL_BUREAU: return "красно-синий";
            case SUPPLY_BASE: return "сине-зелёный";
            default: return "-";
        }
    }

    public String getDisplayName() {
        switch (this) {
            case FREE: return "Свободная территория";
            case HQ: return "Штаб";
            case MILITARY_BASE: return "Военная база";
            case RADIO_CENTER: return "Центр РЭМ";
            case INTEL_BUREAU: return "Разведуправление";
            case SUPPLY_BASE: return "База снабжения";
            default: return "?";
        }
    }
}