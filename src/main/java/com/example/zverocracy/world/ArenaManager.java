package com.example.zverocracy.world;

import com.example.zverocracy.game.PlayerState;
import com.example.zverocracy.game.TerritorySlot;
import com.example.zverocracy.game.ZveroGame;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class ArenaManager {

    public static final int ISLAND_Y = 100;
    public static final int CLUSTER_RADIUS = 160;

    private static final int[] COL = {0, 1, 2, 3, 0, 1, 2, 0, 1, 0};
    private static final int[] ROW = {0, 0, 0, 0, 1, 1, 1, 2, 2, 3};
    private static final int CELL = 16;

    public static void createArena(ServerLevel level, ZveroGame game, int spacing) {
        BlockPos center = new BlockPos(0, ISLAND_Y, 0);
        int n = game.turnOrder.size();
        int cluster = Math.max(spacing * 3, 160);

        for (int i = 0; i < n; i++) {
            PlayerState p = game.getPlayer(game.turnOrder.get(i));
            if (p == null) continue;
            double angle = 2 * Math.PI * i / Math.max(1, n);
            int cx = center.getX() + (int) Math.round(Math.cos(angle) * cluster);
            int cz = center.getZ() + (int) Math.round(Math.sin(angle) * cluster);

            for (TerritorySlot slot : p.territories) {
                int idx0 = Math.min(slot.slotIndex, 9);
                int x0 = COL[idx0] * CELL + ROW[idx0] * 8;
                int z0 = ROW[idx0] * CELL;
                for (int dx = -1; dx <= CELL; dx++) {
                    for (int dz = -1; dz <= CELL; dz++) {
                        level.setBlockAndUpdate(new BlockPos(cx + x0 + dx, ISLAND_Y, cz + z0 + dz), Blocks.STONE_BRICKS.defaultBlockState());
                        level.setBlockAndUpdate(new BlockPos(cx + x0 + dx, ISLAND_Y - 1, cz + z0 + dz), Blocks.STONE.defaultBlockState());
                    }
                }
            }
            for (TerritorySlot slot : p.territories) {
                int idx = Math.min(slot.slotIndex, 9);
                int x = COL[idx] * CELL + ROW[idx] * 8;
                int z = ROW[idx] * CELL;
                for (int e = 0; e < CELL; e++) {
                    level.setBlockAndUpdate(new BlockPos(cx + x + e, ISLAND_Y, cz + z), Blocks.DEEPSLATE_TILES.defaultBlockState());
                    level.setBlockAndUpdate(new BlockPos(cx + x + e, ISLAND_Y, cz + z + CELL - 1), Blocks.DEEPSLATE_TILES.defaultBlockState());
                    level.setBlockAndUpdate(new BlockPos(cx + x, ISLAND_Y, cz + z + e), Blocks.DEEPSLATE_TILES.defaultBlockState());
                    level.setBlockAndUpdate(new BlockPos(cx + x + CELL - 1, ISLAND_Y, cz + z + e), Blocks.DEEPSLATE_TILES.defaultBlockState());
                }
                slot.visualPos = new BlockPos(cx + x + 2, ISLAND_Y + 1, cz + z + 2);
            }

            // ==== отдельная ракетная база (позади основного острова) ====
            int mr = cluster + 96;
            int mx = center.getX() + (int) Math.round(Math.cos(angle) * mr);
            int mz = center.getZ() + (int) Math.round(Math.sin(angle) * mr);
            for (int dx = -2; dx <= 58; dx++) {
                for (int dz = -2; dz <= 18; dz++) {
                    level.setBlockAndUpdate(new BlockPos(mx + dx, ISLAND_Y, mz + dz), Blocks.STONE_BRICKS.defaultBlockState());
                    level.setBlockAndUpdate(new BlockPos(mx + dx, ISLAND_Y - 1, mz + dz), Blocks.STONE.defaultBlockState());
                }
            }
            int[][] pads = {{0, 0}, {20, 0}, {40, 0}};
            for (int[] pad : pads) {
                for (int e = 0; e < CELL; e++) {
                    level.setBlockAndUpdate(new BlockPos(mx + pad[0] + e, ISLAND_Y, mz), Blocks.DEEPSLATE_TILES.defaultBlockState());
                    level.setBlockAndUpdate(new BlockPos(mx + pad[0] + e, ISLAND_Y, mz + CELL - 1), Blocks.DEEPSLATE_TILES.defaultBlockState());
                    level.setBlockAndUpdate(new BlockPos(mx + pad[0], ISLAND_Y, mz + e), Blocks.DEEPSLATE_TILES.defaultBlockState());
                    level.setBlockAndUpdate(new BlockPos(mx + pad[0] + CELL - 1, ISLAND_Y, mz + e), Blocks.DEEPSLATE_TILES.defaultBlockState());
                }
            }
            p.siloPos = new BlockPos(mx + 8, ISLAND_Y + 1, mz + 8);
            p.samPos = new BlockPos(mx + 28, ISLAND_Y + 1, mz + 8);
            p.radarPos = new BlockPos(mx + 48, ISLAND_Y + 1, mz + 8);
            p.spawnPos = new BlockPos(cx + 40, ISLAND_Y + 2, cz + 32);
        }

        game.setDirty();
        syncVisuals(level, game);
    }

    public static void rebuild(ServerLevel level, ZveroGame game, int spacing) {
        for (PlayerState p : game.players.values()) {
            for (TerritorySlot slot : p.territories) {
                slot.visualPos = null;
                slot.lastVisual = "";
            }
        }
        createArena(level, game, spacing);
    }

    public static void syncVisuals(ServerLevel level, ZveroGame game) {
        if (!game.gameStarted) return;
        boolean dirty = false;
        for (PlayerState p : game.players.values()) {
            for (TerritorySlot slot : p.territories) {
                String key = visualKey(slot);
                if (!key.equals(slot.lastVisual)) {
                    slot.lastVisual = key;
                    pasteForSlot(level, slot);
                    dirty = true;
                }
            }
        }
        if (dirty) game.setDirty();
    }

    private static String visualKey(TerritorySlot slot) {
        if (slot.visualPos == null) return "NONE";
        if (!slot.type.isMilitaryObject()) return "FREE";
        if (slot.destroyed) return "D";
        if (!slot.revealed) return "H";
        return "R:" + slot.type.name();
    }

    public static void pasteForSlot(ServerLevel level, TerritorySlot slot) {
        if (slot.visualPos == null) return;
        String name;
        if (!slot.type.isMilitaryObject()) name = "free";
        else if (slot.destroyed) name = "ruins";
        else if (!slot.revealed) name = "hidden";
        else {
            switch (slot.type) {
                case HQ: name = "hq"; break;
                case MILITARY_BASE: name = "military_base"; break;
                case RADIO_CENTER: name = "radio_center"; break;
                case INTEL_BUREAU: name = "intel_bureau"; break;
                case SUPPLY_BASE: name = "supply_base"; break;
                default: name = "hidden"; break;
            }
        }
        StructureTemplate template = StructureStore.load(name, level);
        if (template == null) return;
        template.placeInWorld(level, slot.visualPos, slot.visualPos, new StructurePlaceSettings(), level.getRandom(), 2);
    }
}