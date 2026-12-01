package com.example.zverocracy.game;

public class Factions {
    public static final int COUNT = 5;

    public static String name(int id) {
        switch (id) {
            case 1: return "Медведи";
            case 2: return "Орлы";
            case 3: return "Носороги";
            case 4: return "Пеликаны";
            case 5: return "Драконы";
            default: return "—";
        }
    }

    public static int color(int id) {
        switch (id) {
            case 1: return 0xFF2F6B2F;
            case 2: return 0xFF55606A;
            case 3: return 0xFF707880;
            case 4: return 0xFF2255AA;
            case 5: return 0xFF8F2F2F;
            default: return 0xFF333333;
        }
    }

    public static String textureKey(int id) {
        switch (id) {
            case 1: return "bear";
            case 2: return "eagle";
            case 3: return "rhino";
            case 4: return "pelican";
            case 5: return "cardinal";
            default: return "";
        }
    }
}