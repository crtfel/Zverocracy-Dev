package com.example.zverocracy.game;

public enum AttackColor {
    BLUE,
    RED,
    GREEN,
    UNIVERSAL,
    NUCLEAR,
    NONE;

    public String getRussianName() {
        switch (this) {
            case BLUE: return "синий";
            case RED: return "красный";
            case GREEN: return "зелёный";
            case UNIVERSAL: return "универсальный";
            case NUCLEAR: return "ядерный";
            default: return "-";
        }
    }
}