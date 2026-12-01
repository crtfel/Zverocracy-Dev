package com.example.zverocracy.game;

import com.example.zverocracy.compat.BallistixBridge;
import com.example.zverocracy.world.ArenaManager;
import com.example.zverocracy.sounds.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ZveroGame extends SavedData {

    private static final String DATA_NAME = "zverocracy_game";
    public static final int REACTION_TIMEOUT_TICKS = 400;

    public final List<CardInstance> deck = new ArrayList<>();
    public final List<CardInstance> discard = new ArrayList<>();
    public final Map<UUID, PlayerState> players = new HashMap<>();
    public final List<UUID> turnOrder = new ArrayList<>();
    public int currentTurnIndex = 0;
    public boolean gameStarted = false;
    public String phase = "play";
    public boolean gameOver = false;
    public UUID winnerId = null;
    public PendingOrder pendingOrder = null;
    public int botDelay = 0;
    public String fx = "";
    public long fxId = 0;
    public String fxMsg = "";

    public boolean reconPending = false;
    public UUID reconActor = null;
    public UUID reconTarget = null;
    public int reconCount = 0;
    public boolean camoPending = false;
    public UUID camoActor = null;
    public UUID camoTarget = null;
    public int camoCount = 0;

    public boolean nukePending = false;
    public CardInstance nukeCard = null;
    public UUID nukeAttacker = null;
    public UUID nukeTarget = null;
    public int nukeTargetSlot = -1;
    public boolean nukeTargetIsOp = false;
    public int nukeEndTick = 0;
    public int nukeTotalTicks = 240;

    public boolean missileActive = false;
    public boolean missileNuke = false;
    public boolean missileHold = false;
    public boolean missileForceFinish = false;
    public double msX, msY, msZ, meX, meY, meZ;
    public float missileProgress = 0f;
    public float missileSpeed = 1f / 400f;
    public UUID ballistixId = null;
    public boolean awaitMissile = false;

    public static ZveroGame get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(ZveroGame::load, ZveroGame::new, DATA_NAME);
    }

    public static ZveroGame load(CompoundTag tag) {
        ZveroGame game = new ZveroGame();
        ListTag deckTag = tag.getList("deck", Tag.TAG_COMPOUND);
        for (int i = 0; i < deckTag.size(); i++) game.deck.add(CardInstance.fromTag(deckTag.getCompound(i)));
        ListTag discardTag = tag.getList("discard", Tag.TAG_COMPOUND);
        for (int i = 0; i < discardTag.size(); i++) game.discard.add(CardInstance.fromTag(discardTag.getCompound(i)));
        ListTag playersTag = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < playersTag.size(); i++) {
            PlayerState state = PlayerState.fromTag(playersTag.getCompound(i));
            game.players.put(state.playerId, state);
        }
        ListTag orderTag = tag.getList("turnOrder", Tag.TAG_COMPOUND);
        for (int i = 0; i < orderTag.size(); i++) game.turnOrder.add(orderTag.getCompound(i).getUUID("uuid"));
        game.currentTurnIndex = tag.getInt("currentTurnIndex");
        game.gameStarted = tag.getBoolean("gameStarted");
        game.phase = tag.getString("phase");
        if (game.phase.isEmpty()) game.phase = "play";
        game.gameOver = tag.getBoolean("gameOver");
        if (tag.contains("winnerId")) game.winnerId = tag.getUUID("winnerId");
        if (tag.contains("pendingOrder")) game.pendingOrder = PendingOrder.fromTag(tag.getCompound("pendingOrder"));
        game.botDelay = tag.getInt("botDelay");
        game.fx = tag.getString("fx");
        game.fxId = tag.getLong("fxId");
        game.fxMsg = tag.getString("fxMsg");
        game.reconPending = tag.getBoolean("reconPending");
        if (tag.contains("reconActor")) game.reconActor = tag.getUUID("reconActor");
        if (tag.contains("reconTarget")) game.reconTarget = tag.getUUID("reconTarget");
        game.reconCount = tag.getInt("reconCount");
        game.camoPending = tag.getBoolean("camoPending");
        if (tag.contains("camoActor")) game.camoActor = tag.getUUID("camoActor");
        if (tag.contains("camoTarget")) game.camoTarget = tag.getUUID("camoTarget");
        game.camoCount = tag.getInt("camoCount");
        game.nukePending = tag.getBoolean("nukePending");
        game.nukeEndTick = tag.getInt("nukeEndTick");
        game.nukeTotalTicks = tag.getInt("nukeTotalTicks");
        if (game.nukeTotalTicks <= 0) game.nukeTotalTicks = 240;
        if (tag.contains("nukeAttacker")) game.nukeAttacker = tag.getUUID("nukeAttacker");
        if (tag.contains("nukeTarget")) game.nukeTarget = tag.getUUID("nukeTarget");
        game.nukeTargetSlot = tag.getInt("nukeTargetSlot");
        game.nukeTargetIsOp = tag.getBoolean("nukeTargetIsOp");
        if (tag.contains("nukeCard")) game.nukeCard = CardInstance.fromTag(tag.getCompound("nukeCard"));
        game.missileActive = tag.getBoolean("missileActive");
        game.missileNuke = tag.getBoolean("missileNuke");
        game.missileHold = tag.getBoolean("missileHold");
        game.missileForceFinish = tag.getBoolean("missileForceFinish");
        game.msX = tag.getDouble("msX");
        game.msY = tag.getDouble("msY");
        game.msZ = tag.getDouble("msZ");
        game.meX = tag.getDouble("meX");
        game.meY = tag.getDouble("meY");
        game.meZ = tag.getDouble("meZ");
        game.missileProgress = tag.getFloat("missileProgress");
        game.missileSpeed = tag.getFloat("missileSpeed");
        if (game.missileSpeed <= 0f) game.missileSpeed = 1f / 400f;
        if (tag.contains("ballistixId")) game.ballistixId = tag.getUUID("ballistixId");
        game.awaitMissile = tag.getBoolean("awaitMissile");
        return game;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag deckTag = new ListTag();
        for (CardInstance card : deck) deckTag.add(card.toTag());
        tag.put("deck", deckTag);
        ListTag discardTag = new ListTag();
        for (CardInstance card : discard) discardTag.add(card.toTag());
        tag.put("discard", discardTag);
        ListTag playersTag = new ListTag();
        for (PlayerState state : players.values()) playersTag.add(state.toTag());
        tag.put("players", playersTag);
        ListTag orderTag = new ListTag();
        for (UUID uuid : turnOrder) {
            CompoundTag t = new CompoundTag();
            t.putUUID("uuid", uuid);
            orderTag.add(t);
        }
        tag.put("turnOrder", orderTag);
        tag.putInt("currentTurnIndex", currentTurnIndex);
        tag.putBoolean("gameStarted", gameStarted);
        tag.putString("phase", phase);
        tag.putBoolean("gameOver", gameOver);
        if (winnerId != null) tag.putUUID("winnerId", winnerId);
        if (pendingOrder != null) tag.put("pendingOrder", pendingOrder.toTag());
        tag.putInt("botDelay", botDelay);
        tag.putString("fx", fx == null ? "" : fx);
        tag.putLong("fxId", fxId);
        tag.putString("fxMsg", fxMsg == null ? "" : fxMsg);
        tag.putBoolean("reconPending", reconPending);
        if (reconActor != null) tag.putUUID("reconActor", reconActor);
        if (reconTarget != null) tag.putUUID("reconTarget", reconTarget);
        tag.putInt("reconCount", reconCount);
        tag.putBoolean("camoPending", camoPending);
        if (camoActor != null) tag.putUUID("camoActor", camoActor);
        if (camoTarget != null) tag.putUUID("camoTarget", camoTarget);
        tag.putInt("camoCount", camoCount);
        tag.putBoolean("nukePending", nukePending);
        tag.putInt("nukeEndTick", nukeEndTick);
        tag.putInt("nukeTotalTicks", nukeTotalTicks);
        if (nukeAttacker != null) tag.putUUID("nukeAttacker", nukeAttacker);
        if (nukeTarget != null) tag.putUUID("nukeTarget", nukeTarget);
        tag.putInt("nukeTargetSlot", nukeTargetSlot);
        tag.putBoolean("nukeTargetIsOp", nukeTargetIsOp);
        if (nukeCard != null) tag.put("nukeCard", nukeCard.toTag());
        tag.putBoolean("missileActive", missileActive);
        tag.putBoolean("missileNuke", missileNuke);
        tag.putBoolean("missileHold", missileHold);
        tag.putBoolean("missileForceFinish", missileForceFinish);
        tag.putDouble("msX", msX);
        tag.putDouble("msY", msY);
        tag.putDouble("msZ", msZ);
        tag.putDouble("meX", meX);
        tag.putDouble("meY", meY);
        tag.putDouble("meZ", meZ);
        tag.putFloat("missileProgress", missileProgress);
        tag.putFloat("missileSpeed", missileSpeed);
        if (ballistixId != null) tag.putUUID("ballistixId", ballistixId);
        tag.putBoolean("awaitMissile", awaitMissile);
        return tag;
    }

    // ================= КОЛОДА =================

    public void buildDeck() {
        deck.clear();
        discard.clear();
        add("action_defense", CardType.ACTION, "defense", AttackColor.NONE, 2, 3);
        add("action_defense", CardType.ACTION, "defense", AttackColor.NONE, 3, 1);
        add("action_defense", CardType.ACTION, "defense", AttackColor.NONE, 4, 1);
        add("action_repair", CardType.ACTION, "repair", AttackColor.NONE, 1, 2);
        add("action_repair", CardType.ACTION, "repair", AttackColor.NONE, 2, 3);
        add("action_recon", CardType.ACTION, "recon", AttackColor.NONE, 2, 4);
        add("action_recon", CardType.ACTION, "recon", AttackColor.NONE, 3, 1);
        add("action_camouflage", CardType.ACTION, "camouflage", AttackColor.NONE, 1, 2);
        add("action_camouflage", CardType.ACTION, "camouflage", AttackColor.NONE, 2, 2);
        add("action_camouflage", CardType.ACTION, "camouflage", AttackColor.NONE, 3, 1);
        add("action_sabotage", CardType.ACTION, "sabotage", AttackColor.NONE, 2, 4);
        add("action_sabotage", CardType.ACTION, "sabotage", AttackColor.NONE, 3, 3);
        add("action_sabotage", CardType.ACTION, "sabotage", AttackColor.NONE, 4, 2);
        add("action_sabotage", CardType.ACTION, "sabotage", AttackColor.NONE, 6, 1);
        add("attack_nuke", CardType.ATTACK, "", AttackColor.NUCLEAR, 0, 5);
        add("reaction_cancel", CardType.REACTION, "cancel", AttackColor.NONE, 0, 5);
        add("reaction_pro", CardType.REACTION, "pro", AttackColor.NONE, 0, 10);
        add("attack_universal", CardType.ATTACK, "", AttackColor.UNIVERSAL, 2, 1);
        add("attack_universal", CardType.ATTACK, "", AttackColor.UNIVERSAL, 3, 1);
        add("attack_universal", CardType.ATTACK, "", AttackColor.UNIVERSAL, 4, 1);
        add("attack_blue", CardType.ATTACK, "", AttackColor.BLUE, 1, 6);
        add("attack_blue", CardType.ATTACK, "", AttackColor.BLUE, 2, 6);
        add("attack_blue", CardType.ATTACK, "", AttackColor.BLUE, 3, 4);
        add("attack_blue", CardType.ATTACK, "", AttackColor.BLUE, 4, 3);
        add("attack_green", CardType.ATTACK, "", AttackColor.GREEN, 1, 6);
        add("attack_green", CardType.ATTACK, "", AttackColor.GREEN, 2, 6);
        add("attack_green", CardType.ATTACK, "", AttackColor.GREEN, 3, 4);
        add("attack_green", CardType.ATTACK, "", AttackColor.GREEN, 4, 3);
        add("attack_red", CardType.ATTACK, "", AttackColor.RED, 1, 6);
        add("attack_red", CardType.ATTACK, "", AttackColor.RED, 2, 6);
        add("attack_red", CardType.ATTACK, "", AttackColor.RED, 3, 4);
        add("attack_red", CardType.ATTACK, "", AttackColor.RED, 4, 3);
        add("operation_provocateur", CardType.OPERATION, "", AttackColor.NONE, 2, 1);
        add("operation_mockingbird", CardType.OPERATION, "", AttackColor.NONE, 2, 1);
        add("operation_spawn", CardType.OPERATION, "", AttackColor.NONE, 2, 1);
        add("operation_phoenix", CardType.OPERATION, "", AttackColor.NONE, 2, 1);
        add("operation_paw", CardType.OPERATION, "", AttackColor.NONE, 2, 1);
        add("operation_junkyard", CardType.OPERATION, "", AttackColor.NONE, 0, 1);
        add("operation_paths", CardType.OPERATION, "", AttackColor.NONE, 2, 1);
        add("operation_trap", CardType.OPERATION, "", AttackColor.NONE, 2, 1);
        add("operation_stoat", CardType.OPERATION, "", AttackColor.NONE, 2, 1);
        add("operation_ratking", CardType.OPERATION, "", AttackColor.NONE, 2, 1);
        Collections.shuffle(deck);
        setDirty();
    }

    private void add(String cardId, CardType type, String subType, AttackColor color, int value, int count) {
        for (int i = 0; i < count; i++) deck.add(new CardInstance(cardId, type, subType, color, value));
    }

    public CardInstance draw() {
        if (deck.isEmpty()) {
            if (discard.isEmpty()) return null;
            deck.addAll(discard);
            discard.clear();
            Collections.shuffle(deck);
        }
        CardInstance card = deck.remove(deck.size() - 1);
        setDirty();
        return card;
    }

    // ================= ИГРА =================

    public void startGame(ServerLevel level) {
        players.clear();
        turnOrder.clear();
        currentTurnIndex = 0;
        pendingOrder = null;
        botDelay = 100;
        fx = "";
        fxMsg = "";
        reconPending = false;
        reconActor = null;
        reconTarget = null;
        reconCount = 0;
        camoPending = false;
        camoActor = null;
        camoTarget = null;
        camoCount = 0;
        nukePending = false;
        nukeCard = null;
        nukeAttacker = null;
        nukeTarget = null;
        nukeTargetSlot = -1;
        nukeTargetIsOp = false;
        missileActive = false;
        awaitMissile = false;
        ballistixId = null;
        gameOver = false;
        winnerId = null;
        phase = "faction";
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            PlayerState state = new PlayerState(player.getUUID(), player.getName().getString());
            players.put(state.playerId, state);
            turnOrder.add(state.playerId);
            for (int i = 0; i < 5; i++) {
                CardInstance card = draw();
                if (card != null) state.hand.add(card);
            }
            generateUnassigned(state);
        }
        gameStarted = true;
        ArenaManager.createArena(level, this, 32);
        setDirty();
        level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(
                "🚩 Фаза выбора фракции: выбери в планшете или /zvero faction <1-5>."), false);
    }

    public PlayerState addBot(ServerLevel level) {
        UUID botId = UUID.randomUUID();
        String name = "Bot_" + players.size();
        PlayerState bot = new PlayerState(botId, name);
        bot.isBot = true;
        players.put(botId, bot);
        turnOrder.add(botId);
        for (int i = 0; i < 5; i++) {
            CardInstance card = draw();
            if (card != null) bot.hand.add(card);
        }
        generateUnassigned(bot);
        if (phase.equals("faction")) bot.faction = 1 + (int) (Math.random() * Factions.COUNT);
        if (phase.equals("placement") || phase.equals("play")) {
            doRandomPlacement(bot);
            bot.placed = true;
        }
        if (gameStarted) {
            ArenaManager.createArena(level, this, 32);
        }
        setDirty();
        return bot;
    }

    private void generateUnassigned(PlayerState state) {
        state.territories.clear();
        for (int i = 0; i < 10; i++) state.territories.add(new TerritorySlot(state.playerId, i, TerritoryType.FREE));
        state.placed = false;
    }

    // ================= ФРАКЦИИ =================

    public String chooseFaction(ServerLevel level, PlayerState p, int id) {
        if (!phase.equals("faction")) return "Выбор фракции завершён.";
        if (id < 1 || id > Factions.COUNT) return null;
        p.faction = id;
        setDirty();
        ServerPlayer sp = level.getServer().getPlayerList().getPlayer(p.playerId);
        if (sp != null && p.spawnPos != null) {
            sp.teleportTo(p.spawnPos.getX() + 0.5, p.spawnPos.getY(), p.spawnPos.getZ() + 0.5);
        }
        return "🚩 " + p.name + " выбирает фракцию: " + Factions.name(id) + ".";
    }

    public void checkAllFactions(ServerLevel level) {
        if (!phase.equals("faction")) return;
        for (PlayerState p : players.values()) if (p.faction == 0) return;
        phase = "placement";
        setDirty();
        level.getServer().getPlayerList().broadcastSystemMessage(
                Component.literal("✅ Все выбрали фракции — фаза размещения территорий!"), false);
    }

    public int[] factionCounts() {
        int[] c = new int[Factions.COUNT + 1];
        for (PlayerState p : players.values()) if (p.faction >= 1 && p.faction <= Factions.COUNT) c[p.faction]++;
        return c;
    }

    // ================= РАЗМЕЩЕНИЕ =================

    private static final TerritoryType[] OBJECT_ORDER = {
            TerritoryType.HQ, TerritoryType.MILITARY_BASE, TerritoryType.RADIO_CENTER,
            TerritoryType.INTEL_BUREAU, TerritoryType.SUPPLY_BASE
    };

    public String applyPlacement(ServerLevel level, PlayerState p, List<Integer> slots) {
        if (p.placed) return "Ты уже расставил территории.";
        if (slots.size() != 5) return null;
        for (int i = 0; i < 5; i++) {
            int s = slots.get(i);
            if (s < 0 || s > 9) return null;
            for (int j = 0; j < 5; j++) if (i != j && slots.get(i) == slots.get(j)) return null;
        }
        for (TerritorySlot slot : p.territories) setSlotType(slot, TerritoryType.FREE);
        for (int i = 0; i < 5; i++) setSlotType(p.territories.get(slots.get(i)), OBJECT_ORDER[i]);
        p.placed = true;
        setDirty();
        checkAllPlaced(level);
        return " " + p.name + " расставил территории.";
    }

    public void doRandomPlacement(PlayerState p) {
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < 10; i++) all.add(i);
        Collections.shuffle(all);
        for (TerritorySlot slot : p.territories) setSlotType(slot, TerritoryType.FREE);
        for (int i = 0; i < 5; i++) setSlotType(p.territories.get(all.get(i)), OBJECT_ORDER[i]);
        p.placed = true;
        setDirty();
    }

    private void setSlotType(TerritorySlot slot, TerritoryType type) {
        slot.type = type;
        slot.maxHp = type.getMaxHp();
        slot.currentHp = type.getMaxHp();
        slot.revealed = false;
        slot.destroyed = false;
        slot.damageCards.clear();
        slot.shields.clear();
    }

    public void checkAllPlaced(ServerLevel level) {
        if (!phase.equals("placement")) return;
        for (PlayerState p : players.values()) if (!p.placed) return;
        phase = "play";
        botDelay = 100;
        startTurn();
        setDirty();
        boolean needArena = false;
        for (PlayerState p : players.values()) {
            for (TerritorySlot s : p.territories) {
                if (s.visualPos == null) needArena = true;
            }
        }
        if (needArena) ArenaManager.createArena(level, this, 32);
        PlayerState first = getCurrentPlayer();
        String firstName = first == null ? "?" : first.name;
        level.getServer().getPlayerList().broadcastSystemMessage(
                Component.literal("✅ Все расставили базы — игра началась! Первый ход: " + firstName), false);
    }

    public PlayerState getPlayer(UUID uuid) { return players.get(uuid); }

    public PlayerState getPlayerByName(String name) {
        for (PlayerState state : players.values()) if (state.name.equalsIgnoreCase(name)) return state;
        return null;
    }

    public OperationState getOperation(PlayerState p, int index) {
        if (p == null || index < 0 || index >= p.operations.size()) return null;
        return p.operations.get(index);
    }

    public TerritorySlot getTerritory(PlayerState p, int index) {
        if (p == null || index < 0 || index >= p.territories.size()) return null;
        return p.territories.get(index);
    }

    public boolean hasActiveOperation(PlayerState p, String opId) {
        for (OperationState op : p.operations) if (op.operationId.equals(opId)) return true;
        return false;
    }

    public OperationState getTauntOp(PlayerState p) {
        for (OperationState op : p.operations) if (op.operationId.equals("operation_provocateur")) return op;
        return null;
    }

    public boolean hasPaths(PlayerState p) { return hasActiveOperation(p, "operation_paths"); }

    public int getHandCap(PlayerState p) { return hasActiveOperation(p, "operation_paw") ? 6 : 5; }

    public boolean canPlayCard(PlayerState p, CardInstance card) {
        switch (card.type) {
            case ACTION: {
                TerritoryType base = Operations.baseForAction(card.subType);
                return base == null || p.hasAliveObject(base);
            }
            case ATTACK: {
                if ("attack_nuke".equals(card.cardId)) return p.hasAliveObject(TerritoryType.HQ);
                return true;
            }
            case OPERATION: {
                TerritoryType base = Operations.baseForOp(card.cardId);
                return base == null || p.hasAliveObject(base);
            }
            default: return true;
        }
    }

    // ================= ХОДЫ =================

    public PlayerState getCurrentPlayer() {
        if (turnOrder.isEmpty()) return null;
        return players.get(turnOrder.get(currentTurnIndex));
    }

    public void drawUpToCap(PlayerState state) {
        int cap = getHandCap(state);
        while (state.hand.size() < cap) {
            CardInstance card = draw();
            if (card == null) break;
            state.hand.add(card);
        }
    }

    public void startTurn() {
        PlayerState current = getCurrentPlayer();
        if (current == null) return;
        current.usedOrderThisTurn = false;
        for (OperationState op : current.operations) op.used = false;
        drawUpToCap(current);
        setDirty();
    }

    public void passTurn() {
        if (turnOrder.isEmpty()) return;
        currentTurnIndex = (currentTurnIndex + 1) % turnOrder.size();
        int guard = 0;
        while (guard < turnOrder.size()) {
            PlayerState p = players.get(turnOrder.get(currentTurnIndex));
            if (!p.eliminated) break;
            currentTurnIndex = (currentTurnIndex + 1) % turnOrder.size();
            guard++;
        }
        botDelay = 100;
        startTurn();
        setDirty();
    }

    public void checkGameOver(ServerLevel level) {
        if (gameOver || !gameStarted) return;
        List<PlayerState> alive = new ArrayList<>();
        for (PlayerState p : players.values()) if (!p.eliminated) alive.add(p);
        if (alive.size() <= 1) {
            gameOver = true;
            winnerId = alive.size() == 1 ? alive.get(0).playerId : null;
            setDirty();
            String name = winnerId != null ? players.get(winnerId).name : "—";
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal("🏆 ИГРА ОКОНЧЕНА! Победитель: " + name), false);
        }
    }

    // ================= ПРИКАЗЫ И РЕАКЦИИ =================

    public void startOrder(ServerLevel level, PlayerState attacker, CardInstance card, String kind,
                           PlayerState targetPlayer, TargetRef ref, List<Integer> extraSlots) {
        PendingOrder order = new PendingOrder();
        order.attackerId = attacker.playerId;
        order.card = card;
        order.orderKind = kind;
        order.targetPlayerId = targetPlayer.playerId;
        order.targetSlot = ref == null ? 0 : ref.index;
        order.targetIsOp = ref != null && ref.isOp;
        if (extraSlots != null) order.extraSlots.addAll(extraSlots);
        pendingOrder = order;
        setDirty();
        if (kind.equals("attack")) fx = "launch";
        else fx = "action_" + (card.subType == null ? "" : card.subType);
        fxId++;

        if (kind.equals("attack") && card.color == AttackColor.NUCLEAR) {
            pendingOrder = null;
            nukePending = true;
            nukeCard = card;
            nukeAttacker = attacker.playerId;
            nukeTarget = targetPlayer.playerId;
            nukeTargetSlot = ref == null ? -1 : ref.index;
            nukeTargetIsOp = ref != null && ref.isOp;
            nukeEndTick = level.getServer().getTickCount() + nukeTotalTicks;
            setDirty();
            int nukeSeconds = Math.max(1, Math.round(nukeTotalTicks / 20f));
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(
                    "☢ ВНИМАНИЕ: тактический ядерный удар по цели игрока " + targetPlayer.name + "! Прилёт через " + nukeSeconds + " секунд."), false);
            playSiren(level);
            spawnMissile(level, attacker, targetPlayer, ref, true, nukeTotalTicks, false);
            return;
        }
        if (kind.equals("attack")) spawnMissile(level, attacker, targetPlayer, ref, false, REACTION_TIMEOUT_TICKS, true);

        order.reactionQueue.addAll(buildReactionQueue(targetPlayer.playerId, attacker.playerId));
        if (order.reactionQueue.isEmpty()) {
            if (kind.equals("attack")) queueResolve(level);
            else resolveOrder(level);
        } else {
            order.queueIndex = 0;
            order.deadlineTick = level.getServer().getTickCount() + REACTION_TIMEOUT_TICKS;
            order.startTick = level.getServer().getTickCount();
            setDirty();
            announceReaction(level);
        }
    }

    private List<UUID> buildReactionQueue(UUID firstId, UUID attackerId) {
        List<UUID> queue = new ArrayList<>();
        int start = turnOrder.indexOf(firstId);
        if (start < 0) start = 0;
        for (int i = 0; i < turnOrder.size(); i++) {
            UUID id = turnOrder.get((start + i) % turnOrder.size());
            if (id.equals(attackerId)) continue;
            PlayerState p = players.get(id);
            if (p == null || p.eliminated) continue;
            queue.add(id);
        }
        return queue;
    }

    public void announceReaction(ServerLevel level) {
        if (pendingOrder == null || pendingOrder.reactionQueue.isEmpty()) return;
        UUID reactorId = pendingOrder.reactionQueue.get(pendingOrder.queueIndex);
        PlayerState reactor = players.get(reactorId);
        if (reactor == null) { advanceReaction(level); return; }
        String needed = pendingOrder.orderKind.equals("attack") ? "ПРО" : "Отмена действия";
        level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(
                "⏳ Окно реакции: " + reactor.name + ", можешь сыграть \"" + needed + "\" (/zvero react <номер> или /zvero react pass). 20 секунд."), false);
    }

    public boolean canReactWith(CardInstance card) {
        if (pendingOrder == null) return false;
        if (card.type != CardType.REACTION) return false;
        if (pendingOrder.orderKind.equals("attack")) return card.subType.equals("pro");
        if (pendingOrder.orderKind.equals("action")) return card.subType.equals("cancel");
        return false;
    }

    public void resolveReaction(ServerLevel level, PlayerState reactor, CardInstance reactionCard) {
        PendingOrder order = pendingOrder;
        pendingOrder = null;
        discard.add(order.card);
        discard.add(reactionCard);
        setDirty();
        fx = "intercept";
        fxId++;
        fxMsg = "🛡 Приказ отменён!";
        tryLaunchSAM(level, reactor, ballistixId);
        ballistixId = null;
        PlayerState attacker = players.get(order.attackerId);
        String attackerName = attacker == null ? "?" : attacker.name;
        level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(
                "🛡 " + reactor.name + " реагирует картой \"" + reactionCard.getDisplayName() + "\". Приказ игрока " + attackerName + " ОТМЕНЁН!"), false);
        finishOrder(level);
    }

    public void advanceReaction(ServerLevel level) {
        if (pendingOrder == null) return;
        pendingOrder.queueIndex++;
        if (pendingOrder.queueIndex >= pendingOrder.reactionQueue.size()) {
            missileAccelerate(level);
            if (pendingOrder.orderKind.equals("attack")) queueResolve(level);
            else resolveOrder(level);
        } else {
            missileAccelerate(level);
            pendingOrder.deadlineTick = level.getServer().getTickCount() + REACTION_TIMEOUT_TICKS;
            pendingOrder.startTick = level.getServer().getTickCount();
            setDirty();
            announceReaction(level);
        }
    }

    public void resolveOrder(ServerLevel level) {
        PendingOrder order = pendingOrder;
        pendingOrder = null;
        PlayerState attacker = players.get(order.attackerId);
        PlayerState targetPlayer = players.get(order.targetPlayerId);
        if (attacker != null && targetPlayer != null) {
            TargetRef ref = new TargetRef(order.targetIsOp, order.targetSlot);
            if (order.orderKind.equals("attack")) {
                String message = resolveAttack(attacker, order.card, targetPlayer, ref);
                level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(message), false);
                if (order.card.color != AttackColor.NUCLEAR) {
                    fx = "impact";
                    fxId++;
                }
                fxMsg = message;
                missileFinish(level);
            } else {
                String message = resolveAction(attacker, targetPlayer, order, ref);
                level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(message), false);
                fx = "done";
                fxId++;
                fxMsg = message;
            }
            if (checkElimination(targetPlayer)) {
                level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(
                        "§4Игрок " + targetPlayer.name + " потерял все военные объекты и выбывает из игры!"), false);
            }
            checkGameOver(level);
        } else {
            discard.add(order.card);
        }
        setDirty();
        if (!reconPending && !camoPending) finishOrder(level);
    }

    public void finishOrder(ServerLevel level) {
        passTurn();
        PlayerState next = getCurrentPlayer();
        String nextName = next == null ? "?" : next.name;
        level.getServer().getPlayerList().broadcastSystemMessage(Component.literal("§eХод переходит к: " + nextName), false);
    }
    private void playSiren(ServerLevel level) {
        for (ServerPlayer sp : level.getServer().getPlayerList().getPlayers()) {
            sp.playSound(ModSounds.AIR_RAID.get(), 2.0f, 1f);
        }
    }
    private void stopSiren(ServerLevel level) {
        for (ServerPlayer sp : level.getServer().getPlayerList().getPlayers()) {
            sp.connection.send(new ClientboundStopSoundPacket(
                    ModSounds.AIR_RAID.get().getLocation(), net.minecraft.sounds.SoundSource.HOSTILE));
        }
    }

    // ================= ТИК =================

    public void tick(ServerLevel level) {
        if (!gameStarted || gameOver) return;
        if (phase.equals("faction")) {
            for (PlayerState p : players.values()) if (p.isBot && p.faction == 0) p.faction = 1 + level.getRandom().nextInt(Factions.COUNT);
            checkAllFactions(level);
            return;
        }
        if (phase.equals("placement")) {
            for (PlayerState p : players.values()) if (p.isBot && !p.placed) doRandomPlacement(p);
            checkAllPlaced(level);
            return;
        }
        long now = level.getServer().getTickCount();
        if (nukePending) {
            boolean missileDone = ballistixId == null || BallistixBridge.isGone(level, ballistixId);
            if ((now >= nukeEndTick && missileDone) || now >= nukeEndTick + 600) {
                ballistixId = null;
                stopSiren(level);
                resolveNuke(level);
            }
            return;
        }
        if (awaitMissile) {
            if (ballistixId == null || BallistixBridge.isGone(level, ballistixId)) {
                awaitMissile = false;
                ballistixId = null;
                resolveOrder(level);
            }
            return;
        }
        if (reconPending || camoPending) return;
        if (missileActive) {
            float cap = missileHold ? 0.9f : 1f;
            missileProgress = Math.min(cap, missileProgress + missileSpeed);
            boolean done = false;
            if (!missileHold && missileProgress >= 1f) done = true;
            if (missileHold && missileProgress >= 0.9f && missileForceFinish) { missileProgress = 1f; done = true; }
            if (done) {
                boomAt(level, missilePosFor(1f), missileNuke);
                missileActive = false;
            } else {
                Vec3 p = missilePosFor(missileProgress);
                level.sendParticles(missileNuke ? ParticleTypes.CRIT : ParticleTypes.FLAME, p.x, p.y, p.z, missileNuke ? 12 : 6, 0.2, 0.2, 0.2, 0.03);
                level.sendParticles(ParticleTypes.SMOKE, p.x, p.y - 0.2, p.z, 4, 0.1, 0.1, 0.1, 0.01);
            }
        }
        if (pendingOrder != null) {
            if (pendingOrder.reactionQueue.isEmpty() || pendingOrder.queueIndex < 0 || pendingOrder.queueIndex >= pendingOrder.reactionQueue.size()) {
                if (pendingOrder.orderKind.equals("attack")) queueResolve(level);
                else resolveOrder(level);
                return;
            }
            UUID reactorId = pendingOrder.reactionQueue.get(pendingOrder.queueIndex);
            PlayerState reactor = players.get(reactorId);
            if (reactor != null && reactor.isBot) {
                if (now >= pendingOrder.startTick + 40) botReact(level, reactor);
            } else if (now >= pendingOrder.deadlineTick) {
                advanceReaction(level);
            }
            return;
        }
        PlayerState current = getCurrentPlayer();
        if (current != null && current.isBot && !current.usedOrderThisTurn) {
            if (botDelay > 0) botDelay--;
            else { botDelay = 100; botAct(level, current); }
        }
    }

    private boolean allied(PlayerState a, PlayerState b) {
        return a.faction != 0 && a.faction == b.faction;
    }

    private void botReact(ServerLevel level, PlayerState bot) {
        PendingOrder order = pendingOrder;
        CardInstance react = null;
        if (order.orderKind.equals("attack")) {
            PlayerState attacker = players.get(order.attackerId);
            if (attacker == null || !allied(bot, attacker)) {
                for (CardInstance c : bot.hand) {
                    if (c.type == CardType.REACTION && c.subType.equals("pro")) { react = c; break; }
                }
            }
        } else {
            PlayerState actor = players.get(order.attackerId);
            boolean enemy = actor == null || !allied(bot, actor);
            boolean affectsMe = order.targetPlayerId.equals(bot.playerId);
            if (enemy || affectsMe) {
                for (CardInstance c : bot.hand) {
                    if (c.type == CardType.REACTION && c.subType.equals("cancel")) { react = c; break; }
                }
            }
        }
        if (react != null) { bot.hand.remove(react); resolveReaction(level, bot, react); }
        else advanceReaction(level);
    }

    private void botAct(ServerLevel level, PlayerState bot) {
        if (bot.usedOrderThisTurn) return;
        for (int i = 0; i < bot.hand.size(); i++) {
            CardInstance c = bot.hand.get(i);
            if (c.type != CardType.ATTACK || !canPlayCard(bot, c)) continue;
            List<PlayerState> enemies = aliveEnemiesOf(bot);
            if (enemies.isEmpty()) break;
            PlayerState target = enemies.get(level.getRandom().nextInt(enemies.size()));
            OperationState taunt = getTauntOp(target);
            if (taunt != null) {
                bot.hand.remove(i); bot.usedOrderThisTurn = true; setDirty();
                startOrder(level, bot, c, "attack", target, new TargetRef(true, target.operations.indexOf(taunt)), null);
                return;
            }
            List<TerritorySlot> aliveSlots = new ArrayList<>();
            for (TerritorySlot t : target.territories) if (!t.destroyed) aliveSlots.add(t);
            if (!aliveSlots.isEmpty()) {
                TerritorySlot slot = aliveSlots.get(level.getRandom().nextInt(aliveSlots.size()));
                bot.hand.remove(i); bot.usedOrderThisTurn = true; setDirty();
                startOrder(level, bot, c, "attack", target, new TargetRef(false, slot.slotIndex), null);
                return;
            }
            break;
        }
        for (int i = 0; i < bot.hand.size(); i++) {
            CardInstance c = bot.hand.get(i);
            if (!c.subType.equals("sabotage") || !canPlayCard(bot, c)) continue;
            for (PlayerState e : aliveEnemiesOf(bot)) for (TerritorySlot t : e.territories) {
                if (t.revealed && !t.destroyed && t.type.isMilitaryObject()) {
                    bot.hand.remove(i); bot.usedOrderThisTurn = true; setDirty();
                    startOrder(level, bot, c, "action", e, new TargetRef(false, t.slotIndex), null);
                    return;
                }
            }
        }
        for (int i = 0; i < bot.hand.size(); i++) {
            CardInstance c = bot.hand.get(i);
            if (!c.subType.equals("recon") || !canPlayCard(bot, c)) continue;
            for (PlayerState e : aliveEnemiesOf(bot)) {
                boolean hasHidden = false;
                for (TerritorySlot t : e.territories) if (!t.revealed && !t.destroyed) hasHidden = true;
                if (hasHidden && !hasPaths(e)) {
                    bot.hand.remove(i); bot.usedOrderThisTurn = true; setDirty();
                    startOrder(level, bot, c, "action", e, new TargetRef(false, 0), null);
                    return;
                }
            }
        }
        for (int i = 0; i < bot.hand.size(); i++) {
            CardInstance c = bot.hand.get(i);
            if (!c.subType.equals("repair") || !canPlayCard(bot, c)) continue;
            for (TerritorySlot t : bot.territories) {
                if (t.revealed && !t.destroyed && !t.damageCards.isEmpty()) {
                    bot.hand.remove(i); bot.usedOrderThisTurn = true; setDirty();
                    startOrder(level, bot, c, "action", bot, new TargetRef(false, t.slotIndex), null);
                    return;
                }
            }
        }
        for (int i = 0; i < bot.hand.size(); i++) {
            CardInstance c = bot.hand.get(i);
            if (!c.subType.equals("defense") || !canPlayCard(bot, c)) continue;
            for (TerritorySlot t : bot.territories) {
                if (!t.destroyed && t.type.isMilitaryObject() && t.shields.isEmpty()) {
                    bot.hand.remove(i); bot.usedOrderThisTurn = true; setDirty();
                    startOrder(level, bot, c, "action", bot, new TargetRef(false, t.slotIndex), null);
                    return;
                }
            }
        }
        for (int i = 0; i < bot.hand.size(); i++) {
            CardInstance c = bot.hand.get(i);
            if (c.type != CardType.OPERATION || c.cardId.equals("operation_junkyard")) continue;
            if (bot.operations.size() >= 2 || !canPlayCard(bot, c)) continue;
            bot.hand.remove(i); bot.usedOrderThisTurn = true; setDirty();
            String msg = initiateOperation(bot, c, -1);
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
            finishOrder(level);
            return;
        }
        for (OperationState op : bot.operations) {
            if (op.used) continue;
            String id = op.operationId;
            if (id.equals("operation_ratking")) {
                List<PlayerState> enemies = aliveEnemiesOf(bot);
                if (!enemies.isEmpty()) {
                    PlayerState e = enemies.get(level.getRandom().nextInt(enemies.size()));
                    String msg = useOperation(level, bot, op, e, null, -1);
                    if (msg != null) { level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(msg), false); return; }
                }
            } else if (id.equals("operation_spawn")) {
                if (!bot.hand.isEmpty()) {
                    String msg = useOperation(level, bot, op, bot, null, 1);
                    if (msg != null) { level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(msg), false); return; }
                }
            } else if (id.equals("operation_trap")) {
                for (PlayerState e : aliveEnemiesOf(bot)) if (!e.operations.isEmpty()) {
                    String msg = useOperation(level, bot, op, e, new TargetRef(true, 0), -1);
                    if (msg != null) { level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(msg), false); return; }
                }
            } else if (id.equals("operation_phoenix")) {
                for (TerritorySlot t : bot.territories) {
                    if (!t.destroyed && !t.damageCards.isEmpty()) {
                        String msg = useOperation(level, bot, op, bot, new TargetRef(false, t.slotIndex), -1);
                        if (msg != null) { level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(msg), false); return; }
                    }
                }
                for (PlayerState ally : aliveAlliesOf(bot)) for (TerritorySlot t : ally.territories) {
                    if (!t.destroyed && !t.damageCards.isEmpty()) {
                        String msg = useOperation(level, bot, op, ally, new TargetRef(false, t.slotIndex), -1);
                        if (msg != null) { level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(msg), false); return; }
                    }
                }
            }
        }
        if (!bot.hand.isEmpty()) {
            CardInstance card = bot.hand.remove(0);
            discard.add(card);
            bot.usedOrderThisTurn = true;
            setDirty();
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal("🤖 " + bot.name + " утилизирует карту."), false);
            finishOrder(level);
        } else finishOrder(level);
    }

    private List<PlayerState> aliveEnemiesOf(PlayerState p) {
        List<PlayerState> enemies = new ArrayList<>();
        List<PlayerState> others = new ArrayList<>();
        for (PlayerState other : players.values()) {
            if (other.eliminated || other.playerId.equals(p.playerId)) continue;
            others.add(other);
            if (!allied(p, other)) enemies.add(other);
        }
        return enemies.isEmpty() ? others : enemies;
    }

    private List<PlayerState> aliveAlliesOf(PlayerState p) {
        List<PlayerState> allies = new ArrayList<>();
        for (PlayerState other : players.values()) {
            if (!other.eliminated && !other.playerId.equals(p.playerId) && allied(p, other)) allies.add(other);
        }
        return allies;
    }

    // ================= ОПЕРАЦИИ =================

    public String initiateOperation(PlayerState player, CardInstance card, int dropIndex) {
        if (player.operations.size() >= 2) {
            if (dropIndex < 0 || dropIndex >= player.operations.size()) return null;
            OperationState dropped = player.operations.remove(dropIndex);
            discardOperationCards(dropped);
            discard.add(new CardInstance(dropped.operationId, CardType.OPERATION, "", AttackColor.NONE, dropped.maxResistance));
        }
        OperationState op = new OperationState(card.cardId, player.playerId);
        player.operations.add(op);
        setDirty();
        return "🎖 " + player.name + " инициирует операцию " + op.getName() + ".";
    }

    public void discardOperationCards(OperationState op) {
        for (CardInstance c : op.damageCards) discard.add(c);
        op.damageCards.clear();
        for (CardInstance s : op.shields) {
            for (CardInstance c : s.damageCards) discard.add(c);
            discard.add(s);
        }
        op.shields.clear();
        if (op.stashed != null) { discard.add(op.stashed); op.stashed = null; }
    }

    public void destroyOperation(PlayerState owner, OperationState op) {
        owner.operations.remove(op);
        discardOperationCards(op);
        discard.add(new CardInstance(op.operationId, CardType.OPERATION, "", AttackColor.NONE, op.maxResistance));
        setDirty();
    }

    public String useOperation(ServerLevel level, PlayerState player, OperationState op,
                               PlayerState targetPlayer, TargetRef ref, int handSlot) {
        if (op.used || Operations.isPassive(op.operationId)) return null;
        String msg = applyOpEffect(level, player, op, op.operationId, targetPlayer, ref, handSlot, false);
        if (msg != null) { op.used = true; setDirty(); }
        return msg;
    }

    private String applyOpEffect(ServerLevel level, PlayerState player, OperationState self, String opId,
                                 PlayerState targetPlayer, TargetRef ref, int handSlot, boolean auto) {
        switch (opId) {
            case "operation_spawn": {
                if (handSlot >= 1 && handSlot <= player.hand.size()) {
                    CardInstance c = player.hand.remove(handSlot - 1);
                    discard.add(c);
                    CardInstance d = draw();
                    if (d != null) player.hand.add(d);
                    return "🐣 «Нерест»: " + player.name + " сбрасывает карту и добирает новую.";
                }
                if (auto && !player.hand.isEmpty()) {
                    CardInstance c = player.hand.remove(level.getRandom().nextInt(player.hand.size()));
                    discard.add(c);
                    CardInstance d = draw();
                    if (d != null) player.hand.add(d);
                    return "🐣 «Нерест» (копия): случайный сброс и добор.";
                }
                return null;
            }
            case "operation_phoenix": {
                if (targetPlayer != null && ref != null) {
                    List<CardInstance> dmg = findDamage(targetPlayer, ref);
                    if (dmg != null && !dmg.isEmpty()) {
                        CardInstance c = dmg.remove(dmg.size() - 1);
                        healTarget(targetPlayer, ref, c.effectiveDamage);
                        discard.add(c);
                        return "🔥 «Феникс»: снята карта атаки с цели игрока " + targetPlayer.name + ".";
                    }
                    return null;
                }
                if (auto) {
                    for (PlayerState p : players.values()) for (TerritorySlot t : p.territories) {
                        if (!t.damageCards.isEmpty()) {
                            CardInstance c = t.damageCards.remove(t.damageCards.size() - 1);
                            t.currentHp = Math.min(t.maxHp, t.currentHp + c.effectiveDamage);
                            discard.add(c);
                            return "🔥 «Феникс» (копия): снята карта атаки.";
                        }
                    }
                }
                return null;
            }
            case "operation_trap": {
                if (targetPlayer != null && ref != null && ref.isOp) {
                    OperationState victim = getOperation(targetPlayer, ref.index);
                    if (victim != null && victim != self) {
                        String name = victim.getName();
                        destroyOperation(targetPlayer, victim);
                        return "🪤 «Капкан»: операция " + name + " игрока " + targetPlayer.name + " отправлена в сброс!";
                    }
                    return null;
                }
                if (auto) {
                    for (PlayerState p : players.values()) for (OperationState o : p.operations) {
                        if (o != self) {
                            String name = o.getName();
                            destroyOperation(p, o);
                            return "🪤 «Капкан» (копия): операция " + name + " в сбросе.";
                        }
                    }
                }
                return null;
            }
            case "operation_ratking": {
                if (targetPlayer != null && !targetPlayer.hand.isEmpty()) {
                    CardInstance c = targetPlayer.hand.remove(level.getRandom().nextInt(targetPlayer.hand.size()));
                    discard.add(c);
                    return "🐀 «Крысиный король»: вслепую вытянута карта у " + targetPlayer.name + " и отправлена в сброс.";
                }
                if (auto) {
                    for (PlayerState e : aliveEnemiesOf(player)) if (!e.hand.isEmpty()) {
                        CardInstance c = e.hand.remove(level.getRandom().nextInt(e.hand.size()));
                        discard.add(c);
                        return "🐀 «Крысиный король» (копия): карта у " + e.name + " в сбросе.";
                    }
                }
                return null;
            }
            case "operation_stoat": {
                if (handSlot >= 1 && handSlot <= player.hand.size()) {
                    if (self.stashed != null) discard.add(self.stashed);
                    self.stashed = player.hand.remove(handSlot - 1);
                    return "🐾 «Сонный горностай»: карта выложена втёмную на операцию.";
                }
                return null;
            }
            case "operation_mockingbird": {
                if (targetPlayer != null && ref != null && ref.isOp) {
                    OperationState copy = getOperation(targetPlayer, ref.index);
                    if (copy == null || copy == self || copy.operationId.equals("operation_mockingbird")
                            || Operations.isPassive(copy.operationId) || copy.operationId.equals("operation_stoat")) return null;
                    String msg = applyOpEffect(level, player, self, copy.operationId, targetPlayer, null, -1, true);
                    if (msg != null) return "🦜 «Пересмешник» копирует " + copy.getName() + ": " + msg;
                }
                return null;
            }
            default: return null;
        }
    }

    private List<CardInstance> findDamage(PlayerState p, TargetRef ref) {
        if (ref.isOp) {
            OperationState op = getOperation(p, ref.index);
            return op == null ? null : op.damageCards;
        }
        TerritorySlot t = getTerritory(p, ref.index);
        return t == null ? null : t.damageCards;
    }

    private void healTarget(PlayerState p, TargetRef ref, int amount) {
        if (ref.isOp) {
            OperationState op = getOperation(p, ref.index);
            if (op != null) op.currentResistance = Math.min(op.maxResistance, op.currentResistance + amount);
        } else {
            TerritorySlot t = getTerritory(p, ref.index);
            if (t != null) t.currentHp = Math.min(t.maxHp, t.currentHp + amount);
        }
    }

    public String applyReconPick(ServerLevel level, PlayerState actor, List<Integer> slots) {
        if (!reconPending || !actor.playerId.equals(reconActor)) return null;
        PlayerState target = getPlayer(reconTarget);
        if (target == null) { reconPending = false; return null; }
        StringBuilder sb = new StringBuilder();
        int picked = 0;
        for (int idx : slots) {
            if (picked >= reconCount) break;
            TerritorySlot t = getTerritory(target, idx);
            if (t != null && !t.revealed && !t.destroyed) {
                t.revealed = true;
                picked++;
                if (sb.length() > 0) sb.append(", ");
                sb.append("#").append(t.slotIndex + 1).append(" (").append(t.type.getDisplayName()).append(")");
            }
        }
        reconPending = false;
        setDirty();
        finishOrder(level);
        return "🔍 Разведка " + actor.name + " против " + target.name + ": раскрыты " + sb + ".";
    }

    public String applyCamoEdit(ServerLevel level, PlayerState actor, List<Integer> hideSlots, List<Integer> perm, boolean randomize) {
        if (!camoPending || !actor.playerId.equals(camoActor)) return null;
        PlayerState target = getPlayer(camoTarget);
        if (target == null) { camoPending = false; return null; }
        int hiddenCount = 0;
        for (int idx : hideSlots) {
            if (hiddenCount >= camoCount) break;
            TerritorySlot t = getTerritory(target, idx);
            if (t != null && t.revealed && !t.destroyed) { hideTerritory(t); hiddenCount++; }
        }
        List<TerritorySlot> hidden = new ArrayList<>();
        for (TerritorySlot t : target.territories) if (!t.revealed && !t.destroyed) hidden.add(t);
        if (randomize) {
            List<TerritoryType> types = new ArrayList<>();
            for (TerritorySlot t : hidden) types.add(t.type);
            Collections.shuffle(types);
            for (int i = 0; i < hidden.size(); i++) { hidden.get(i).type = types.get(i); refreshHp(hidden.get(i)); }
        } else if (perm != null && perm.size() == hidden.size()) {
            boolean ok = true;
            boolean[] used = new boolean[hidden.size()];
            for (int v : perm) { if (v < 0 || v >= hidden.size() || used[v]) { ok = false; break; } used[v] = true; }
            if (ok) {
                List<TerritoryType> old = new ArrayList<>();
                for (TerritorySlot t : hidden) old.add(t.type);
                for (int i = 0; i < hidden.size(); i++) { hidden.get(i).type = old.get(perm.get(i)); refreshHp(hidden.get(i)); }
            }
        }
        camoPending = false;
        setDirty();
        finishOrder(level);
        return "🌀 Маскировка к " + target.name + ": скрыто карт " + hiddenCount + ", объекты перемешаны.";
    }

    private void refreshHp(TerritorySlot t) {
        t.maxHp = t.type.getMaxHp();
        t.currentHp = t.type.getMaxHp();
    }

    public String playStashed(ServerLevel level, PlayerState player, OperationState op, PlayerState targetPlayer, TargetRef ref) {
        if (op.stashed == null) return null;
        CardInstance card = op.stashed;
        if (card.type == CardType.ATTACK) {
            if ("attack_nuke".equals(card.cardId) && !player.hasAliveObject(TerritoryType.HQ)) return null;
            if (targetPlayer == null || ref == null) return null;
            OperationState taunt = getTauntOp(targetPlayer);
            if (taunt != null && !(ref.isOp && getOperation(targetPlayer, ref.index) == taunt)) return null;
            op.stashed = null;
            setDirty();
            startOrder(level, player, card, "attack", targetPlayer, ref, null);
            return "🐾 " + player.name + " разыгрывает карту из стэша: " + card.getDisplayName() + "!";
        }
        if (card.type == CardType.ACTION) {
            if (targetPlayer == null) return null;
            op.stashed = null;
            setDirty();
            startOrder(level, player, card, "action", targetPlayer, ref, null);
            return "🐾 " + player.name + " разыгрывает карту из стэша: " + card.getDisplayName() + "!";
        }
        return null;
    }

    // ================= АТАКИ =================

    public String resolveAttack(PlayerState attacker, CardInstance card, PlayerState targetPlayer, TargetRef ref) {
        String targetName = targetPlayer.name;
        OperationState taunt = getTauntOp(targetPlayer);
        if (taunt != null && !(ref.isOp && getOperation(targetPlayer, ref.index) == taunt)) {
            discard.add(card);
            setDirty();
            return "🎭 «Провокатор» игрока " + targetName + " перехватывает атаку!";
        }
        if (ref.isOp) {
            OperationState op = getOperation(targetPlayer, ref.index);
            if (op == null) { discard.add(card); setDirty(); return "❌ Атака " + attacker.name + ": операция цели не найдена."; }
            if (card.color == AttackColor.NUCLEAR) {
                String nm = op.getName();
                destroyOperation(targetPlayer, op);
                discard.add(card);
                setDirty();
                return "☢ " + attacker.name + " уничтожает операцию " + nm + " игрока " + targetName + "!";
            }
            if (!op.shields.isEmpty()) {
                String msg = applyShieldHit(op.shields, card, card.value, attacker.name + " → защита операции " + op.getName() + " игрока " + targetName);
                setDirty();
                return msg;
            }
            int effective = Math.min(card.value, op.currentResistance);
            op.currentResistance -= effective;
            card.effectiveDamage = effective;
            card.hitColor = AttackColor.NONE;
            op.damageCards.add(card);
            String msg = "💥 " + attacker.name + " бьёт операцию " + op.getName() + " игрока " + targetName + ": -" + effective + " (" + op.currentResistance + "/" + op.maxResistance + ")";
            if (op.currentResistance <= 0) { destroyOperation(targetPlayer, op); msg += " — УНИЧТОЖЕНА!"; }
            setDirty();
            return msg;
        }
        TerritorySlot target = getTerritory(targetPlayer, ref.index);
        if (target == null) { discard.add(card); setDirty(); return "❌ Атака " + attacker.name + ": цель не найдена."; }
        int slotNumber = target.slotIndex + 1;
        String objName = target.type.getDisplayName();
        if (card.color == AttackColor.NUCLEAR) {
            target.revealed = true;
            if (target.type == TerritoryType.FREE) { discard.add(card); setDirty(); return "☢ " + attacker.name + " → #" + slotNumber + " игрока " + targetName + ": свободная территория, не уничтожается."; }
            if (target.destroyed) { discard.add(card); setDirty(); return "☢ " + attacker.name + " → #" + slotNumber + " игрока " + targetName + ": уже уничтожено."; }
            destroyTerritory(target);
            discard.add(card);
            setDirty();
            return "☢ " + attacker.name + " уничтожает " + objName + " (#" + slotNumber + ") игрока " + targetName + "!";
        }
        target.revealed = true;
        if (target.type == TerritoryType.FREE) { discard.add(card); setDirty(); return "❌ " + attacker.name + " → #" + slotNumber + " игрока " + targetName + ": раскрыта свободная территория."; }
        if (target.destroyed) { discard.add(card); setDirty(); return "❌ " + attacker.name + " → #" + slotNumber + " игрока " + targetName + ": уже уничтожено."; }
        if (!target.shields.isEmpty()) {
            String msg = applyShieldHit(target.shields, card, card.value, attacker.name + " → защита #" + slotNumber + " (" + objName + ") игрока " + targetName);
            setDirty();
            return msg;
        }
        AttackColor color = card.color;
        boolean hits = color == AttackColor.UNIVERSAL || target.type.getColors().contains(color);
        if (!hits) { discard.add(card); setDirty(); return "❌ " + attacker.name + " → " + objName + " (#" + slotNumber + ") игрока " + targetName + ": " + color.getRussianName() + " не наносит урон."; }
        int effective = Math.min(card.value, target.currentHp);
        target.currentHp -= effective;
        card.effectiveDamage = effective;
        card.hitColor = color;
        target.damageCards.add(card);
        String msg = "💥 " + attacker.name + " → " + objName + " (#" + slotNumber + ") игрока " + targetName + ": -" + effective + " ХП (" + target.currentHp + "/" + target.maxHp + ")";
        if (target.currentHp <= 0) { destroyTerritory(target); msg += " — УНИЧТОЖЕНО!"; }
        setDirty();
        return msg;
    }

    private String applyShieldHit(List<CardInstance> shields, CardInstance attackCard, int damage, String label) {
        CardInstance shield = shields.get(shields.size() - 1);
        if (damage >= shield.currentHp) {
            shields.remove(shield);
            for (CardInstance c : shield.damageCards) discard.add(c);
            discard.add(shield);
            discard.add(attackCard);
            return "💥 " + label + ": защита уничтожена!";
        }
        shield.currentHp -= damage;
        attackCard.effectiveDamage = damage;
        attackCard.hitColor = AttackColor.NONE;
        shield.damageCards.add(attackCard);
        return "🛡 " + label + ": у защиты осталось " + shield.currentHp + ".";
    }

    public void destroyTerritory(TerritorySlot target) {
        target.destroyed = true;
        target.currentHp = 0;
        for (CardInstance card : target.damageCards) discard.add(card);
        target.damageCards.clear();
        for (CardInstance shield : target.shields) {
            for (CardInstance c : shield.damageCards) discard.add(c);
            discard.add(shield);
        }
        target.shields.clear();
        setDirty();
    }

    public boolean checkElimination(PlayerState state) {
        boolean hasAliveObject = false;
        for (TerritorySlot slot : state.territories) if (slot.type.isMilitaryObject() && !slot.destroyed) { hasAliveObject = true; break; }
        if (!hasAliveObject && !state.eliminated) { state.eliminated = true; setDirty(); return true; }
        return false;
    }

    // ================= ДЕЙСТВИЯ =================

    private String resolveAction(PlayerState actor, PlayerState target, PendingOrder order, TargetRef ref) {
        CardInstance card = order.card;
        String targetName = target.name;
        if (!canPlayCard(actor, card)) { discard.add(card); return "❌ База, обеспечивающая действие, уничтожена."; }
        switch (card.subType) {
            case "defense": {
                if (ref.isOp) {
                    OperationState op = getOperation(target, ref.index);
                    if (op == null) { discard.add(card); return "❌ Защита: операция цели не найдена."; }
                    card.currentHp = card.value;
                    op.shields.add(card);
                    setDirty();
                    return "🛡 " + actor.name + " ставит защиту (" + card.value + ") на операцию " + op.getName() + " игрока " + targetName + ".";
                }
                TerritorySlot t = getTerritory(target, ref.index);
                if (t == null || t.destroyed) { discard.add(card); return "❌ Защита: цель не найдена."; }
                card.currentHp = card.value;
                t.shields.add(card);
                setDirty();
                return "🛡 " + actor.name + " ставит защиту (" + card.value + ") на " + t.type.getDisplayName() + " (#" + (t.slotIndex + 1) + ") игрока " + targetName + ".";
            }
            case "recon": {
                if (hasPaths(target)) { discard.add(card); return "🌫 «Тайные тропы»: разведка " + actor.name + " против " + targetName + " не сработала."; }
                List<TerritorySlot> hidden = new ArrayList<>();
                for (TerritorySlot t : target.territories) if (!t.revealed && !t.destroyed) hidden.add(t);
                int n = Math.min(card.value, hidden.size());
                discard.add(card);
                setDirty();
                if (n == 0) return "🔍 Разведка " + actor.name + " против " + targetName + ": скрытых карт нет.";
                if (actor.isBot) {
                    Collections.shuffle(hidden);
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < n; i++) {
                        TerritorySlot t = hidden.get(i);
                        t.revealed = true;
                        if (sb.length() > 0) sb.append(", ");
                        sb.append("#").append(t.slotIndex + 1);
                    }
                    return "🔍 " + actor.name + " раскрыл у " + targetName + ": " + sb + ".";
                }
                reconPending = true;
                reconActor = actor.playerId;
                reconTarget = target.playerId;
                reconCount = n;
                return "🔍 " + actor.name + " ведёт разведку против " + targetName + ": выбери " + n + " клеток в планшете.";
            }
            case "repair": {
                int removed;
                String objLabel;
                if (ref.isOp) {
                    OperationState op = getOperation(target, ref.index);
                    if (op == null) { discard.add(card); return "❌ Ремонт: операция цели не найдена."; }
                    removed = repairRemoveOp(op, card.value);
                    objLabel = "операцию " + op.getName();
                } else {
                    TerritorySlot t = getTerritory(target, ref.index);
                    if (t == null) { discard.add(card); return "❌ Ремонт: цель не найдена."; }
                    removed = repairRemove(t, card.value);
                    objLabel = t.type.getDisplayName() + " (#" + (t.slotIndex + 1) + ")";
                }
                discard.add(card);
                setDirty();
                return "🔧 " + actor.name + " ремонтирует " + objLabel + " игрока " + targetName + ": снято карт " + removed + ".";
            }
            case "camouflage": {
                discard.add(card);
                setDirty();
                if (actor.isBot) {
                    int n = 0;
                    for (int idx : order.extraSlots) {
                        TerritorySlot t = getTerritory(target, idx);
                        if (t != null && t.revealed && !t.destroyed) { hideTerritory(t); n++; }
                    }
                    shuffleHiddenTypes(target);
                    return "🌀 " + actor.name + " скрывает у " + targetName + " карт: " + n + ".";
                }
                camoPending = true;
                camoActor = actor.playerId;
                camoTarget = target.playerId;
                camoCount = card.value;
                return "🌀 " + actor.name + " маскирует " + targetName + ": открой редактор в планшете.";
            }
            case "sabotage": {
                if (ref.isOp) {
                    OperationState op = getOperation(target, ref.index);
                    if (op == null) { discard.add(card); setDirty(); return "❌ Саботаж: операция цели не найдена."; }
                    if (!op.shields.isEmpty()) {
                        String m = applyShieldHit(op.shields, card, card.value, actor.name + " → защита операции " + op.getName() + " игрока " + targetName);
                        setDirty();
                        return m;
                    }
                    int effective = Math.min(card.value, op.currentResistance);
                    op.currentResistance -= effective;
                    card.effectiveDamage = effective;
                    card.hitColor = AttackColor.NONE;
                    op.damageCards.add(card);
                    String msg = "💥 " + actor.name + " саботирует операцию " + op.getName() + " игрока " + targetName + ": -" + effective + " (" + op.currentResistance + "/" + op.maxResistance + ")";
                    if (op.currentResistance <= 0) { destroyOperation(target, op); msg += " — УНИЧТОЖЕНА!"; }
                    setDirty();
                    return msg;
                }
                TerritorySlot t = getTerritory(target, ref.index);
                if (t == null || !t.revealed || t.destroyed || t.type == TerritoryType.FREE) { discard.add(card); setDirty(); return "❌ Саботаж: некорректная цель."; }
                if (!t.shields.isEmpty()) {
                    String m = applyShieldHit(t.shields, card, card.value, actor.name + " → защита #" + (t.slotIndex + 1) + " (" + t.type.getDisplayName() + ") игрока " + targetName);
                    setDirty();
                    return m;
                }
                int effective = Math.min(card.value, t.currentHp);
                t.currentHp -= effective;
                card.effectiveDamage = effective;
                card.hitColor = AttackColor.NONE;
                t.damageCards.add(card);
                String msg = "💥 " + actor.name + " саботирует " + t.type.getDisplayName() + " (#" + (t.slotIndex + 1) + ") игрока " + targetName + ": -" + effective + " ХП (" + t.currentHp + "/" + t.maxHp + ")";
                if (t.currentHp <= 0) { destroyTerritory(t); msg += " — УНИЧТОЖЕНО!"; }
                setDirty();
                return msg;
            }
            default: { discard.add(card); return "❌ Неизвестное действие."; }
        }
    }

    private int repairRemove(TerritorySlot t, int amount) {
        int removed = 0;
        while (removed < amount && !t.damageCards.isEmpty()) {
            CardInstance dmg = t.damageCards.remove(t.damageCards.size() - 1);
            t.currentHp = Math.min(t.maxHp, t.currentHp + dmg.effectiveDamage);
            discard.add(dmg);
            removed++;
        }
        for (CardInstance shield : t.shields) {
            while (removed < amount && !shield.damageCards.isEmpty()) {
                CardInstance dmg = shield.damageCards.remove(shield.damageCards.size() - 1);
                shield.currentHp = Math.min(shield.value, shield.currentHp + dmg.effectiveDamage);
                discard.add(dmg);
                removed++;
            }
        }
        return removed;
    }

    private int repairRemoveOp(OperationState op, int amount) {
        int removed = 0;
        while (removed < amount && !op.damageCards.isEmpty()) {
            CardInstance dmg = op.damageCards.remove(op.damageCards.size() - 1);
            op.currentResistance = Math.min(op.maxResistance, op.currentResistance + dmg.effectiveDamage);
            discard.add(dmg);
            removed++;
        }
        for (CardInstance shield : op.shields) {
            while (removed < amount && !shield.damageCards.isEmpty()) {
                CardInstance dmg = shield.damageCards.remove(shield.damageCards.size() - 1);
                shield.currentHp = Math.min(shield.value, shield.currentHp + dmg.effectiveDamage);
                discard.add(dmg);
                removed++;
            }
        }
        return removed;
    }

    private void hideTerritory(TerritorySlot t) {
        for (CardInstance c : t.damageCards) discard.add(c);
        t.damageCards.clear();
        for (CardInstance s : t.shields) {
            for (CardInstance c : s.damageCards) discard.add(c);
            discard.add(s);
        }
        t.shields.clear();
        t.currentHp = t.maxHp;
        t.revealed = false;
    }

    private void shuffleHiddenTypes(PlayerState p) {
        List<TerritorySlot> hidden = new ArrayList<>();
        for (TerritorySlot t : p.territories) if (!t.revealed && !t.destroyed) hidden.add(t);
        List<TerritoryType> types = new ArrayList<>();
        for (TerritorySlot t : hidden) types.add(t.type);
        Collections.shuffle(types);
        for (int i = 0; i < hidden.size(); i++) {
            TerritorySlot t = hidden.get(i);
            t.type = types.get(i);
            t.maxHp = t.type.getMaxHp();
            t.currentHp = t.type.getMaxHp();
        }
    }

    // ================= РАКЕТЫ / BALLISTIX =================

    private boolean ballistix() {
        return net.minecraftforge.fml.ModList.get().isLoaded("ballistix");
    }

    public void spawnMissile(ServerLevel level, PlayerState attacker, PlayerState target, TargetRef ref, boolean nuke, int duration, boolean hold) {
        Vec3 from = (attacker.siloPos != null) ? Vec3.atCenterOf(attacker.siloPos) : hqPos(attacker);
        Vec3 to = targetPos(target, ref);
        if (ballistix()) {
            ballistixId = BallistixBridge.launch(level, from, new BlockPos((int) to.x, (int) to.y, (int) to.z), nuke);
            if (ballistixId != null) { missileActive = false; return; }
        }
        msX = from.x; msY = from.y; msZ = from.z;
        meX = to.x; meY = to.y; meZ = to.z;
        missileNuke = nuke;
        missileHold = hold;
        missileForceFinish = false;
        missileProgress = 0f;
        missileSpeed = 1f / Math.max(20, duration);
        missileActive = true;
        setDirty();
    }

    public void missileAccelerate(ServerLevel level) {
        if (ballistixId != null) { BallistixBridge.accelerate(level, ballistixId); return; }
        if (missileActive) missileSpeed = Math.min(0.2f, missileSpeed * 1.6f);
    }

    public void missileFinish(ServerLevel level) {
        if (ballistixId != null) return;
        if (missileActive) missileForceFinish = true;
    }

    public void missileIntercept(ServerLevel level) {
        if (ballistixId != null) { BallistixBridge.destroy(level, ballistixId); ballistixId = null; return; }
        if (!missileActive) return;
        Vec3 p = missilePosFor(missileProgress);
        level.sendParticles(ParticleTypes.EXPLOSION, p.x, p.y, p.z, 8, 0.8, 0.8, 0.8, 0.05);
        level.playSound(null, p.x, p.y, p.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1f, 1.2f);
        missileActive = false;
    }

    public void tryLaunchSAM(ServerLevel level, PlayerState defender, UUID targetMissileId) {
        if (ballistixId != null) {
            if (ballistix() && defender.samPos != null) {
                BallistixBridge.launchSAM(level, Vec3.atCenterOf(defender.samPos), defender.radarPos, targetMissileId);
            }
            BallistixBridge.destroy(level, ballistixId);
            return;
        }
        missileIntercept(level);
    }

    private void queueResolve(ServerLevel level) {
        if (ballistixId != null && !BallistixBridge.isGone(level, ballistixId)) {
            awaitMissile = true;
            return;
        }
        ballistixId = null;
        resolveOrder(level);
    }

    private Vec3 hqPos(PlayerState p) {
        for (TerritorySlot s : p.territories) if (s.type == TerritoryType.HQ && s.visualPos != null) return Vec3.atCenterOf(s.visualPos);
        for (TerritorySlot s : p.territories) if (s.visualPos != null) return Vec3.atCenterOf(s.visualPos);
        return new Vec3(0, 110, 0);
    }

    private Vec3 targetPos(PlayerState target, TargetRef ref) {
        if (ref != null && !ref.isOp) {
            TerritorySlot t = getTerritory(target, ref.index);
            if (t != null && t.visualPos != null) return Vec3.atCenterOf(t.visualPos);
        }
        return hqPos(target);
    }

    private Vec3 missilePosFor(float p) {
        double x = msX + (meX - msX) * p;
        double z = msZ + (meZ - msZ) * p;
        double y = msY + (meY - msY) * p + Math.sin(Math.PI * Math.min(1, p)) * (missileNuke ? 60 : 30);
        return new Vec3(x, y, z);
    }

    private void boomAt(ServerLevel level, Vec3 p, boolean nuke) {
        level.sendParticles(ParticleTypes.EXPLOSION, p.x, p.y, p.z, nuke ? 24 : 10, 1.5, 1.5, 1.5, 0.1);
        level.sendParticles(ParticleTypes.SMOKE, p.x, p.y, p.z, nuke ? 40 : 16, 1, 1, 1, 0.05);
        level.playSound(null, p.x, p.y, p.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, nuke ? 4f : 1.5f, nuke ? 0.5f : 1f);
    }

    private void resolveNuke(ServerLevel level) {
        nukePending = false;
        PlayerState attacker = getPlayer(nukeAttacker);
        PlayerState target = getPlayer(nukeTarget);
        if (attacker != null && target != null && nukeCard != null) {
            TargetRef ref = new TargetRef(nukeTargetIsOp, Math.max(0, nukeTargetSlot));
            String message = resolveAttack(attacker, nukeCard, target, ref);
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(message), false);
            fx = "nuke";
            fxId++;
            fxMsg = message;
            missileFinish(level);
            if (checkElimination(target)) {
                level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(
                        "§4Игрок " + target.name + " потерял все военные объекты и выбывает из игры!"), false);
            }
            checkGameOver(level);
        }
        nukeCard = null;
        setDirty();
        finishOrder(level);
    }
}
