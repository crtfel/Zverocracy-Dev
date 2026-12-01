package com.example.zverocracy.game;

import java.util.HashMap;
import java.util.Map;

public class Operations {

    public static class OperationDef {
        public final String id;
        public final String name;
        public final int resistance;
        public final boolean useIcon;

        OperationDef(String id, String name, int resistance, boolean useIcon) {
            this.id = id;
            this.name = name;
            this.resistance = resistance;
            this.useIcon = useIcon;
        }
    }

    private static final Map<String, OperationDef> DEFS = new HashMap<>();
    private static final Map<String, TerritoryType> OP_BASE = new HashMap<>();
    private static final Map<String, TerritoryType> ACTION_BASE = new HashMap<>();

    static {
        reg("operation_provocateur", "«Провокатор»", 2, false);
        reg("operation_mockingbird", "«Пересмешник»", 2, true);
        reg("operation_spawn", "«Нерест»", 2, true);
        reg("operation_phoenix", "«Феникс»", 2, true);
        reg("operation_paw", "«Большая лапа»", 2, false);
        reg("operation_junkyard", "«Свалка»", 0, false);
        reg("operation_paths", "«Тайные тропы»", 2, false);
        reg("operation_trap", "«Капкан»", 2, true);
        reg("operation_stoat", "«Сонный горностай»", 2, true);
        reg("operation_ratking", "«Крысиный король»", 2, true);

        OP_BASE.put("operation_stoat", TerritoryType.HQ);
        OP_BASE.put("operation_ratking", TerritoryType.HQ);
        OP_BASE.put("operation_junkyard", TerritoryType.MILITARY_BASE);
        OP_BASE.put("operation_trap", TerritoryType.MILITARY_BASE);
        OP_BASE.put("operation_provocateur", TerritoryType.RADIO_CENTER);
        OP_BASE.put("operation_spawn", TerritoryType.RADIO_CENTER);
        OP_BASE.put("operation_paths", TerritoryType.INTEL_BUREAU);
        OP_BASE.put("operation_mockingbird", TerritoryType.INTEL_BUREAU);
        OP_BASE.put("operation_phoenix", TerritoryType.SUPPLY_BASE);
        OP_BASE.put("operation_paw", TerritoryType.SUPPLY_BASE);

        ACTION_BASE.put("defense", TerritoryType.MILITARY_BASE);
        ACTION_BASE.put("camouflage", TerritoryType.RADIO_CENTER);
        ACTION_BASE.put("recon", TerritoryType.INTEL_BUREAU);
        ACTION_BASE.put("repair", TerritoryType.SUPPLY_BASE);
    }

    private static void reg(String id, String name, int resistance, boolean useIcon) {
        DEFS.put(id, new OperationDef(id, name, resistance, useIcon));
    }

    public static OperationDef get(String id) {
        OperationDef def = DEFS.get(id);
        return def != null ? def : new OperationDef(id, "Неизвестная операция", 1, false);
    }

    public static TerritoryType baseForOp(String id) {
        return OP_BASE.get(id);
    }

    public static TerritoryType baseForAction(String sub) {
        return ACTION_BASE.get(sub);
    }

    public static boolean isPassive(String id) {
        return id.equals("operation_provocateur")
                || id.equals("operation_paw")
                || id.equals("operation_paths");
    }
}