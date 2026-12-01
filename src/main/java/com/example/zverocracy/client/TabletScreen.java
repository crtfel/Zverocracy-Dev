package com.example.zverocracy.client;

import com.example.zverocracy.game.Factions;
import com.example.zverocracy.network.ClientboundGameViewPacket;
import com.example.zverocracy.network.ModNetwork;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;


import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.io.DataInputStream;

public class TabletScreen extends Screen {

    private enum Page { MENU, DECK, BASE, MAP, HELP }

    private static class Row {
        final int x, y, w, h;
        final Runnable onClick;
        Row(int x, int y, int w, int h, Runnable onClick) { this.x = x; this.y = y; this.w = w; this.h = h; this.onClick = onClick; }
    }

    private static final int FRAME = 0xFF14171E;
    private static final int BEZEL = 0xFF232833;
    private static final int SCREEN_C = 0xFF0D2440;
    private static final int BORDER = 0xFF5A6B8C;
    private static final int TEXT = 0xFFE8F1FF;
    private static final int DIM = 0xFF9FB4D8;
    private static final int GREEN = 0xFF7CFC7C;
    private static final int YELLOW = 0xFFFFD75E;
    private static final int RED = 0xFFFF6B6B;
    private static final int BTN = 0xFF1B3A63;
    private static final int BTN_HOV = 0xFF27508A;
    private static final int HIDDEN_C = 0xFF556070;
    private static final int ALIVE_C = 0xFF2F8F4F;
    private static final int DEST_C = 0xFF8F2F2F;

    private static final int[][] V = {
            {0, 0}, {2, 0}, {4, 0}, {6, 0},
            {1, 1}, {3, 1}, {5, 1},
            {2, 2}, {4, 2},
            {3, 3}
    };

    private static final String[] OBJ_SHORT = {"", "ШТ", "ВБ", "РЭМ", "РУ", "БС"};
    private static final int[] OBJ_COLOR = {0, 0xFF7A2222, 0xFF226622, 0xFF6B4A1F, 0xFF224466, 0xFF4A2266};

    private final List<Row> rows = new ArrayList<>();
    private Page page = Page.MENU;
    private int px, py, pw, ph;
    private int stripX, stripCW = 56, stripCH = 76;
    private int selectedHand = -1;
    private int selectedOp = -1;
    private int selectedOpp = -1;
    private String targetName = null;
    private String targetRef = null;
    private String camoOwner = null;
    private final List<Integer> camoSlots = new ArrayList<>();
    private int dropOp = -1;
    private int dragFrom = -1;
    private boolean dragMoved;
    private double dragX, dragY;
    private String tooltip = null;
    private String hintMsg = null;
    private String ttKey = null;
    private int ttCur, ttMax;
    private boolean ttDestroyed;

    private int ownVX, ownVY, ownVK = 44, ownVS = 18;
    private int oppVX, oppVY, oppVK = 40, oppVS = 15;

    private final List<Integer> reconSel = new ArrayList<>();
    private final List<Integer> camoHide = new ArrayList<>();
    private final Map<Integer, Integer> camoTokens = new HashMap<>();
    private int camoDragFrom = -1;
    private boolean camoDragMoved;
    private int camoVX, camoVY;
    private final int camoVK = 44, camoVS = 18;

    private final int[] placeAssign = new int[10];
    private int placeDragObj = 0;
    private boolean placeDragActive = false;
    private double pdX, pdY;
    private int vOx, vOy, vK = 40, vS = 15;
    private int poolX0, poolY;
    private static final Map<ResourceLocation, int[]> TEX_SIZE = new HashMap<>();

    private static int[] texSize(Minecraft mc, ResourceLocation res) {
        return TEX_SIZE.computeIfAbsent(res, r -> {
            try (var is = mc.getResourceManager().getResource(r).get().open()) {
                DataInputStream dis = new DataInputStream(is);
                dis.skipBytes(16);
                int w = dis.readInt();
                int h = dis.readInt();
                return new int[]{w, h};
            } catch (Exception e) {
                return new int[]{2000, 1100};
            }
        });
    }

    private static void drawEmblem(GuiGraphics gui, Minecraft mc, ResourceLocation res, int x, int y, int size) {
        int[] s = texSize(mc, res);
        int side = Math.min(s[0], s[1]);
        int u = (s[0] - side) / 2;
        int v = (s[1] - side) / 2;
        gui.blit(res, x, y, size, size, u, v, side, side, s[0], s[1]);
    }
    private static boolean hasTexture(Minecraft mc, ResourceLocation res) {
        try { return mc.getResourceManager().getResource(res).isPresent(); } catch (Exception e) { return false; }
    }

    private static void drawCover(GuiGraphics gui, Minecraft mc, ResourceLocation res, int x, int y, int w, int h) {
        int[] s = texSize(mc, res);
        float ratio = (float) w / h;
        int srcH = s[1];
        int srcW = Math.round(srcH * ratio);
        if (srcW > s[0]) { srcW = s[0]; srcH = Math.round((float) srcW / ratio); }
        int u = (s[0] - srcW) / 2;
        int v = (s[1] - srcH) / 2;
        gui.blit(res, x, y, w, h, u, v, srcW, srcH, s[0], s[1]);
    }

    private static ResourceLocation cardTexture(ClientboundGameViewPacket.HandEntry e) {
        String key;
        switch (e.type) {
            case "ATTACK":
                key = e.color.equals("NUCLEAR") ? "attack_nuke" : "attack_" + e.color.toLowerCase();
                break;
            case "ACTION":
                key = "action_" + e.sub;
                break;
            case "REACTION":
                key = "reaction_" + e.sub;
                break;
            default:
                key = "operation_frame";
                break;
        }
        return new ResourceLocation("zverocracy", "textures/gui/cards/" + key + ".png");
    }

    // операции: попапы и режимы
    private int pickMode = 0; // 0 нет, 1 активация горностая, 2 смена стэша, 3 сброс нереста
    private int pickArg = 0;
    private int pickSel = -1;
    private int dropPending = 0;
    private int useOpIndex = 0;
    private boolean useOpSelfBase = false;
    private boolean useOpPlayer = false;
    private boolean stashBaseMode = false;
    private boolean stashMapMode = false;
    private int stashOpIndex = 0;
    private final List<String> pickOwners = new ArrayList<>();
    private final List<Integer> pickOpIdx = new ArrayList<>();
    private final List<String> pickLabels = new ArrayList<>();

    public TabletScreen() { super(Component.literal("Планшет командующего")); UiStyle.load(); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (ReactionHud.onMouse(button, mx, my)) return true;
        boolean confirming = ReactionHud.confirmCmd != null;
        if (!confirming && ClientGameView.inGame && ClientGameView.phase.equals("placement") && !ClientGameView.myPlaced) {
            int o = poolAt(mx, my);
            if (o >= 1) {
                for (int j = 0; j < 10; j++) if (placeAssign[j] == o) placeAssign[j] = 0;
                placeDragObj = o; placeDragActive = true; pdX = mx; pdY = my;
                return true;
            }
            int d = diamondAt(mx, my);
            if (d >= 0) {
                int a = placeAssign[d];
                if (a > 0) { placeAssign[d] = 0; placeDragObj = a; placeDragActive = true; pdX = mx; pdY = my; }
                return true;
            }
        }
        if (!confirming && camoEditActive()) {
            Integer d = camoDiamondAt(mx, my);
            if (d != null) {
                List<Integer> H = hiddenUnion();
                if (H.contains(d)) { camoDragFrom = d; camoDragMoved = false; pdX = mx; pdY = my; }
                else {
                    String l = camoTargetLines().get(d);
                    if (!l.contains("УНИЧТОЖЕНО") && !l.contains("скрыта")) {
                        if (camoHide.contains(d)) camoHide.remove((Integer) d);
                        else if (camoHide.size() < ClientGameView.camoCount) camoHide.add(d);
                    }
                }
                return true;
            }
        }
        boolean canDragHand = !confirming && ClientGameView.inGame && ClientGameView.phase.equals("play")
                && !reconPickActive() && !camoEditActive() && pickMode == 0
                && (page == Page.BASE || (page == Page.MAP && selectedOpp >= 0));
        if (canDragHand) {
            int hi = handStripAt(mx, my);
            if (hi >= 0) { dragFrom = hi; dragMoved = false; dragX = mx; dragY = my; return true; }
        }
        for (int i = rows.size() - 1; i >= 0; i--) {
            Row r = rows.get(i);
            if (mx >= r.x && mx <= r.x + r.w && my >= r.y && my <= r.y + r.h) { r.onClick.run(); return true; }
        }
        return confirming ? true : super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (placeDragActive) { pdX = mx; pdY = my; return true; }
        if (camoDragFrom >= 0) { camoDragMoved = true; pdX = mx; pdY = my; return true; }
        if (dragFrom >= 0) { dragMoved = true; dragX = mx; dragY = my; return true; }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (placeDragActive) {
            int d = diamondAt(mx, my);
            if (d >= 0) placeAssign[d] = placeDragObj;
            placeDragActive = false; placeDragObj = 0;
            return true;
        }
        if (camoDragFrom >= 0) {
            if (camoDragMoved) {
                Integer t = camoDiamondAt(mx, my);
                List<Integer> H = hiddenUnion();
                if (t != null && H.contains(t) && t != camoDragFrom) {
                    int a = camoTokens.getOrDefault(camoDragFrom, camoDragFrom);
                    int b = camoTokens.getOrDefault(t, t);
                    camoTokens.put(camoDragFrom, b);
                    camoTokens.put(t, a);
                }
            }
            camoDragFrom = -1; camoDragMoved = false;
            return true;
        }
        if (dragFrom >= 0) {
            if (dragMoved) {
                if (page == Page.BASE) { Integer slot = ownDiamondAt(mx, my); if (slot != null) dropOnSlot(slot); }
                else if (page == Page.MAP && selectedOpp >= 0) { Integer slot = oppDiamondAt(mx, my); if (slot != null) dropOnOpp(slot); }
            } else onHandClick(dragFrom);
            dragFrom = -1; dragMoved = false;
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    private boolean reconPickActive() {
        return ClientGameView.inGame && ClientGameView.reconPending && ClientGameView.reconActorName.equals(ClientGameView.myName);
    }

    private boolean camoEditActive() {
        return ClientGameView.inGame && ClientGameView.camoPending && ClientGameView.camoActorName.equals(ClientGameView.myName);
    }

    private List<String> reconTargetLines() {
        if (ClientGameView.reconTargetName.equals(ClientGameView.myName)) return ClientGameView.ownTerr;
        for (ClientboundGameViewPacket.OppView o : ClientGameView.opponents) if (o.name.equals(ClientGameView.reconTargetName)) return o.terr;
        return List.of();
    }

    private List<String> camoTargetLines() {
        if (ClientGameView.camoTargetName.equals(ClientGameView.myName)) return ClientGameView.ownTerr;
        for (ClientboundGameViewPacket.OppView o : ClientGameView.opponents) if (o.name.equals(ClientGameView.camoTargetName)) return o.terr;
        return List.of();
    }

    private List<Integer> hiddenUnion() {
        List<String> lines = camoTargetLines();
        List<Integer> H = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String l = lines.get(i);
            if (l.contains("скрыта") || camoHide.contains(i)) H.add(i);
        }
        Collections.sort(H);
        return H;
    }

    private Integer camoDiamondAt(double mx, double my) {
        for (int i = 0; i < 10; i++) {
            int cx = camoVX + V[i][0] * camoVK;
            int cy = camoVY + V[i][1] * camoVK;
            if (Math.abs(mx - cx) + Math.abs(my - cy) <= camoVS) return i;
        }
        return null;
    }

    private void confirmCamo() {
        List<Integer> H = hiddenUnion();
        StringBuilder cmd = new StringBuilder("camoedit");
        boolean any = false;
        if (!camoHide.isEmpty()) {
            any = true;
            cmd.append(" hide ");
            for (int i = 0; i < camoHide.size(); i++) { if (i > 0) cmd.append(","); cmd.append(camoHide.get(i) + 1); }
        }
        boolean changed = false;
        for (int s : H) if (camoTokens.getOrDefault(s, s) != s) changed = true;
        if (changed) {
            any = true;
            cmd.append(" perm ");
            boolean first = true;
            for (int s : H) { if (!first) cmd.append(","); cmd.append(H.indexOf(camoTokens.get(s)) + 1); first = false; }
        }
        if (any) ModNetwork.sendAction(cmd.toString());
        camoHide.clear(); camoTokens.clear();
    }

    private void randomCamo() {
        StringBuilder cmd = new StringBuilder("camoedit");
        if (!camoHide.isEmpty()) {
            cmd.append(" hide ");
            for (int i = 0; i < camoHide.size(); i++) { if (i > 0) cmd.append(","); cmd.append(camoHide.get(i) + 1); }
        }
        cmd.append(" random");
        ModNetwork.sendAction(cmd.toString());
        camoHide.clear(); camoTokens.clear();
    }

    private void confirmRecon() {
        if (reconSel.isEmpty()) return;
        StringBuilder cmd = new StringBuilder("reconpick ");
        for (int i = 0; i < reconSel.size(); i++) { if (i > 0) cmd.append(","); cmd.append(reconSel.get(i) + 1); }
        ModNetwork.sendAction(cmd.toString());
        reconSel.clear();
    }

    private int diamondAt(double mx, double my) {
        for (int i = 0; i < 10; i++) {
            int cx = vOx + V[i][0] * vK;
            int cy = vOy + V[i][1] * vK;
            if (Math.abs(mx - cx) + Math.abs(my - cy) <= vS) return i;
        }
        return -1;
    }

    private Integer ownDiamondAt(double mx, double my) {
        for (int i = 0; i < 10; i++) {
            int cx = ownVX + V[i][0] * ownVK;
            int cy = ownVY + V[i][1] * ownVK;
            if (Math.abs(mx - cx) + Math.abs(my - cy) <= ownVS) return i;
        }
        return null;
    }

    private Integer oppDiamondAt(double mx, double my) {
        for (int i = 0; i < 10; i++) {
            int cx = oppVX + V[i][0] * oppVK;
            int cy = oppVY + V[i][1] * oppVK;
            if (Math.abs(mx - cx) + Math.abs(my - cy) <= oppVS) return i;
        }
        return null;
    }

    private int poolAt(double mx, double my) {
        for (int o = 1; o <= 5; o++) {
            int cx = poolX0 + (o - 1) * 70;
            if (Math.abs(mx - cx) + Math.abs(my - poolY) <= vS) return o;
        }
        return 0;
    }

    private int handStripAt(double mx, double my) {
        int hy = py + ph - 24 - stripCH - 8;
        if (my < hy || my > hy + stripCH) return -1;
        for (int i = 0; i < ClientGameView.hand.size(); i++) {
            int hx = stripX + i * (stripCW + 6);
            if (mx >= hx && mx <= hx + stripCW) return i;
        }
        return -1;
    }

    private void dropOnSlot(int slot) {
        ClientboundGameViewPacket.HandEntry e = sel2(dragFrom);
        if (e == null) return;
        int n = dragFrom + 1;
        String cmd = null;
        if (e.sub.equals("defense")) cmd = "defend " + n + " " + ClientGameView.myName + " t" + (slot + 1);
        else if (e.sub.equals("repair")) cmd = "repair " + n + " " + ClientGameView.myName + " t" + (slot + 1);
        else if (e.sub.equals("camouflage")) cmd = "camouflage " + n + " " + ClientGameView.myName + " " + (slot + 1);
        if (cmd != null) { ReactionHud.askConfirm(cmd, "Отдать приказ: " + e.name + "?"); clearSelection(); }
    }

    private void dropOnOpp(int slot) {
        ClientboundGameViewPacket.HandEntry e = sel2(dragFrom);
        if (e == null || selectedOpp < 0 || selectedOpp >= ClientGameView.opponents.size()) return;
        String name = ClientGameView.opponents.get(selectedOpp).name;
        int n = dragFrom + 1;
        String cmd = null;
        if (e.type.equals("ATTACK")) cmd = "attack " + n + " " + name + " t" + (slot + 1);
        else if (e.sub.equals("sabotage")) cmd = "sabotage " + n + " " + name + " t" + (slot + 1);
        else if (e.sub.equals("defense")) cmd = "defend " + n + " " + name + " t" + (slot + 1);
        else if (e.sub.equals("repair")) cmd = "repair " + n + " " + name + " t" + (slot + 1);
        else if (e.sub.equals("camouflage")) cmd = "camouflage " + n + " " + name + " " + (slot + 1);
        else if (e.sub.equals("recon")) cmd = "recon " + n + " " + name;
        if (cmd != null) { ReactionHud.askConfirm(cmd, "Отдать приказ: " + e.name + " по " + name + "?"); clearSelection(); }
    }

    private void clearSelection() {
        selectedHand = -1; selectedOp = -1; targetName = null; targetRef = null;
        camoOwner = null; camoSlots.clear(); dropOp = -1;
        pickMode = 0; pickSel = -1; dropPending = 0; useOpIndex = 0;
        stashBaseMode = false; stashMapMode = false; hintMsg = null;
        useOpSelfBase = false; useOpPlayer = false;
    }

    private void setPage(Page p) { page = p; clearSelection(); dragFrom = -1; selectedOpp = -1; }
    private ClientboundGameViewPacket.HandEntry sel() { return (selectedHand < 0 || selectedHand >= ClientGameView.hand.size()) ? null : ClientGameView.hand.get(selectedHand); }
    private ClientboundGameViewPacket.HandEntry sel2(int i) { return (i < 0 || i >= ClientGameView.hand.size()) ? null : ClientGameView.hand.get(i); }
    private static boolean isJunkyard(ClientboundGameViewPacket.HandEntry e) { return e != null && e.type.equals("OPERATION") && e.name.contains("Свалка"); }

    private void onHandClick(int i) {
        if (i >= ClientGameView.hand.size()) return;
        ClientboundGameViewPacket.HandEntry e = ClientGameView.hand.get(i);
        if (ClientGameView.myReactionTurn) { if (e.type.equals("REACTION")) ModNetwork.sendAction("react " + (i + 1)); return; }
        selectedHand = (selectedHand == i) ? -1 : i;
        selectedOp = -1; targetName = null; targetRef = null; camoOwner = null; camoSlots.clear(); dropOp = -1;
    }

    private void onOwnTerr(int idx) {
        if (stashBaseMode) {
            ReactionHud.askConfirm("op stashed " + stashOpIndex + " " + ClientGameView.myName + " t" + (idx + 1),
                    "Применить карту из стэша на свой слот?");
            stashBaseMode = false;
            return;
        }
        ClientboundGameViewPacket.HandEntry e = sel();
        if (e == null) return;
        if (e.sub.equals("camouflage")) { toggleCamo(ClientGameView.myName, idx); return; }
        targetName = ClientGameView.myName; targetRef = "t" + (idx + 1);
        if (useOpSelfBase) {
            ReactionHud.askConfirm("op use " + useOpIndex + " " + ClientGameView.myName + " t" + (idx + 1),
                    "Применить операцию на свою базу?");
            useOpSelfBase = false; useOpIndex = 0;
            return;
        }
    }

    private void onOwnOp(int idx) {
        ClientboundGameViewPacket.HandEntry e = sel();
        if (e != null && e.type.equals("OPERATION") && !isJunkyard(e) && ClientGameView.ownOps.size() >= 2) { dropOp = idx + 1; return; }
        selectedOp = (selectedOp == idx + 1) ? -1 : idx + 1;
    }

    private void onOppHeader(String name) { targetName = name; targetRef = null; }

    private void onOppTerr(String name, int idx) {
        if (stashMapMode) {
            ReactionHud.askConfirm("op stashed " + stashOpIndex + " " + name + " t" + (idx + 1),
                    "Применить карту из стэша по " + name + "?");
            stashMapMode = false;
            return;
        }
        if (useOpIndex > 0) {
            ReactionHud.askConfirm("op use " + useOpIndex + " " + name + " t" + (idx + 1), "Применить операцию по " + name + "?");
            useOpIndex = 0;
            return;
        }
        ClientboundGameViewPacket.HandEntry e = sel();
        if (e == null) return;
        if (e.sub.equals("camouflage")) { toggleCamo(name, idx); return; }
        targetName = name; targetRef = "t" + (idx + 1);
    }

    private void onOppOp(String name, int idx) {
        if (useOpIndex > 0) {
            ReactionHud.askConfirm("op use " + useOpIndex + " " + name + " o" + (idx + 1), "Применить операцию по " + name + "?");
            useOpIndex = 0;
            return;
        }
        ClientboundGameViewPacket.HandEntry e = sel();
        if (e == null) return;
        if (e.sub.equals("camouflage")) { toggleCamo(name, idx); return; }
        targetName = name; targetRef = "o" + (idx + 1);
    }

    private void toggleCamo(String owner, int slot) {
        ClientboundGameViewPacket.HandEntry e = sel();
        int max = e == null ? 1 : Math.max(1, e.value);
        if (camoOwner == null || !camoOwner.equals(owner)) { camoOwner = owner; camoSlots.clear(); }
        if (camoSlots.contains(slot)) camoSlots.remove((Integer) slot);
        else if (camoSlots.size() < max) camoSlots.add(slot);
    }

    private void doDispose() { if (selectedHand >= 0) { ModNetwork.sendAction("dispose " + (selectedHand + 1)); clearSelection(); } }

    private void useSelectedOp() {
        if (selectedOp < 1) return;
        StringBuilder cmd = new StringBuilder("op use " + selectedOp);
        if (selectedHand >= 0) cmd.append(" hand ").append(selectedHand + 1);
        else if (targetName != null) { cmd.append(" ").append(targetName); if (targetRef != null) cmd.append(" ").append(targetRef); }
        ModNetwork.sendAction(cmd.toString());
        clearSelection();
    }

    private void tryPlay() {
        ClientboundGameViewPacket.HandEntry e = sel();
        if (e == null) return;
        int n = selectedHand + 1;
        String cmd = null;
        if (e.type.equals("ATTACK")) {
            if (targetName != null && targetRef != null) cmd = "attack " + n + " " + targetName + " " + targetRef;
        } else if (e.type.equals("OPERATION")) {
            if (isJunkyard(e)) { if (targetName != null) cmd = "op pass " + n + " " + targetName; }
            else { cmd = "op initiate " + n; if (ClientGameView.ownOps.size() >= 2 && dropOp >= 1) cmd += " " + dropOp; }
        } else if (e.type.equals("ACTION")) {
            switch (e.sub) {
                case "defense": if (targetName != null && targetRef != null) cmd = "defend " + n + " " + targetName + " " + targetRef; break;
                case "repair": if (targetName != null && targetRef != null) cmd = "repair " + n + " " + targetName + " " + targetRef; break;
                case "sabotage": if (targetName != null && targetRef != null) cmd = "sabotage " + n + " " + targetName + " " + targetRef; break;
                case "recon": if (targetName != null) cmd = "recon " + n + " " + targetName; break;
                case "camouflage":
                    if (camoOwner != null && !camoSlots.isEmpty()) {
                        StringBuilder sb = new StringBuilder();
                        List<Integer> sorted = new ArrayList<>(camoSlots);
                        sorted.sort(Integer::compareTo);
                        for (int s : sorted) { if (sb.length() > 0) sb.append(","); sb.append(s + 1); }
                        cmd = "camouflage " + n + " " + camoOwner + " " + sb;
                    }
                    break;
                default: break;
            }
        }
        if (cmd != null) { ReactionHud.askConfirm(cmd, "Отдать приказ: " + e.name + "?"); clearSelection(); }
    }

    // ================= ОПЕРАЦИИ (страница) =================

    private String reqFor(ClientboundGameViewPacket.HandEntry e) {
        if (e.name.contains("горностай") || e.name.contains("Крысиный")) return "нужен: Штаб";
        if (e.name.contains("Свалка") || e.name.contains("Капкан")) return "нужна: Военная база";
        if (e.name.contains("Провокатор") || e.name.contains("Нерест")) return "нужен: Центр РЭМ";
        if (e.name.contains("Тропы") || e.name.contains("Пересмешник")) return "нужно: Разведуправление";
        if (e.name.contains("Феникс") || e.name.contains("лапа")) return "нужна: База снабжения";
        return "";
    }

    private void onOperHandClick(int hs, ClientboundGameViewPacket.HandEntry e) {
        if (isJunkyard(e)) { hintMsg = "Свалка передаётся со страницы Карта (цель — игрок)."; return; }
        if (e.name.contains("горностай")) {
            if (ClientGameView.ownOps.size() >= 2) { hintMsg = "Сначала освободи слот операции."; return; }
            pickMode = 1; pickArg = hs; pickSel = -1;
            return;
        }
        if (ClientGameView.ownOps.size() >= 2) { dropPending = hs; return; }
        ReactionHud.askConfirm("op initiate " + hs, "Инициировать " + e.name + "?");
    }

    private void confirmPick() {
        if (pickSel < 1) { pickMode = 0; return; }
        if (pickMode == 1) {
            ModNetwork.sendAction("op initiate " + pickArg);
            ModNetwork.sendAction("op use " + (ClientGameView.ownOps.size() + 1) + " hand " + pickSel);
        } else if (pickMode == 2 || pickMode == 3) {
            ModNetwork.sendAction("op use " + pickArg + " hand " + pickSel);
        } else if (pickMode == 4) {
            int i = pickSel - 1;
            if (i < pickOwners.size()) {
                ModNetwork.sendAction("op use " + pickArg + " " + pickOwners.get(i) + " o" + pickOpIdx.get(i));
            }
        }
        pickMode = 0; pickSel = -1;
    }

    private void drawPickPopup(GuiGraphics gui, int mouseX, int mouseY) {
        gui.fill(px, py, px + pw, py + ph, 0xCC0A1420);
        int bw = 320, bh = 220;
        int x = px + pw / 2 - bw / 2, y = py + ph / 2 - bh / 2;
        gui.fill(x, y, x + bw, y + bh, 0xFF101828);
        gui.renderOutline(x, y, bw, bh, 0xFF5A6B8C);
        gui.drawString(font, pickMode == 4 ? "Выбери операцию для копирования:" : "Выбери карту руки:", x + 10, y + 8, TEXT);
        int yy = y + 24;
        if (pickMode == 4) {
            for (int i = 0; i < pickLabels.size(); i++) {
                final int sel = i + 1;
                drawRow(gui, fit(sel + ") " + pickLabels.get(i), 280), x + 10, yy, pickSel == sel ? YELLOW : DIM, pickSel == sel, () -> { pickSel = sel; });
                yy += 11;
                if (yy > y + bh - 32) break;
            }
        } else {
            for (int i = 0; i < ClientGameView.hand.size(); i++) {
                ClientboundGameViewPacket.HandEntry e = ClientGameView.hand.get(i);
                final int hs = i + 1;
                drawRow(gui, fit((i + 1) + ") " + e.name, 280), x + 10, yy, pickSel == hs ? YELLOW : DIM, pickSel == hs, () -> { pickSel = hs; });
                yy += 11;
                if (yy > y + bh - 32) break;
            }
        }
        button(gui, x + 10, y + bh - 26, 100, 18, "Подтвердить", this::confirmPick, mouseX, mouseY);
        button(gui, x + bw - 110, y + bh - 26, 100, 18, "Отмена", () -> { pickMode = 0; pickSel = -1; }, mouseX, mouseY);
    }

    private void renderOper(GuiGraphics gui, int mouseX, int mouseY) {
        button(gui, px + 8, py + 6, 20, 16, "<-", () -> setPage(Page.MENU), mouseX, mouseY);

        if (pickMode > 0) { drawPickPopup(gui, mouseX, mouseY); return; }

        int n = 0;
        for (int i = 0; i < ClientGameView.hand.size(); i++) {
            if (ClientGameView.hand.get(i).type.equals("OPERATION")) n++;
        }
        int cw = 56, ch = 76, gap = 8;
        int x0 = px + (pw - Math.max(1, n) * (cw + gap) + gap) / 2;
        int y0 = py + 48;
        int k = 0;
        for (int i = 0; i < ClientGameView.hand.size(); i++) {
            ClientboundGameViewPacket.HandEntry e = ClientGameView.hand.get(i);
            if (!e.type.equals("OPERATION")) continue;
            final int hs = i + 1;
            int x = x0 + k * (cw + gap);
            drawCardArt(gui, x, y0, cw, ch, e, false);
            rows.add(new Row(x, y0, cw, ch, () -> onOperHandClick(hs, e)));
            if (mouseX >= x && mouseX <= x + cw && mouseY >= y0 && mouseY <= y0 + ch) {
                tooltip = e.name + "\n" + reqFor(e) + "\n" + cardDesc(e);
            }
            k++;
        }

        int y = y0 + ch + 14;
        gui.drawString(font, "Активные:", px + 12, y, TEXT);
        y += 12;
        for (int i = 0; i < ClientGameView.ownOps.size(); i++) {
            final int oi = i + 1;
            String line = ClientGameView.ownOps.get(i);
            Runnable rowClick = dropPending > 0
                    ? () -> { ReactionHud.askConfirm("op initiate " + dropPending + " " + oi, "Инициировать, сбросив эту операцию?"); dropPending = 0; }
                    : null;
            drawRow(gui, fit(line, 190), px + 12, y, DIM, dropPending > 0, rowClick);
            int bx = px + 250;
            if (line.contains("горностай")) {
                button(gui, bx, y - 2, 66, 14, "Сменить", () -> { pickMode = 2; pickArg = oi; pickSel = -1; }, mouseX, mouseY);
                button(gui, bx + 70, y - 2, 46, 14, "База", () -> { stashBaseMode = true; stashMapMode = false; stashOpIndex = oi; setPage(Page.BASE); }, mouseX, mouseY);
                button(gui, bx + 120, y - 2, 46, 14, "Карта", () -> { stashMapMode = true; stashBaseMode = false; stashOpIndex = oi; setPage(Page.MAP); }, mouseX, mouseY);
            } else if (line.contains("Нерест")) {
                button(gui, bx, y - 2, 80, 14, "Добор", () -> { pickMode = 3; pickArg = oi; pickSel = -1; }, mouseX, mouseY);
            } else if (line.contains("Феникс")) {
                button(gui, bx, y - 2, 70, 14, "На себя", () -> { useOpSelfBase = true; useOpIndex = oi; setPage(Page.BASE); }, mouseX, mouseY);
                button(gui, bx + 74, y - 2, 70, 14, "На карте", () -> { useOpIndex = oi; setPage(Page.MAP); }, mouseX, mouseY);
            } else if (line.contains("Крысиный")) {
                button(gui, bx, y - 2, 90, 14, "Цель: игрок", () -> { useOpPlayer = true; useOpIndex = oi; setPage(Page.MAP); }, mouseX, mouseY);
            } else if (line.contains("Капкан")) {
                button(gui, bx, y - 2, 90, 14, "Цель: оп.", () -> { useOpIndex = oi; setPage(Page.MAP); }, mouseX, mouseY);
            } else if (line.contains("Пересмешник")) {
                button(gui, bx, y - 2, 90, 14, "Копировать", () -> openMockPick(oi), mouseX, mouseY);
            } else if (line.contains("Провокатор") || line.contains("Тропы") || line.contains("лапа")) {
                gui.drawString(font, "пассив", bx, y, DIM);
            }
            y += 16;
            if (y > py + ph - 130) break;
        }
        if (dropPending > 0) gui.drawString(font, "Выбери операцию для сброса (клик по строке)", px + 12, py + ph - 116, YELLOW);
        if (hintMsg != null) gui.drawString(font, fit(hintMsg, 300), px + 12, py + ph - 104, YELLOW);
    }

    private void openMockPick(int mockIdx) {
        pickOwners.clear(); pickOpIdx.clear(); pickLabels.clear();
        for (int oi = 0; oi < ClientGameView.ownOps.size(); oi++) {
            String l = ClientGameView.ownOps.get(oi);
            if (oi + 1 == mockIdx) continue;
            if (l.contains("Провокатор") || l.contains("Тропы") || l.contains("лапа") || l.contains("горностай") || l.contains("Пересмешник")) continue;
            pickOwners.add(ClientGameView.myName);
            pickOpIdx.add(oi + 1);
            pickLabels.add("я: " + l);
        }
        for (ClientboundGameViewPacket.OppView o : ClientGameView.opponents) {
            for (int oi = 0; oi < o.ops.size(); oi++) {
                String l = o.ops.get(oi);
                if (l.contains("Провокатор") || l.contains("Тропы") || l.contains("лапа") || l.contains("горностай") || l.contains("Пересмешник")) continue;
                pickOwners.add(o.name);
                pickOpIdx.add(oi + 1);
                pickLabels.add(o.name + ": " + l);
            }
        }
        pickMode = 4; pickArg = mockIdx; pickSel = -1;
    }

    // ================= ФРАКЦИИ =================

    private void renderFaction(GuiGraphics gui, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        int x0 = px - 6, y0 = py - 6;
        int x1 = px + pw + 6, y1 = py + ph + 6;
        int W = x1 - x0, H = y1 - y0;
        int n = Factions.COUNT;
        int w = W / n;
        for (int f = 1; f <= n; f++) {
            final int id = f;
            int x = x0 + (f - 1) * w;
            int ww = (f == n) ? (W - w * (n - 1)) : w;
            boolean hov = mouseX >= x && mouseX < x + ww && mouseY >= y0 && mouseY <= y1;
            gui.fill(x, y0, x + ww, y1, Factions.color(f));
            if (hov) gui.fill(x, y0, x + ww, y1, 0x2EFFFFFF);
            if (f > 1) gui.fill(x, y0, x + 1, y1, 0x66000000);
            ResourceLocation fr = new ResourceLocation("zverocracy", "textures/gui/factions/faction_" + Factions.textureKey(f) + ".png");
            int es = Math.min(ww - 20, 110);
            if (hasTexture(mc, fr)) drawEmblem(gui, mc, fr, x + ww / 2 - es / 2, y0 + H / 2 - es / 2 - 26, es);
            String nm = Factions.name(f);
            gui.drawString(font, nm, x + ww / 2 - font.width(nm) / 2, y0 + H / 2 + 40, 0xFFFFFFFF);
            String cnt = "игроков: " + ClientGameView.factionCounts[f];
            gui.drawString(font, cnt, x + ww / 2 - font.width(cnt) / 2, y1 - 16, 0xCCFFFFFF);
            rows.add(new Row(x, y0, ww, H, () -> ModNetwork.sendAction("faction " + id)));
        }
    }

    private void renderFactionWaiting(GuiGraphics gui) {
        String t = "ТВОЯ ФРАКЦИЯ: " + Factions.name(ClientGameView.myFaction);
        gui.drawString(font, t, px + pw / 2 - font.width(t) / 2, py + 60, TEXT);
        int y = py + 80;
        for (int f = 1; f <= 5; f++) {
            String line = Factions.name(f) + ": " + ClientGameView.factionCounts[f];
            gui.drawString(font, line, px + pw / 2 - font.width(line) / 2, y, f == ClientGameView.myFaction ? GREEN : DIM);
            y += 12;
        }
        String w = "Ждём, пока остальные выберут фракции...";
        gui.drawString(font, w, px + pw / 2 - font.width(w) / 2, y + 8, DIM);
    }

    // ================= РАЗМЕЩЕНИЕ =================

    private void randomPlacementLocal() {
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < 10; i++) all.add(i);
        Collections.shuffle(all);
        for (int i = 0; i < 10; i++) placeAssign[i] = 0;
        for (int o = 1; o <= 5; o++) placeAssign[all.get(o - 1)] = o;
    }

    private void clearPlacementLocal() {
        for (int i = 0; i < 10; i++) placeAssign[i] = 0;
        placeDragObj = 0; placeDragActive = false;
    }

    private void confirmPlacement() {
        int[] pos = new int[6];
        for (int i = 0; i < 6; i++) pos[i] = -1;
        for (int d = 0; d < 10; d++) if (placeAssign[d] > 0) pos[placeAssign[d]] = d;
        for (int o = 1; o <= 5; o++) if (pos[o] < 0) return;
        ModNetwork.sendAction("place " + (pos[1] + 1) + " " + (pos[2] + 1) + " " + (pos[3] + 1) + " " + (pos[4] + 1) + " " + (pos[5] + 1));
    }

    private void renderPlacement(GuiGraphics gui, int mouseX, int mouseY) {
        String t = "ФАЗА РАЗМЕЩЕНИЯ ТЕРРИТОРИЙ";
        gui.drawString(font, t, px + pw / 2 - font.width(t) / 2, py + 34, TEXT);
        gui.drawString(font, "Перетащи объект-ромб на слот. Сними со слота, чтобы убрать.", px + 12, py + 46, DIM);
        int gridW = 6 * vK + 2 * vS;
        vOx = px + (pw - gridW) / 2 + vS;
        vOy = py + 80;
        for (int i = 0; i < 10; i++) {
            int cx = vOx + V[i][0] * vK;
            int cy = vOy + V[i][1] * vK;
            int a = placeAssign[i];
            int fill = a > 0 ? OBJ_COLOR[a] : 0xFF22262E;
            boolean hov = Math.abs(mouseX - cx) + Math.abs(mouseY - cy) <= vS;
            drawDiamond(gui, cx, cy, vS, fill, hov ? YELLOW : BORDER);
            String label = a > 0 ? OBJ_SHORT[a] : String.valueOf(i + 1);
            int lc = a > 0 ? TEXT : DIM;
            gui.drawString(font, label, cx - font.width(label) / 2, cy - 4, lc);
        }
        poolY = vOy + 3 * vK + 34;
        poolX0 = px + pw / 2 - 2 * 70;
        for (int o = 1; o <= 5; o++) {
            int cx = poolX0 + (o - 1) * 70;
            boolean placed = false;
            for (int d = 0; d < 10; d++) if (placeAssign[d] == o) placed = true;
            int outline = placeDragObj == o && placeDragActive ? YELLOW : (placed ? GREEN : BORDER);
            drawDiamond(gui, cx, poolY, vS, OBJ_COLOR[o], outline);
            gui.drawString(font, OBJ_SHORT[o], cx - font.width(OBJ_SHORT[o]) / 2, poolY - 4, TEXT);
        }
        int by = py + ph - 22;
        int w1 = 110, w2 = 90, w3 = 120, g2 = 8;
        int tot2 = w1 + w2 + w3 + g2 * 2;
        int bx = px + (pw - tot2) / 2;
        button(gui, bx, by, w1, 16, "Рандом", this::randomPlacementLocal, mouseX, mouseY);
        button(gui, bx + w1 + g2, by, w2, 16, "Сброс", this::clearPlacementLocal, mouseX, mouseY);
        button(gui, bx + w1 + g2 + w2 + g2, by, w3, 16, "Подтвердить", this::confirmPlacement, mouseX, mouseY);
        if (placeDragActive && placeDragObj > 0) {
            drawDiamond(gui, (int) pdX, (int) pdY, vS, OBJ_COLOR[placeDragObj], YELLOW);
            String sh = OBJ_SHORT[placeDragObj];
            gui.drawString(font, sh, (int) pdX - font.width(sh) / 2, (int) pdY - 4, TEXT);
        }
    }

    // ================= РАЗВЕДКА =================

    private void renderReconPick(GuiGraphics gui, int mouseX, int mouseY) {
        String t = "Разведка против " + ClientGameView.reconTargetName + ": отметь " + ClientGameView.reconCount + " скрытых клеток";
        gui.drawString(font, t, px + pw / 2 - font.width(t) / 2, py + 40, TEXT);
        List<String> lines = reconTargetLines();
        int gridW = 6 * oppVK + 2 * oppVS;
        int gx = px + (pw - gridW) / 2 + oppVS;
        int gy = py + 80;
        for (int i = 0; i < 10 && i < lines.size(); i++) {
            final int idx = i;
            String line = lines.get(i);
            int cx = gx + V[i][0] * oppVK;
            int cy = gy + V[i][1] * oppVK;
            boolean hidden = line.contains("скрыта");
            boolean destroyed = line.contains("УНИЧТОЖЕНО");
            int fill = destroyed ? DEST_C : (hidden ? HIDDEN_C : ALIVE_C);
            boolean sel = reconSel.contains(i);
            boolean hov = hidden && Math.abs(mouseX - cx) + Math.abs(mouseY - cy) <= oppVS;
            drawDiamond(gui, cx, cy, oppVS, fill, sel ? YELLOW : (hov ? 0xFFAAAAAA : BORDER));
            if (hidden) {
                rows.add(new Row(cx - oppVS, cy - oppVS, oppVS * 2, oppVS * 2, () -> {
                    if (reconSel.contains(idx)) reconSel.remove((Integer) idx);
                    else if (reconSel.size() < ClientGameView.reconCount) reconSel.add(idx);
                }));
            }
        }
        int by = py + ph - 22;
        int w1 = 120, w2 = 90;
        int bx = px + pw / 2 - (w1 + w2 + 8) / 2;
        button(gui, bx, by, w1, 16, "Подтвердить", this::confirmRecon, mouseX, mouseY);
        button(gui, bx + w1 + 8, by, w2, 16, "Сброс", () -> reconSel.clear(), mouseX, mouseY);
        gui.drawString(font, "Выбрано: " + reconSel.size() + "/" + ClientGameView.reconCount + " | клик по ромбу — отметить", px + 12, py + ph - 40, YELLOW);
    }

    // ================= МАСКИРОВКА =================

    private void renderCamoEdit(GuiGraphics gui, int mouseX, int mouseY) {
        String t = "МАСКИРОВКА к " + ClientGameView.camoTargetName + ": скрой до " + ClientGameView.camoCount + " и перемешай";
        gui.drawString(font, t, px + 12, py + 40, TEXT);
        List<String> lines = camoTargetLines();
        List<Integer> H = hiddenUnion();
        for (int s : H) camoTokens.putIfAbsent(s, s);
        camoTokens.keySet().removeIf(s -> !H.contains(s));
        int gridW = 6 * camoVK + 2 * camoVS;
        camoVX = px + (pw - gridW) / 2 + camoVS;
        camoVY = py + 80;
        for (int i = 0; i < 10 && i < lines.size(); i++) {
            String line = lines.get(i);
            int cx = camoVX + V[i][0] * camoVK;
            int cy = camoVY + V[i][1] * camoVK;
            boolean destroyed = line.contains("УНИЧТОЖЕНО");
            boolean hidden = line.contains("скрыта");
            boolean toHide = camoHide.contains(i);
            int fill = destroyed ? DEST_C : (hidden || toHide ? 0xFF22262E : ALIVE_C);
            int outline = toHide ? YELLOW : (H.contains(i) ? 0xFF7CFCFC : BORDER);
            drawDiamond(gui, cx, cy, camoVS, fill, outline);
            String num = String.valueOf(i + 1);
            gui.drawString(font, num, cx - font.width(num) / 2, cy + camoVS - 8, (hidden || toHide) ? TEXT : 0xFF22262E);
            if (H.contains(i)) {
                String tok = String.valueOf(camoTokens.getOrDefault(i, i) + 1);
                gui.drawString(font, tok, cx - 3, cy - 4, 0xFF7CFCFC);
            }
        }
        int by = py + ph - 22;
        int w1 = 90, w2 = 120, w3 = 90;
        int bx = px + pw / 2 - (w1 + w2 + w3 + 16) / 2;
        button(gui, bx, by, w1, 16, "Рандом", this::randomCamo, mouseX, mouseY);
        button(gui, bx + w1 + 8, by, w2, 16, "Подтвердить", this::confirmCamo, mouseX, mouseY);
        button(gui, bx + w1 + 8 + w2 + 8, by, w3, 16, "Сброс", () -> { camoHide.clear(); camoTokens.clear(); }, mouseX, mouseY);
        gui.drawString(font, "Скрыть: " + camoHide.size() + "/" + ClientGameView.camoCount + " | голубая цифра = откуда объект", px + 12, py + ph - 40, YELLOW);
        if (camoDragFrom >= 0 && camoDragMoved) drawDiamond(gui, (int) pdX, (int) pdY, 12, 0xFF22262E, YELLOW);
    }

    // ================= БАЗА =================

    private void renderBase(GuiGraphics gui, int mouseX, int mouseY) {
        button(gui, px + 8, py + 6, 20, 16, "<-", () -> setPage(Page.MENU), mouseX, mouseY);
        String sub = stashBaseMode ? "База: примени карту из стэша на свой ромб"
                : useOpSelfBase ? "База: выбери свой ромб для операции"
                : "База";
        gui.drawString(font, sub, px + 34, py + 32, DIM);
        int gridW = 6 * ownVK + 2 * ownVS;
        ownVX = px + (pw - gridW) / 2 - 40 + ownVS;
        ownVY = py + 78;
        for (int i = 0; i < 10 && i < ClientGameView.ownTerr.size(); i++) {
            final int idx = i;
            String line = ClientGameView.ownTerr.get(i);
            int cx = ownVX + V[i][0] * ownVK;
            int cy = ownVY + V[i][1] * ownVK;
            boolean destroyed = line.contains("УНИЧТОЖЕНО");
            boolean hidden = line.contains("скрыта");
            int fill = destroyed ? DEST_C : (hidden ? 0xFF22262E : ALIVE_C);
            boolean selRow = camoSel(ClientGameView.myName, i) || isSel("t" + (i + 1), ClientGameView.myName);
            boolean hov = Math.abs(mouseX - cx) + Math.abs(mouseY - cy) <= ownVS;
            drawDiamond(gui, cx, cy, ownVS, fill, selRow || hov ? YELLOW : BORDER);
            if (!hidden && !destroyed) {
                if (line.contains("Свободная")) drawFreeIcon(gui, cx, cy - 2);
                else drawBuilding(gui, cx, cy - 2, hpStage(line));
            }
            if (destroyed) drawBuilding(gui, cx, cy - 2, 3);
            rows.add(new Row(cx - ownVS, cy - ownVS, ownVS * 2, ownVS * 2, () -> onOwnTerr(idx)));
            if (hov) setBaseTooltip(line, destroyed);
        }
        int ox = px + pw - 150;
        int oy = py + 60;
        gui.drawString(font, "Операции:", ox, oy, DIM);
        oy += 12;
        for (int i = 0; i < ClientGameView.ownOps.size(); i++) {
            String line = ClientGameView.ownOps.get(i);
            drawRow(gui, fit(line, 140), ox, oy, DIM, false, null);
            oy += 10;
        }
        drawRow(gui, "Цель: я", ox, oy + 40, DIM,
                ClientGameView.myName.equals(targetName) && targetRef == null,
                () -> { targetName = ClientGameView.myName; targetRef = null; });
        drawHandStrip(gui, mouseX, mouseY);
        drawBottomButtons(gui, mouseX, mouseY);
    }

    // ================= КАРТА =================

    private void renderMap(GuiGraphics gui, int mouseX, int mouseY) {
        button(gui, px + 8, py + 6, 20, 16, "<-", () -> setPage(Page.MENU), mouseX, mouseY);
        if (selectedOpp < 0 || selectedOpp >= ClientGameView.opponents.size()) {
            int ci = 0;
            for (ClientboundGameViewPacket.OppView o : ClientGameView.opponents) {
                final int idx = ci;
                final String oppName = o.name;
                int col = ci % 2;
                int row = ci / 2;
                int bx = px + 40 + col * (pw / 2 - 30);
                int by = py + 76 + row * 96;
                gui.drawString(font, oppName + (o.eliminated ? " (выбыл)" : ""), bx, by - 12, TEXT);
                drawMiniCluster(gui, bx + 40, by + 26, o, 7, 16);
                boolean hov = mouseX >= bx - 6 && mouseX <= bx + 150 && mouseY >= by - 14 && mouseY <= by + 70;
                if (hov) gui.renderOutline(bx - 6, by - 14, 160, 86, YELLOW);
                rows.add(new Row(bx - 6, by - 14, 160, 86, () -> {
                    if (useOpPlayer) {
                        ReactionHud.askConfirm("op use " + useOpIndex + " " + oppName,
                                "Применить операцию на игрока " + oppName + "?");
                        useOpPlayer = false; useOpIndex = 0;
                    } else {
                        selectedOpp = idx;
                    }
                }));
                ci++;
            }
            int lx = px + pw - 150;
            int ly = py + ph - 110;
            gui.drawString(font, "Легенда:", lx, ly, DIM);
            drawDiamond(gui, lx + 8, ly + 18, 6, HIDDEN_C, BORDER);
            gui.drawString(font, "скрыт", lx + 20, ly + 14, DIM);
            drawDiamond(gui, lx + 8, ly + 34, 6, ALIVE_C, BORDER);
            gui.drawString(font, "открыт и жив", lx + 20, ly + 30, DIM);
            drawDiamond(gui, lx + 8, ly + 50, 6, DEST_C, BORDER);
            gui.drawString(font, "уничтожен", lx + 20, ly + 46, DIM);
        } else {
            ClientboundGameViewPacket.OppView o = ClientGameView.opponents.get(selectedOpp);
            final String oppName = o.name;
            button(gui, px + pw - 110, py + 6, 90, 16, "К списку", () -> { selectedOpp = -1; }, mouseX, mouseY);
            String pl = "Игрок: " + oppName + " (клик — выбрать целью)";
            gui.drawString(font, pl, px + 34, py + 46, TEXT);
            rows.add(new Row(px + 34, py + 46, font.width(pl), 10, () -> { targetName = oppName; targetRef = null; }));
            String tgt = "Цель: " + (targetName == null ? "—" : targetName) + (targetRef == null ? "" : " " + targetRef);
            gui.drawString(font, tgt, px + 34, py + 60, TEXT);
            int gridW = 6 * oppVK + 2 * oppVS;
            oppVX = px + (pw - gridW) / 2 - 30 + oppVS;
            oppVY = py + 84;
            for (int i = 0; i < 10 && i < o.terr.size(); i++) {
                final int idx = i;
                String line = o.terr.get(i);
                int cx = oppVX + V[i][0] * oppVK;
                int cy = oppVY + V[i][1] * oppVK;
                boolean destroyed = line.contains("УНИЧТОЖЕНО");
                boolean hidden = line.contains("скрыта");
                int fill = destroyed ? DEST_C : (hidden ? HIDDEN_C : ALIVE_C);
                boolean selRow = isSel("t" + (idx + 1), oppName) || camoSel(oppName, idx);
                boolean hov = Math.abs(mouseX - cx) + Math.abs(mouseY - cy) <= oppVS;
                drawDiamond(gui, cx, cy, oppVS, fill, selRow || hov ? YELLOW : BORDER);
                if (!hidden && !destroyed) {
                    if (line.contains("Свободная")) drawFreeIcon(gui, cx, cy - 2);
                    else drawBuilding(gui, cx, cy - 2, hpStage(line));
                }
                if (destroyed) drawBuilding(gui, cx, cy - 2, 3);
                rows.add(new Row(cx - oppVS, cy - oppVS, oppVS * 2, oppVS * 2, () -> onOppTerr(oppName, idx)));
                if (hov) setBaseTooltip(line, destroyed);
            }
            int ox2 = px + pw - 150;
            int oy2 = py + 60;
            gui.drawString(font, "Операции:", ox2, oy2, DIM);
            oy2 += 12;
            for (int i = 0; i < o.ops.size(); i++) {
                final int idx = i;
                String line = o.ops.get(i);
                boolean selRow = isSel("o" + (idx + 1), oppName);
                drawRow(gui, fit(line, 140), ox2, oy2, 0xFFBB88BB, selRow, () -> onOppOp(oppName, idx));
                oy2 += 10;
            }
            drawHandStrip(gui, mouseX, mouseY);
            drawBottomButtons(gui, mouseX, mouseY);
        }
    }

    private void drawMiniCluster(GuiGraphics gui, int cx0, int cy0, ClientboundGameViewPacket.OppView o, int s, int k) {
        for (int i = 0; i < 10 && i < o.terr.size(); i++) {
            String line = o.terr.get(i);
            int cx = cx0 + (V[i][0] - 3) * k / 2;
            int cy = cy0 + (V[i][1]) * k / 2;
            int fill = line.contains("УНИЧТОЖЕНО") ? DEST_C : (line.contains("скрыта") ? HIDDEN_C : ALIVE_C);
            drawDiamond(gui, cx, cy, s, fill, BORDER);
        }
    }

    private void drawHandStrip(GuiGraphics gui, int mouseX, int mouseY) {
        int n = ClientGameView.hand.size();
        if (n == 0) return;
        int gap = 6;
        stripCW = Math.min(56, (pw - 40 - (n - 1) * gap) / n);
        stripCH = stripCW * 4 / 3;
        stripX = px + (pw - (n * stripCW + (n - 1) * gap)) / 2;
        int hy = py + ph - 24 - stripCH - 8;
        for (int i = 0; i < n; i++) {
            ClientboundGameViewPacket.HandEntry e = ClientGameView.hand.get(i);
            int x = stripX + i * (stripCW + gap);
            drawCardArt(gui, x, hy, stripCW, stripCH, e, i == selectedHand);
            if (mouseX >= x && mouseX <= x + stripCW && mouseY >= hy && mouseY <= hy + stripCH) tooltip = e.name + "\n" + cardDesc(e);
        }
    }

    private void drawBottomButtons(GuiGraphics gui, int mouseX, int mouseY) {
        int w1 = 70, w2 = 100, w3 = 120, w4 = 50, gap = 6;
        int total = w1 + w2 + w3 + w4 + gap * 3;
        int x0 = px + (pw - total) / 2;
        int by = py + ph - 22;
        button(gui, x0, by, w1, 16, "Сыграть", this::tryPlay, mouseX, mouseY);
        button(gui, x0 + w1 + gap, by, w2, 16, "Утилизировать", this::doDispose, mouseX, mouseY);
        button(gui, x0 + w1 + gap + w2 + gap, by, w3, 16, "Использовать оп.", this::useSelectedOp, mouseX, mouseY);
        button(gui, x0 + w1 + gap + w2 + gap + w3 + gap, by, w4, 16, "Сброс", this::clearSelection, mouseX, mouseY);
    }

    private void drawConfirm(GuiGraphics gui) {
        if (ReactionHud.confirmCmd == null) return;
        gui.fill(px, py, px + pw, py + ph, 0x990A1420);
        String text = ReactionHud.confirmText == null ? "Подтвердить приказ?" : ReactionHud.confirmText;
        int bw = Math.max(240, font.width(text) + 24);
        int bh = 64;
        int x = px + pw / 2 - bw / 2, y = py + ph / 2 - bh / 2;
        gui.fill(x, y, x + bw, y + bh, 0xFF101828);
        gui.renderOutline(x, y, bw, bh, 0xFF5A6B8C);
        gui.drawString(font, text, x + 12, y + 10, 0xFFE8F1FF);
        button(gui, x + 12, y + bh - 26, 100, 18, "Подтвердить", () -> {
            String cmd = ReactionHud.confirmCmd;
            ReactionHud.confirmCmd = null;
            ModNetwork.sendAction(cmd);
        }, 0, 0);
        button(gui, x + bw - 112, y + bh - 26, 100, 18, "Отмена", () -> ReactionHud.confirmCmd = null, 0, 0);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTicks) {
        rows.clear();
        tooltip = null;
        ttKey = null;
        renderBackground(gui);
        super.render(gui, mouseX, mouseY, partialTicks);
        pw = Math.min(width - 140, 540);
        ph = Math.min(height - 90, 360);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        drawPanel(gui);
        // пока идёт попап — планшет пустой, чтобы текст не вылезал из-под окна
        if (ReactionHud.popupActive()) {
            ReactionHud.drawPopupAnim(gui, Minecraft.getInstance(), width, height);
            return;
        }
        if (ClientGameView.nukeActive) {
            Minecraft.getInstance().setScreen(null);
            return;
        }
        boolean confirming = ReactionHud.confirmCmd != null;
        if (!ClientGameView.inGame) {
            gui.drawString(font, "Игра не начата. /zvero game start", px + 34, py + 7, TEXT);
            if (confirming) rows.clear();
            drawConfirm(gui);
            return;
        }
        if (!ClientGameView.phase.equals("faction")) drawStatus(gui, mouseX, mouseY);
        if (ClientGameView.phase.equals("faction") && ClientGameView.myFaction == 0) {
            renderFaction(gui, mouseX, mouseY);
        } else if (ClientGameView.phase.equals("faction")) {
            renderFactionWaiting(gui);
        } else if (ClientGameView.phase.equals("placement") && !ClientGameView.myPlaced) {
            renderPlacement(gui, mouseX, mouseY);
        } else if (reconPickActive()) {
            renderReconPick(gui, mouseX, mouseY);
        } else if (camoEditActive()) {
            renderCamoEdit(gui, mouseX, mouseY);
        } else {
            switch (page) {
                case MENU: renderMenu(gui, mouseX, mouseY); break;
                case DECK: renderOper(gui, mouseX, mouseY); break;
                case BASE: renderBase(gui, mouseX, mouseY); break;
                case MAP: renderMap(gui, mouseX, mouseY); break;
                case HELP: renderHelp(gui); break;
            }
        }
        if (!confirming && dragFrom >= 0 && dragMoved) {
            ClientboundGameViewPacket.HandEntry e = sel2(dragFrom);
            if (e != null) drawCardArt(gui, (int) dragX - stripCW / 2, (int) dragY - stripCH / 2, stripCW, stripCH, e, true);
        }
        if (confirming) rows.clear();
        ReactionHud.drawPopupAnim(gui, Minecraft.getInstance(), width, height);
        drawConfirm(gui);
        if (!confirming) {
            if (ttKey != null) drawBaseCard(gui, mouseX, mouseY);
            else if (tooltip != null) drawTooltip(gui, mouseX, mouseY);
        }
    }

    private void drawPanel(GuiGraphics gui) {
        gui.fill(px - 6, py - 6, px + pw + 6, py + ph + 6, FRAME);
        gui.fill(px - 3, py - 3, px + pw + 3, py + ph + 3, BEZEL);
        gui.fill(px, py, px + pw, py + ph, SCREEN_C);
        gui.renderOutline(px, py, pw, ph, BORDER);
        gui.fill(px - 6, py - 6, px - 2, py - 2, 0xFF8899AA);
        gui.fill(px + pw + 2, py - 6, px + pw + 6, py - 2, 0xFF8899AA);
        gui.fill(px - 6, py + ph + 2, px - 2, py + ph + 6, 0xFF8899AA);
        gui.fill(px + pw + 2, py + ph + 2, px + pw + 6, py + ph + 6, 0xFF8899AA);
        gui.fill(px + pw - 16, py + 5, px + pw - 12, py + 9, GREEN);
        gui.fill(px + pw - 10, py + 5, px + pw - 6, py + 9, RED);
        for (int sy = py; sy < py + ph; sy += 3) gui.fill(px, sy, px + pw, sy + 1, 0x10000000);
        gui.fill(px, py, px + pw, py + 3, 0x18000000);
        gui.fill(px, py + ph - 3, px + pw, py + ph, 0x18000000);
        gui.fill(px, py, px + 3, py + ph, 0x18000000);
        gui.fill(px + pw - 3, py, px + pw, py + ph, 0x18000000);
    }

    private void drawStatus(GuiGraphics gui, int mouseX, int mouseY) {
        if (ClientGameView.gameOver) {
            gui.drawString(font, "ИГРА ОКОНЧЕНА. Победитель: " + ClientGameView.winnerName, px + 34, py + 7, RED);
        } else {
            gui.drawString(font, "Ход: " + ClientGameView.currentTurnName, px + 34, py + 7, YELLOW);
        }
        if (ClientGameView.myReactionTurn) {
            gui.drawString(font, "ОКНО РЕАКЦИИ! " + ClientGameView.orderText + " -> кнопки в окне выше", px + 10, py + 19, GREEN);
        } else if (!ClientGameView.orderText.isEmpty()) {
            gui.drawString(font, "Приказ: " + ClientGameView.orderText, px + 10, py + 19, DIM);
        }
    }

    private void renderMenu(GuiGraphics gui, int mouseX, int mouseY) {
        int cx = px + pw / 2;
        String t = "Планшет командующего";
        gui.drawString(font, t, cx - font.width(t) / 2, py + 34, TEXT);
        button(gui, px + 8, py + 6, 20, 16, "?", () -> setPage(Page.HELP), mouseX, mouseY);
        int bw = 100, gap = 20;
        int bh = Math.min(150, ph - 100);
        int total = bw * 3 + gap * 2;
        int x0 = cx - total / 2;
        int y0 = py + 56;
        button(gui, x0, y0, bw, bh, "Операции", () -> setPage(Page.DECK), mouseX, mouseY);
        button(gui, x0 + bw + gap, y0, bw, bh, "База", () -> setPage(Page.BASE), mouseX, mouseY);
        button(gui, x0 + 2 * (bw + gap), y0, bw, bh, "Карта", () -> setPage(Page.MAP), mouseX, mouseY);
    }

    private void renderHelp(GuiGraphics gui) {
        button(gui, px + 8, py + 6, 20, 16, "<-", () -> setPage(Page.MENU), 0, 0);
        int y = py + 46;
        String[] lines = {
                "ГАЙД КОМАНДИРА (кратко):",
                "- Один приказ за ход. Использование операции - не приказ.",
                "- Атаки бьют только своим цветом; мультицвет - любым;",
                "  ядерка уничтожает всё, щиты не спасают.",
                "- У баз одна полоска ХП; цвета урона указаны у базы.",
                "- Действия и инициация операций требуют живой базы.",
                "- Инициированные операции работают после смерти базы.",
                "- Максимум 2 операции; третья - со сбросом прежней.",
                "- Ракеты контрятся только ПРО, действия - только Отменой.",
                "- Провокатор: все атаки по тебе идут в него.",
                "- Тайные тропы: разведка по тебе не работает.",
                "- Большая лапа: лимит и добор руки до 6.",
                "- Операции активируются и применяются на странице Операции.",
                "- Горностай: при активации выбери карту в попапе;",
                "  далее меню: Сменить / База / Карта."
        };
        for (String s : lines) { gui.drawString(font, s, px + 14, y, DIM); y += 11; if (y > py + ph - 30) break; }
    }

    private void drawDiamond(GuiGraphics gui, int cx, int cy, int s, int fill, int outline) {
        gui.pose().pushPose();
        gui.pose().translate(cx, cy, 0);
        gui.pose().mulPose(Axis.ZP.rotationDegrees(45));
        gui.fill(-s + 3, -s + 3, s - 3, s - 3, fill);
        gui.renderOutline(-s + 3, -s + 3, (s - 3) * 2, (s - 3) * 2, outline);
        gui.pose().popPose();
    }

    private void drawBuilding(GuiGraphics gui, int cx, int cy, int stage) {
        if (stage >= 3) {
            gui.fill(cx - 4, cy + 1, cx + 4, cy + 4, 0xFF555555);
            gui.fill(cx - 2, cy - 1, cx, cy + 1, 0xFF444444);
            return;
        }
        int wall = stage == 0 ? 0xFF9FB4D8 : (stage == 1 ? 0xFF8A9AA8 : 0xFF767F88);
        gui.fill(cx - 3, cy - 1, cx + 3, cy + 4, wall);
        gui.fill(cx - 4, cy - 3, cx + 4, cy - 1, 0xFF5A6B8C);
        gui.fill(cx - 1, cy + 1, cx + 1, cy + 4, 0xFF22262E);
        if (stage >= 1) gui.fill(cx + 1, cy - 1, cx + 3, cy + 1, 0xFF22262E);
        if (stage >= 2) gui.fill(cx - 3, cy, cx - 1, cy + 2, 0xFF22262E);
    }

    private void drawFreeIcon(GuiGraphics gui, int x, int y) {
        gui.fill(x - 1, y - 5, x, y + 5, 0xFF8899AA);
        gui.fill(x, y - 5, x + 5, y - 2, 0xFF7CFC7C);
    }

    private int hpStage(String line) {
        int i = line.indexOf("ХП ");
        if (i < 0) return 0;
        int j = line.indexOf('/', i);
        if (j < 0) return 0;
        int cur = parseIntSafe(line.substring(i + 3, j));
        int k = line.indexOf(' ', j);
        int max = parseIntSafe(line.substring(j + 1, k > 0 ? k : line.length()));
        if (max <= 0) return 0;
        double r = (double) cur / max;
        if (r > 0.66) return 0;
        if (r > 0.33) return 1;
        return 2;
    }

    private int parseIntSafe(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; }
    }

    private void button(GuiGraphics gui, int x, int y, int w, int h, String label, Runnable onClick, int mouseX, int mouseY) {
        boolean hov = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        gui.fill(x, y, x + w, y + h, hov ? BTN_HOV : BTN);
        gui.renderOutline(x, y, w, h, BORDER);
        gui.drawString(font, label, x + w / 2 - font.width(label) / 2, y + h / 2 - 4, TEXT);
        rows.add(new Row(x, y, w, h, onClick));
    }

    private void drawRow(GuiGraphics gui, String text, int x, int y, int color, boolean selected, Runnable onClick) {
        if (selected) gui.fill(x - 1, y - 1, x + font.width(text) + 3, y + 9, 0x55FFD75E);
        gui.drawString(font, text, x, y, color);
        if (onClick != null) rows.add(new Row(x - 1, y - 1, font.width(text) + 4, 10, onClick));
    }

    private void drawTooltip(GuiGraphics gui, int mouseX, int mouseY) {
        String[] lines = tooltip.split("\n");
        int w = 0;
        for (String s : lines) w = Math.max(w, font.width(s));
        int h = lines.length * 10 + 8;
        int x = mouseX + 12;
        int y = mouseY + 12;
        if (x + w + 10 > px + pw - 6) x = px + pw - 6 - w - 10;
        if (y + h > py + ph - 6) y = py + ph - 6 - h;
        if (x < px + 6) x = px + 6;
        if (y < py + 6) y = py + 6;
        gui.pose().pushPose();
        gui.pose().translate(0, 0, 500);
        gui.fill(x, y, x + w + 10, y + h, FRAME);
        gui.fill(x + 1, y + 1, x + w + 9, y + h - 1, 0xFF101828);
        gui.renderOutline(x, y, w + 10, h, BORDER);
        int ty = y + 4;
        for (String s : lines) { gui.drawString(font, s, x + 5, ty, TEXT); ty += 10; }
        gui.pose().popPose();
    }
    private net.minecraft.client.gui.Font fnt() {
        return font;
    }
    private void setBaseTooltip(String line, boolean destroyed) {
        String key = null;
        if (line.contains("Штаб")) key = "HQ";
        else if (line.contains("Военная база")) key = "MB";
        else if (line.contains("Центр РЭМ")) key = "RC";
        else if (line.contains("Разведуправление")) key = "IB";
        else if (line.contains("База снабжения")) key = "SB";
        if (key == null) {
            tooltip = line.contains("скрыта") ? "Скрытая территория. Раскроется атакой или разведкой." : "Свободная территория — не уничтожается.";
            return;
        }
        ttKey = key;
        ttDestroyed = destroyed;
        int[] hp = parseHpLine(line);
        ttCur = destroyed ? 0 : hp[0];
        ttMax = hp[1] > 0 ? hp[1] : maxHpFor(key);
    }

    private int[] parseHpLine(String line) {
        int i = line.indexOf("ХП ");
        if (i < 0) return new int[]{0, 0};
        int j = line.indexOf('/', i);
        if (j < 0) return new int[]{0, 0};
        int k = line.indexOf(' ', j);
        return new int[]{ parseIntSafe(line.substring(i + 3, j)), parseIntSafe(line.substring(j + 1, k > 0 ? k : line.length())) };
    }

    private static int maxHpFor(String key) {
        switch (key) {
            case "HQ": return 6;
            case "RC": return 4;
            default: return 5;
        }
    }

    private static String nameFor(String key) {
        switch (key) {
            case "HQ": return "ШТАБ";
            case "MB": return "ВОЕННАЯ БАЗА";
            case "RC": return "ЦЕНТР РЭМ";
            case "IB": return "РАЗВЕДУПРАВЛЕНИЕ";
            default: return "БАЗА СНАБЖЕНИЯ";
        }
    }

    private static String actionFor(String key) {
        switch (key) {
            case "HQ": return "ЯДЕРНЫЙ УДАР";
            case "MB": return "ЗАЩИТА";
            case "RC": return "МАСКИРОВКА";
            case "IB": return "РАЗВЕДКА";
            default: return "РЕМОНТ";
        }
    }

    private static String[] opsFor(String key) {
        switch (key) {
            case "HQ": return new String[]{"Сонный горностай", "Крысиный король"};
            case "MB": return new String[]{"Свалка, Капкан", ""};
            case "RC": return new String[]{"Провокатор, Нерест", ""};
            case "IB": return new String[]{"Тайные тропы,", "Пересмешник"};
            default: return new String[]{"Феникс,", "Большая лапа"};
        }
    }

    private void drawHpCircle(GuiGraphics gui, int cx, int cy, String key, boolean alive) {
        int left, right;
        switch (key) {
            case "HQ": left = 0xFFB4482E; right = 0xFFB4482E; break;
            case "MB": left = 0xFF3E5E8C; right = 0xFF4C7A3C; break;
            case "RC": left = 0xFFB4482E; right = 0xFF4C7A3C; break;
            case "IB": left = 0xFFB4482E; right = 0xFF3E5E8C; break;
            default: left = 0xFF3E5E8C; right = 0xFF4C7A3C; break;
        }
        if (!alive) { left = 0xFF4A4A4A; right = 0xFF4A4A4A; }
        gui.fill(cx - 5, cy - 2, cx, cy + 2, left);
        gui.fill(cx - 4, cy - 4, cx, cy + 4, left);
        gui.fill(cx, cy - 2, cx + 5, cy + 2, right);
        gui.fill(cx, cy - 4, cx + 4, cy + 4, right);
    }

    private void drawBaseIcon(GuiGraphics gui, int x, int y, String key) {
        gui.renderOutline(x - 8, y - 8, 16, 16, 0xFF6A4A1A);
        switch (key) {
            case "HQ":
                gui.fill(x - 4, y - 6, x - 3, y + 6, 0xFF3A2A1A);
                gui.fill(x - 3, y - 6, x + 4, y - 1, 0xFFB4482E);
                break;
            case "MB":
                gui.fill(x - 4, y - 6, x + 4, y + 2, 0xFF8A5A2A);
                gui.fill(x - 2, y + 2, x + 2, y + 6, 0xFF8A5A2A);
                break;
            case "RC":
                gui.fill(x - 5, y - 5, x + 5, y - 3, 0xFF6A4A1A);
                gui.fill(x + 3, y - 3, x + 5, y + 5, 0xFF6A4A1A);
                gui.fill(x - 5, y + 3, x + 3, y + 5, 0xFF6A4A1A);
                gui.fill(x - 5, y - 3, x - 3, y + 3, 0xFF6A4A1A);
                break;
            case "IB":
                gui.fill(x - 5, y - 2, x + 5, y + 2, 0xFFEFE9DC);
                gui.fill(x - 2, y - 2, x + 2, y + 2, 0xFF3A2A1A);
                break;
            default:
                gui.fill(x - 5, y - 1, x + 1, y + 5, 0xFF8A5A2A);
                gui.fill(x - 1, y - 5, x + 5, y + 1, 0xFF6A4A1A);
                break;
        }
    }

    private void drawBaseCard(GuiGraphics gui, int mouseX, int mouseY) {
        int w = 190, h = 130;
        int x = mouseX + 12;
        int y = mouseY + 12;
        if (x + w > px + pw - 6) x = px + pw - 6 - w;
        if (y + h > py + ph - 6) y = py + ph - 6 - h;
        if (x < px + 6) x = px + 6;
        if (y < py + 6) y = py + 6;
        net.minecraft.client.gui.Font f = fnt();
        gui.pose().pushPose();
        gui.pose().translate(0, 0, 500);

        if (UiStyle.useTextureTooltips) {
            ResourceLocation rl = new ResourceLocation("zverocracy", "textures/gui/base_" + ttKey.toLowerCase() + ".png");
            gui.blit(rl, x, y, 0, 0, w, h, w, h);
        } else {
            gui.fill(x, y, x + w, y + h, 0xFFC9BFA8);
            gui.renderOutline(x, y, w, h, 0xFF2A2A2A);
            gui.fill(x + 8, y + 6, x + w - 8, y + 24, 0xFF3A3F4A);
            gui.renderOutline(x + 8, y + 6, w - 16, 18, 0xFF8A6A2A);
            String name = nameFor(ttKey);
            gui.drawString(f, name, x + w / 2 - f.width(name) / 2, y + 11, 0xFFE8E4D8);
            gui.fill(x + 8, y + 52, x + w - 8, y + h - 8, 0xFFEFE9DC);
            gui.renderOutline(x + 8, y + 52, w - 16, h - 60, 0xFF6A5A3A);
            gui.drawString(f, actionFor(ttKey), x + 14, y + 58, 0xFF3A2A1A);
            gui.drawString(f, "ОПЕРАЦИИ:", x + 14, y + 70, 0xFF7A6A4A);
            String[] ops = opsFor(ttKey);
            gui.drawString(f, ops[0], x + 14, y + 82, 0xFF3A2A1A);
            if (ops.length > 1 && !ops[1].isEmpty()) gui.drawString(f, ops[1], x + 14, y + 94, 0xFF3A2A1A);
            drawBaseIcon(gui, x + w - 26, y + 80, ttKey);
        }

        int gap = 4;
        int total = ttMax;
        int cx0 = x + w / 2 - (total * (10 + gap) - gap) / 2 + 5;
        for (int i = 0; i < total; i++) {
            drawHpCircle(gui, cx0 + i * (10 + gap), y + 38, ttKey, i < ttCur);
        }
        if (ttDestroyed) gui.drawString(f, "УНИЧТОЖЕН", x + w / 2 - f.width("УНИЧТОЖЕН") / 2, y + h - 20, 0xFF8A1F1F);
        gui.pose().popPose();
    }

    private void drawCardArt(GuiGraphics gui, int x, int y, int w, int h, ClientboundGameViewPacket.HandEntry e, boolean selected) {
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation res = cardTexture(e);
        if (e.type.equals("OPERATION")) {
            ResourceLocation frame = new ResourceLocation("zverocracy", "textures/gui/cards/operation_frame.png");
            if (hasTexture(mc, frame)) {
                int[] s = texSize(mc, frame);
                gui.blit(frame, x, y, w, h, 0, 0, s[0], s[1], s[0], s[1]);
            } else {
                gui.fill(x, y, x + w, y + h, 0xFF0D1B2E);
            }
            int es = Math.min(w, h) - 14;
            drawEmblem(gui, mc, res, x + (w - es) / 2, y + (h - es) / 2 - 3, es);
        } else {
            drawCover(gui, mc, res, x, y, w, h);
        }
        gui.renderOutline(x, y, w, h, selected ? YELLOW : 0xFF111111);
        if (e.value > 0) {
            gui.fill(x + 1, y + 1, x + 13, y + 11, 0xAA000000);
            gui.drawString(font, String.valueOf(e.value), x + 3, y + 2, 0xFFFFFF);
        }
    }

    private String fit(String s, int maxW) {
        if (font.width(s) <= maxW) return s;
        while (s.length() > 1 && font.width(s + "…") > maxW) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    private String iconFor(ClientboundGameViewPacket.HandEntry e) {
        if (e.type.equals("ATTACK")) {
            switch (e.color) {
                case "BLUE": return "С";
                case "RED": return "К";
                case "GREEN": return "З";
                case "UNIVERSAL": return "У";
                case "NUCLEAR": return "Я";
                default: return "А";
            }
        }
        if (e.type.equals("ACTION")) {
            switch (e.sub) {
                case "defense": return "Щ";
                case "camouflage": return "М";
                case "repair": return "Р";
                case "recon": return "РЗ";
                case "sabotage": return "СБ";
                default: return "Д";
            }
        }
        if (e.type.equals("REACTION")) return e.sub.equals("pro") ? "ПРО" : "ОТ";
        return "ОП";
    }

    private boolean isSel(String ref, String name) { return targetRef != null && targetRef.equals(ref) && targetName != null && targetName.equals(name); }
    private boolean camoSel(String owner, int slot) { return camoOwner != null && camoOwner.equals(owner) && camoSlots.contains(slot); }

    private static String destroyedTooltip(String line) {
        String marker = "УНИЧТОЖЕНО: ";
        int i = line.indexOf(marker);
        if (i < 0) return "Уничтожено";
        return line.substring(i + marker.length()) + " — УНИЧТОЖЕН";
    }

    private static String cardDesc(ClientboundGameViewPacket.HandEntry e) {
        switch (e.type) {
            case "ATTACK":
                if (e.color.equals("NUCLEAR")) return "Ядерный удар: гарантированное уничтожение цели. Щиты не спасают. Не контрится.";
                if (e.color.equals("UNIVERSAL")) return "Урон " + e.value + " по любой базе/операции.";
                return "Урон " + e.value + " своим цветом. Базы снимают ХП только с цветов своей полоски.";
            case "ACTION":
                switch (e.sub) {
                    case "defense": return "Щит " + e.value + " ХП на территорию/операцию. Принимает атаки на себя.";
                    case "repair": return "Снять " + e.value + " карты атак/саботажей с объекта/операции/щита, вернуть ХП.";
                    case "recon": return "Раскрыть до " + e.value + " скрытых территорий соперника.";
                    case "camouflage": return "Скрыть до " + e.value + " раскрытых карт и замешать в скрытое поле.";
                    case "sabotage": return "Урон " + e.value + " любого цвета по открытому объекту/операции соперника.";
                    default: return "Действие.";
                }
            case "REACTION":
                return e.sub.equals("pro") ? "Отменяет атаку (ракету). Только против атак." : "Отменяет действие. Только против действий.";
            case "OPERATION":
                if (e.name.contains("Провокатор")) return "Все атаки против тебя обязаны идти в эту операцию.";
                if (e.name.contains("Пересмешник")) return "Использование: применить эффект любой другой инициированной операции.";
                if (e.name.contains("Нерест")) return "Использование: сбросить карту с руки и добрать новую.";
                if (e.name.contains("Феникс")) return "Использование: снять 1 карту атаки с любого объекта на столе.";
                if (e.name.contains("Большая лапа")) return "Пассив: лимит и добор руки до 6.";
                if (e.name.contains("Свалка")) return "Приказ: передать эту карту на руку любому игроку. Выбери цель: имя соперника на его сетке или «Цель: я» в Базе.";
                if (e.name.contains("Тайные тропы")) return "Пассив: разведка против тебя не работает.";
                if (e.name.contains("Капкан")) return "Использование: сбросить любую другую операцию со стола.";
                if (e.name.contains("горностай")) return "Активация: выбери карту в попапе. Меню: Сменить / База / Карта.";
                if (e.name.contains("Крысиный")) return "Использование: вслепую вытянуть карту из руки любого игрока в сброс.";
                return "Операция.";
            default: return "";
        }
    }

    private static String baseTooltip(String line) {
        if (line.contains("скрыта")) return "Скрытая территория. Раскроется атакой или разведкой.";
        if (line.contains("Штаб")) return "Штаб — 6 ХП (красный). Даёт: ядерный удар; операции «Сонный горностай», «Крысиный король».";
        if (line.contains("Военная база")) return "Военная база — 5 ХП (сине-зелёный). Даёт: защита; операции «Свалка», «Капкан».";
        if (line.contains("Центр РЭМ")) return "Центр РЭМ — 4 ХП (красно-зелёный). Даёт: маскировка; операции «Провокатор», «Нерест».";
        if (line.contains("Разведуправление")) return "Разведуправление — 5 ХП (красно-синий). Даёт: разведка; операции «Тайные тропы», «Пересмешник».";
        if (line.contains("База снабжения")) return "База снабжения — 5 ХП (сине-зелёный). Даёт: ремонт; операции «Феникс», «Большая лапа».";
        return "Свободная территория — не уничтожается.";
    }

    private String buildHint() {
        if (ClientGameView.myReactionTurn) return "Реакция! Кнопки Пас/ПРО/Отмена — в окне анимации сверху.";
        if (stashBaseMode) return "Режим стэша: кликни свой ромб, чтобы применить карту из стэша.";
        if (stashMapMode) return "Режим стэша: кликни ромб соперника, чтобы применить карту из стэша.";
        if (useOpIndex > 0) return "Применение операции: кликни ромб/операцию цели.";
        if (selectedOp >= 1) return "Операция #" + selectedOp + ": выбери цель/карту руки и жми «Использовать оп.».";
        ClientboundGameViewPacket.HandEntry e = sel();
        if (e == null) return "Выбери карту в руке кликом или тащи на ромб.";
        String hint = "Карта: " + e.name;
        if (isJunkyard(e)) hint += " | передать: " + (targetName == null ? "выбери игрока" : targetName);
        else if (e.sub.equals("camouflage")) hint += " | скрыть: " + (camoOwner == null ? "—" : camoOwner + " " + camoSlots.size() + "/" + e.value);
        else if (e.sub.equals("recon")) hint += " | цель: " + (targetName == null ? "выбери соперника" : targetName);
        else if (e.type.equals("OPERATION")) { if (ClientGameView.ownOps.size() >= 2) hint += " | сбросить операцию: " + (dropOp >= 1 ? "#" + dropOp : "выбери свою оп."); }
        else hint += " | цель: " + (targetName == null ? "выбери" : targetName + " " + (targetRef == null ? "" : targetRef));
        return hint;
    }
}