package com.example.zverocracy.game;

public class TargetRef {

    public final boolean isOp;
    public final int index; // 0-based

    public TargetRef(boolean isOp, int index) {
        this.isOp = isOp;
        this.index = index;
    }

    public static TargetRef parse(String s) {
        if (s == null || s.length() < 2) {
            return null;
        }
        char c = Character.toLowerCase(s.charAt(0));
        try {
            int n = Integer.parseInt(s.substring(1));
            if (c == 't') {
                return new TargetRef(false, n - 1);
            }
            if (c == 'o') {
                return new TargetRef(true, n - 1);
            }
        } catch (NumberFormatException ignored) {
        }
        return null;
    }
}