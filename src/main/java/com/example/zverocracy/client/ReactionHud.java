package com.example.zverocracy.client;

import com.example.zverocracy.network.ClientboundGameViewPacket;
import com.example.zverocracy.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

public class ReactionHud {

    public static String confirmCmd = null;
    public static String confirmText = null;

    private static class Btn {
        int x, y, w, h;
        Runnable onClick;
    }

    private static final List<Btn> buttons = new ArrayList<>();

    public static void askConfirm(String cmd, String text) {
        confirmCmd = cmd;
        confirmText = text;
    }

    public static boolean onMouse(int button, double mx, double my) {
        if (button != 0) return false;
        for (Btn b : buttons) {
            if (mx >= b.x && mx <= b.x + b.w && my >= b.y && my <= b.y + b.h) {
                b.onClick.run();
                return true;
            }
        }
        return false;
    }

    public static boolean popupActive() {
        if (ClientGameView.nukeActive) return false;
        boolean orderActive = !ClientGameView.orderKind.isEmpty();
        String kind = orderActive ? ClientGameView.orderKind : ClientGameView.dispKind;
        if (kind.isEmpty()) return false;
        if (orderActive) return true;
        if (ClientGameView.camoPending || ClientGameView.reconPending) return false;
        long now = System.currentTimeMillis();
        String fx = ClientGameView.fx;
        if (fx.equals("impact") || fx.equals("nuke")) return (now - ClientGameView.impactStartMs) / 1000f <= 5f;
        if (fx.equals("intercept")) return (now - ClientGameView.fxStartMs) / 1000f <= 3f;
        if (fx.equals("done")) return (now - ClientGameView.fxStartMs) / 1000f <= 2.5f;
        return false;
    }

    public static void render(GuiGraphics gui) {
        buttons.clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int W = mc.getWindow().getGuiScaledWidth();
        int H = mc.getWindow().getGuiScaledHeight();

        drawNukeBar(gui, mc, W, H);

        if (mc.screen != null) return;

        if (confirmCmd != null) {
            int bw = 240, bh = 64;
            int x = W / 2 - bw / 2, y = H / 2 - bh / 2;
            gui.fill(x, y, x + bw, y + bh, 0xFF101828);
            gui.renderOutline(x, y, bw, bh, 0xFF5A6B8C);
            gui.drawString(mc.font, confirmText == null ? "Подтвердить приказ?" : confirmText, x + 10, y + 10, 0xFFE8F1FF);
            button(gui, mc, x + 12, y + bh - 26, 100, 18, "Подтвердить", () -> {
                String cmd = confirmCmd;
                confirmCmd = null;
                ModNetwork.sendAction(cmd);
            });
            button(gui, mc, x + bw - 112, y + bh - 26, 100, 18, "Отмена", () -> confirmCmd = null);
            return;
        }

        drawPopupAnim(gui, mc, W, H);
    }

    public static void drawNukeBar(GuiGraphics gui, Minecraft mc, int W, int H) {
        if (!ClientGameView.nukeActive) return;
        float since = (System.currentTimeMillis() - ClientGameView.nukeDetectMs) / 1000f;
        if (since < 2f) return;
        float appear = Math.min(1, (since - 2f) / 1f);
        int h = 26;
        int y = (int) (4 - (1 - appear) * 30);
        gui.fill(0, y, W, y + h, 0xFFDDD8D0);
        for (int x = -20; x < W + 20; x += 24) {
            gui.fill(x + 6, y, x + 14, y + h, 0xFFB23A2E);
        }
        int cw = 430;
        int x0 = W / 2 - cw / 2;
        gui.fill(x0, y, x0 + cw, y + h, 0xFF3A3F44);
        gui.fill(x0 + 4, y + 4, x0 + 8, y + h - 4, 0xFFB23A2E);
        gui.fill(x0 + cw - 8, y + 4, x0 + cw - 4, y + h - 4, 0xFFB23A2E);
        gui.drawString(mc.font, "WARNING", x0 + 40, y + 5, 0xFFB23A2E);
        gui.drawString(mc.font, "ЯДЕРНЫЙ УДАР: " + ClientGameView.nukeBanner, x0 + 40, y + 15, 0xFFDDD8D0);
        float elapsedTicks = (System.currentTimeMillis() - ClientGameView.nukeDetectMs) / 50f;
        float rem = Math.max(0, ClientGameView.nukeTotalTicks - elapsedTicks);
        int sec = (int) (rem / 20);
        int dec = (int) ((rem % 20) / 2);
        String t = "0:" + (sec < 10 ? "0" + sec : sec) + "." + dec;
        gui.drawString(mc.font, t, x0 + cw - 70, y + 8, 0xFFFFFFFF);
    }

    public static void drawPopupAnim(GuiGraphics gui, Minecraft mc, int W, int H) {
        boolean orderActive = !ClientGameView.orderKind.isEmpty();
        String kind = orderActive ? ClientGameView.orderKind : ClientGameView.dispKind;
        if (kind.isEmpty()) return;
        String sub = orderActive ? ClientGameView.orderSub : ClientGameView.dispSub;
        String att = orderActive ? ClientGameView.attackerName : ClientGameView.dispAttacker;
        String tgt = orderActive ? ClientGameView.targetName : ClientGameView.dispTarget;

        long now = System.currentTimeMillis();
        String fx = ClientGameView.fx;
        boolean isAttack = kind.equals("attack");
        boolean isSabotage = sub.equals("sabotage");
        boolean iAmTarget = ClientGameView.myName.equals(tgt);
        int dir = iAmTarget ? -1 : 1;

        if (!orderActive) {
            if (fx.equals("impact") || fx.equals("nuke")) {
                if ((now - ClientGameView.impactStartMs) / 1000f > 5f) return;
            } else if (fx.equals("intercept")) {
                if ((now - ClientGameView.fxStartMs) / 1000f > 3f) return;
            } else if (fx.equals("done")) {
                if ((now - ClientGameView.fxStartMs) / 1000f > 2.5f) return;
            } else return;
        }

        int bw = 460, bh = 120;
        int x = W / 2 - bw / 2, y = 26;
        gui.fill(x, y, x + bw, y + bh, 0xFF0D2440);
        gui.renderOutline(x, y, bw, bh, 0xFF5A6B8C);

        String banner = att + " -> " + tgt + ": " + orderLabel(kind, sub);
        gui.drawString(mc.font, banner, x + bw / 2 - mc.font.width(banner) / 2, y + 8, 0xFFFFD75E);

        int cy = y + 48;

        if (isAttack) {
            if (fx.equals("intercept")) {
                float t = (now - ClientGameView.fxStartMs) / 1000f;
                float p = Math.min(1, t / 1.08f);
                if (t < 1.08f) {
                    int lx = lerp(x + 20, x + bw / 2 - 8, p);
                    int rx = lerp(x + bw - 20, x + bw / 2 + 8, p);
                    drawRocket(gui, dir == 1 ? lx : rx, arcYIn(cy, dir == 1 ? lx : rx, x, bw), dir);
                    drawRocket(gui, dir == 1 ? rx : lx, arcYIn(cy, dir == 1 ? rx : lx, x, bw), -dir);
                    label(gui, mc, x, bw, y + 70, "🚀 Встречный перехват...", 0xFFE8F1FF);
                } else {
                    drawBoom(gui, x + bw / 2, cy, t - 1.08f);
                    label(gui, mc, x, bw, y + 70, "🛡 Применено ПРО! Ракеты сбиты.", 0xFF7CFC7C);
                    label(gui, mc, x, bw, y + 82, trim(ClientGameView.fxMsg), 0xFFE8F1FF);
                }
            } else if (fx.equals("nuke")) {
                float t2 = (now - ClientGameView.impactStartMs) / 1000f;
                float tb = Math.min(t2, 1.0f);
                int r = 6 + (int) (tb * 14);
                int col = tb < 0.5f ? 0xFFFFDD55 : 0xFFAA5522;
                int ex = x + bw / 2;
                gui.fill(ex - r, cy - r / 2, ex + r, cy + r / 2, col);
                gui.fill(ex - r / 2, cy - r, ex + r / 2, cy + r, col);
                label(gui, mc, x, bw, y + 70, "☢ ЯДЕРНЫЙ УДАР!", 0xFFFF6B6B);
                label(gui, mc, x, bw, y + 82, trim(ClientGameView.fxMsg), 0xFFE8F1FF);
            } else if (fx.equals("impact")) {
                float t2 = (now - ClientGameView.impactStartMs) / 1000f;
                float pStart = Math.min(1f, (ClientGameView.impactStartMs - ClientGameView.launchStartMs) / 20000f);
                float p = pStart + (1 - pStart) * Math.min(1, t2 / 0.8f);
                if (t2 < 0.8f) {
                    int rx2 = dir == 1 ? lerp(x + 20, x + bw - 20, p) : lerp(x + bw - 20, x + 20, p);
                    drawRocket(gui, rx2, arcYIn(cy, rx2, x, bw), dir);
                    label(gui, mc, x, bw, y + 70, "🚀 Ракеты ускоряются и долетают...", 0xFFE8F1FF);
                } else {
                    drawBoom(gui, dir == 1 ? x + bw - 20 : x + 20, cy, t2 - 0.8f);
                    label(gui, mc, x, bw, y + 70, "💥 Ракеты достигли цели: " + tgt + "!", 0xFFFF6B6B);
                    label(gui, mc, x, bw, y + 82, trim(ClientGameView.fxMsg), 0xFFE8F1FF);
                }
            } else {
                float p = Math.min(1, (now - ClientGameView.launchStartMs) / 20000f);
                int rx2 = dir == 1 ? lerp(x + 20, x + bw - 20, p) : lerp(x + bw - 20, x + 20, p);
                drawRocket(gui, rx2, arcYIn(cy, rx2, x, bw), dir);
                label(gui, mc, x, bw, y + 70, "🚀 Ракеты в пути...", 0xFFE8F1FF);
            }
        } else if (isSabotage) {
            float p;
            boolean boom = false;
            if (fx.equals("done")) {
                float t = (now - ClientGameView.fxStartMs) / 1000f;
                float pStart = Math.min(1f, (ClientGameView.fxStartMs - ClientGameView.launchStartMs) / 18000f);
                p = pStart + (1 - pStart) * Math.min(1, t / 0.8f);
                if (t >= 0.8f) {
                    boom = true;
                    drawBoom(gui, dir == 1 ? x + bw - 20 : x + 20, cy, t - 0.8f);
                    label(gui, mc, x, bw, y + 70, "💥 Саботаж успешен!", 0xFFFF6B6B);
                    label(gui, mc, x, bw, y + 82, trim(ClientGameView.fxMsg), 0xFFE8F1FF);
                }
            } else {
                p = Math.min(1, (now - ClientGameView.launchStartMs) / 18000f);
            }
            if (!boom) {
                for (int i = 0; i < 5; i++) {
                    float pi = Math.max(0, p - i * 0.03f);
                    int rx2 = dir == 1 ? lerp(x + 20, x + bw - 20, pi) : lerp(x + bw - 20, x + 20, pi);
                    if (fx.equals("intercept")) {
                        float back = Math.min(1, (now - ClientGameView.fxStartMs) / 1500f);
                        rx2 = lerp(rx2, dir == 1 ? x + 20 : x + bw - 20, back);
                    }
                    int ry = cy + (i % 2) * 4;
                    gui.fill(rx2 - 1, ry - 3, rx2 + 1, ry, 0xFFDDDDDD);
                    gui.fill(rx2 - 1, ry, rx2 + 1, ry + 3, 0xFF888888);
                }
                if (fx.equals("intercept")) {
                    label(gui, mc, x, bw, y + 70, "🏃 Саботажники отступили: действие отменено!", 0xFF7CFC7C);
                } else if (!fx.equals("done")) {
                    label(gui, mc, x, bw, y + 70, "🏃 Саботажники бегут...", 0xFFE8F1FF);
                }
            }
        } else {
            int pbw = 200;
            int pbx = x + bw / 2 - pbw / 2;
            int pby = y + 84;
            gui.renderOutline(pbx, pby, pbw, 8, 0xFF5A6B8C);
            float frac = Math.max(0, Math.min(1, ClientGameView.secondsLeft / 20f));
            gui.fill(pbx + 1, pby + 1, pbx + 1 + (int) ((pbw - 2) * frac), pby + 7, 0xFF7CFC7C);

            int ix = x + bw / 2;
            int iy = y + 44;
            boolean falling = fx.equals("intercept");
            if (falling) {
                float t = (now - ClientGameView.fxStartMs) / 1000f;
                iy = y + 44 + (int) (t * t * 300);
            }
            switch (sub) {
                case "repair": drawHammer(gui, ix, iy, (now - ClientGameView.launchStartMs) / 1000f); break;
                case "defense": drawShieldIcon(gui, ix, iy); break;
                case "recon": drawBinoculars(gui, ix, iy); break;
                case "camouflage": drawTarp(gui, ix, iy, (now - ClientGameView.launchStartMs) / 1000f); break;
                default: break;
            }

            String s;
            int col = 0xFFE8F1FF;
            if (falling) { s = "Действие отменено!"; col = 0xFF7CFC7C; }
            else if (fx.equals("done")) { s = "Готово!"; col = 0xFF7CFC7C; }
            else switch (sub) {
                    case "repair": s = "🔧 Чинимся..."; break;
                    case "defense": s = "🛡 Ставим защиту..."; break;
                    case "recon": s = "🔭 Разведуем..."; break;
                    case "camouflage": s = "🌀 Маскируем..."; break;
                    default: s = "..."; break;
                }
            label(gui, mc, x, bw, y + 70, s, col);
            if (fx.equals("done")) label(gui, mc, x, bw, y + 82, trim(ClientGameView.fxMsg), 0xFFE8F1FF);
        }

        if (orderActive && ClientGameView.myReactionTurn) {
            int pro = countHand("pro");
            int cancel = countHand("cancel");
            int bbx = x + bw / 2 - 140;
            int bby = y + bh - 24;
            button(gui, mc, bbx, bby, 60, 18, "Пас", () -> ModNetwork.sendAction("react pass"));
            if (isAttack && pro > 0) button(gui, mc, bbx + 70, bby, 90, 18, "ПРО (" + pro + ")", () -> sendReaction("pro"));
            if (!isAttack && cancel > 0) button(gui, mc, bbx + 170, bby, 110, 18, "Отмена (" + cancel + ")", () -> sendReaction("cancel"));
        }
    }

    private static String trim(String s) { return s.length() <= 72 ? s : s.substring(0, 71) + "…"; }

    private static void label(GuiGraphics gui, Minecraft mc, int x, int bw, int y, String s, int col) {
        gui.drawString(mc.font, s, x + bw / 2 - mc.font.width(s) / 2, y, col);
    }

    private static String orderLabel(String kind, String sub) {
        if (kind.equals("attack")) return "АТАКА";
        switch (sub) {
            case "defense": return "ЗАЩИТА";
            case "repair": return "РЕМОНТ";
            case "recon": return "РАЗВЕДКА";
            case "camouflage": return "МАСКИРОВКА";
            case "sabotage": return "САБОТАЖ";
            default: return "ДЕЙСТВИЕ";
        }
    }

    private static int countHand(String sub) {
        int n = 0;
        for (ClientboundGameViewPacket.HandEntry e : ClientGameView.hand) {
            if (e.type.equals("REACTION") && e.sub.equals(sub)) n++;
        }
        return n;
    }

    private static void sendReaction(String sub) {
        for (int i = 0; i < ClientGameView.hand.size(); i++) {
            ClientboundGameViewPacket.HandEntry e = ClientGameView.hand.get(i);
            if (e.type.equals("REACTION") && e.sub.equals(sub)) {
                ModNetwork.sendAction("react " + (i + 1));
                return;
            }
        }
    }

    private static void button(GuiGraphics gui, Minecraft mc, int x, int y, int w, int h, String label, Runnable onClick) {
        gui.fill(x, y, x + w, y + h, 0xFF1B3A63);
        gui.renderOutline(x, y, w, h, 0xFF5A6B8C);
        gui.drawString(mc.font, label, x + w / 2 - mc.font.width(label) / 2, y + 5, 0xFFE8F1FF);
        Btn b = new Btn();
        b.x = x; b.y = y; b.w = w; b.h = h; b.onClick = onClick;
        buttons.add(b);
    }

    private static int lerp(int a, int b, float p) { return (int) (a + (b - a) * p); }

    private static int arcYIn(int cy, int xx, int x, int bw) {
        float u = (float) (xx - (x + 20)) / (bw - 40);
        u = Math.max(0, Math.min(1, u));
        return cy - (int) (Math.sin(Math.PI * u) * 22);
    }

    private static void drawRocket(GuiGraphics gui, int x, int y, int dir) {
        gui.fill(x - 4, y - 1, x + 4, y + 2, 0xFFDDDDDD);
        if (dir == 1) {
            gui.fill(x + 4, y - 1, x + 7, y + 1, 0xFFAA4444);
            gui.fill(x - 7, y, x - 4, y + 1, 0xFFFFAA33);
        } else {
            gui.fill(x - 7, y - 1, x - 4, y + 1, 0xFFAA4444);
            gui.fill(x + 4, y, x + 7, y + 1, 0xFFFFAA33);
        }
    }

    private static void drawBoom(GuiGraphics gui, int x, int y, float t) {
        if (t < 0) t = 0;
        t = Math.min(t, 1.2f);
        int r = 4 + (int) (t * 10);
        int col = t < 0.5f ? 0xFFFFDD55 : 0xFFAA5522;
        gui.fill(x - r, y - r / 2, x + r, y + r / 2, col);
        gui.fill(x - r / 2, y - r, x + r / 2, y + r, col);
    }

    private static void drawHammer(GuiGraphics gui, int x, int y, float t) {
        int swing = ((int) (t * 6)) % 2;
        gui.fill(x - 1, y - 2, x + 1, y + 6, 0xFF8A5A1A);
        if (swing == 0) gui.fill(x - 4, y - 5, x + 4, y - 2, 0xFF9FB4D8);
        else gui.fill(x - 2, y - 6, x + 6, y - 3, 0xFF9FB4D8);
    }

    private static void drawShieldIcon(GuiGraphics gui, int x, int y) {
        gui.fill(x - 4, y - 5, x + 4, y + 2, 0xFF9FB4D8);
        gui.fill(x - 2, y + 2, x + 2, y + 5, 0xFF9FB4D8);
    }

    private static void drawBinoculars(GuiGraphics gui, int x, int y) {
        gui.fill(x - 5, y - 3, x - 1, y + 3, 0xFF333333);
        gui.fill(x + 1, y - 3, x + 5, y + 3, 0xFF333333);
        gui.fill(x - 4, y - 2, x - 2, y, 0xFF7CFCFC);
        gui.fill(x + 2, y - 2, x + 4, y, 0xFF7CFCFC);
    }

    private static void drawTarp(GuiGraphics gui, int x, int y, float t) {
        int shift = ((int) (t * 8)) % 2;
        gui.fill(x - 7, y - 3 + shift, x + 7, y + 3 + shift, 0xFF2F6B2F);
        gui.fill(x - 7, y - 1 + shift, x + 7, y + 1 + shift, 0xFF225522);
    }
}