package com.example.zverocracy.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;

public class BallistixBridge {

    private static boolean failed = false;

    public static UUID launch(ServerLevel level, Vec3 start, BlockPos target, boolean nuke) {
        if (failed) return null;
        try {
            Class<?> virtual = Class.forName("ballistix.api.missile.virtual.VirtualMissile");
            Class<?> manager = Class.forName("ballistix.api.missile.MissileManager");
            Class<?> flight = Class.forName("ballistix.api.missile.virtual.FlightPath");
            Class<?> iblast = Class.forName("ballistix.api.blast.IBlast");
            Class<?> blastUtil = Class.forName("ballistix.common.blast.util.Blast");
            Object blast = pickBlast(blastUtil, nuke);
            if (blast == null) return null;
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object path = Enum.valueOf((Class<Enum>) flight.asSubclass(Enum.class), "SILO");
            int type = nuke ? 2 : 0;
            Constructor<?> con = virtual.getConstructor(Vec3.class, Vec3.class, float.class, flight,
                    float.class, float.class, BlockPos.class, int.class, iblast, int.class, boolean.class);
            Object missile = con.newInstance(start, new Vec3(0, 1, 0), 0f, path,
                    (float) start.x, (float) start.z, target, type, blast, 0, false);
            UUID id = (UUID) virtual.getMethod("getId").invoke(missile);
            manager.getMethod("addMissile", ResourceKey.class, virtual).invoke(null, level.dimension(), missile);
            return id;
        } catch (Throwable t) {
            failed = true;
            return null;
        }
    }

    public static UUID launchSAM(ServerLevel level, Vec3 start, BlockPos radarPos, UUID targetMissileId) {
        if (failed) return null;
        try {
            Class<?> vsam = Class.forName("ballistix.api.missile.virtual.VirtualProjectile$VirtualSAM");
            Class<?> manager = Class.forName("ballistix.api.missile.MissileManager");
            Constructor<?> con = vsam.getConstructor(float.class, Vec3.class, Vec3.class, float.class,
                    BlockPos.class, int.class, UUID.class);
            Object sam = con.newInstance(0f, start, new Vec3(0, 1, 0), 300f, radarPos, 1, targetMissileId);
            UUID id;
            try { id = (UUID) vsam.getMethod("getId").invoke(sam); } catch (Throwable t) { id = null; }
            manager.getMethod("addSAM", ResourceKey.class, vsam).invoke(null, level.dimension(), sam);
            return id;
        } catch (Throwable t) {
            failed = true;
            return null;
        }
    }

    public static boolean isGone(ServerLevel level, UUID id) {
        if (failed || id == null) return true;
        try {
            Object m = getMissile(level, id);
            if (m == null) return true;
            return (Boolean) m.getClass().getMethod("hasExploded").invoke(m);
        } catch (Throwable t) {
            failed = true;
            return true;
        }
    }

    public static void accelerate(ServerLevel level, UUID id) {
        if (failed || id == null) return;
        try {
            Object m = getMissile(level, id);
            if (m == null) return;
            Field sp = m.getClass().getField("speed");
            sp.setFloat(m, Math.min(3f, sp.getFloat(m) * 1.5f + 0.2f));
        } catch (Throwable t) {
            failed = true;
        }
    }

    public static void destroy(ServerLevel level, UUID id) {
        if (failed || id == null) return;
        try {
            Object m = getMissile(level, id);
            if (m == null) return;
            Field hp = m.getClass().getField("health");
            hp.setFloat(m, 0f);
        } catch (Throwable t) {
            failed = true;
        }
    }

    private static Object getMissile(ServerLevel level, UUID id) throws Exception {
        Class<?> manager = Class.forName("ballistix.api.missile.MissileManager");
        return manager.getMethod("getMissile", ResourceKey.class, UUID.class).invoke(null, level.dimension(), id);
    }

    private static Object pickBlast(Class<?> blastUtil, boolean nuke) {
        try {
            Field f = blastUtil.getField("BLAST_MAP");
            Map<?, ?> map = (Map<?, ?>) f.get(null);
            String[] prefs = nuke
                    ? new String[]{"nuclear", "nuke", "antimatter"}
                    : new String[]{"explosive", "condensed", "frag", "incendiary"};
            for (String p : prefs) {
                for (Map.Entry<?, ?> e : map.entrySet()) {
                    if (e.getKey().toString().contains(p)) return e.getValue();
                }
            }
            return map.values().stream().findFirst().orElse(null);
        } catch (Throwable t) {
            failed = true;
            return null;
        }
    }
}