package com.example.zverocracy.command;

import com.example.zverocracy.game.CardInstance;
import com.example.zverocracy.game.CardType;
import com.example.zverocracy.game.OperationState;
import com.example.zverocracy.game.Operations;
import com.example.zverocracy.game.PlayerState;
import com.example.zverocracy.game.TargetRef;
import com.example.zverocracy.game.TerritorySlot;
import com.example.zverocracy.game.TerritoryType;
import com.example.zverocracy.game.ZveroGame;
import com.example.zverocracy.world.ArenaManager;
import com.example.zverocracy.world.StructureStore;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ZveroCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("zvero")
                .then(Commands.literal("hello").executes(ZveroCommand::executeHello))
                .then(Commands.literal("deck")
                        .then(Commands.literal("init").executes(ZveroCommand::deckInit))
                        .then(Commands.literal("info").executes(ZveroCommand::deckInfo)))
                .then(Commands.literal("draw").executes(ZveroCommand::drawCard))
                .then(Commands.literal("game")
                        .then(Commands.literal("start").executes(ZveroCommand::gameStart)))
                .then(Commands.literal("faction")
                        .then(Commands.argument("id", IntegerArgumentType.integer(1, 5))
                                .executes(ctx -> factionPick(ctx, IntegerArgumentType.getInteger(ctx, "id")))))
                .then(Commands.literal("place")
                        .then(Commands.literal("random").executes(ZveroCommand::placeRandom))
                        .then(Commands.argument("hq", IntegerArgumentType.integer(1, 10))
                                .then(Commands.argument("mb", IntegerArgumentType.integer(1, 10))
                                        .then(Commands.argument("rc", IntegerArgumentType.integer(1, 10))
                                                .then(Commands.argument("ib", IntegerArgumentType.integer(1, 10))
                                                        .then(Commands.argument("sb", IntegerArgumentType.integer(1, 10))
                                                                .executes(ctx -> place5(ctx,
                                                                        IntegerArgumentType.getInteger(ctx, "hq"),
                                                                        IntegerArgumentType.getInteger(ctx, "mb"),
                                                                        IntegerArgumentType.getInteger(ctx, "rc"),
                                                                        IntegerArgumentType.getInteger(ctx, "ib"),
                                                                        IntegerArgumentType.getInteger(ctx, "sb")))))))))
                .then(Commands.literal("hand").executes(ZveroCommand::showHand))
                .then(Commands.literal("turn")
                        .then(Commands.literal("start").executes(ZveroCommand::turnStart))
                        .then(Commands.literal("info").executes(ZveroCommand::turnInfo)))
                .then(Commands.literal("dispose")
                        .then(Commands.argument("slot", IntegerArgumentType.integer(1))
                                .executes(ctx -> dispose(ctx, IntegerArgumentType.getInteger(ctx, "slot")))))
                .then(Commands.literal("territories")
                        .executes(ZveroCommand::showOwnTerritories)
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(ctx -> showTerritories(ctx, StringArgumentType.getString(ctx, "name")))))
                .then(Commands.literal("attack")
                        .then(Commands.argument("handSlot", IntegerArgumentType.integer(1))
                                .then(Commands.argument("targetName", StringArgumentType.word())
                                        .then(Commands.argument("targetSpec", StringArgumentType.word())
                                                .executes(ctx -> attack(ctx,
                                                        IntegerArgumentType.getInteger(ctx, "handSlot"),
                                                        StringArgumentType.getString(ctx, "targetName"),
                                                        StringArgumentType.getString(ctx, "targetSpec")))))))
                .then(Commands.literal("defend")
                        .then(Commands.argument("handSlot", IntegerArgumentType.integer(1))
                                .then(Commands.argument("targetName", StringArgumentType.word())
                                        .then(Commands.argument("targetSpec", StringArgumentType.word())
                                                .executes(ctx -> playTerritoryAction(ctx, "defense",
                                                        IntegerArgumentType.getInteger(ctx, "handSlot"),
                                                        StringArgumentType.getString(ctx, "targetName"),
                                                        StringArgumentType.getString(ctx, "targetSpec")))))))
                .then(Commands.literal("repair")
                        .then(Commands.argument("handSlot", IntegerArgumentType.integer(1))
                                .then(Commands.argument("targetName", StringArgumentType.word())
                                        .then(Commands.argument("targetSpec", StringArgumentType.word())
                                                .executes(ctx -> playTerritoryAction(ctx, "repair",
                                                        IntegerArgumentType.getInteger(ctx, "handSlot"),
                                                        StringArgumentType.getString(ctx, "targetName"),
                                                        StringArgumentType.getString(ctx, "targetSpec")))))))
                .then(Commands.literal("sabotage")
                        .then(Commands.argument("handSlot", IntegerArgumentType.integer(1))
                                .then(Commands.argument("targetName", StringArgumentType.word())
                                        .then(Commands.argument("targetSpec", StringArgumentType.word())
                                                .executes(ctx -> playTerritoryAction(ctx, "sabotage",
                                                        IntegerArgumentType.getInteger(ctx, "handSlot"),
                                                        StringArgumentType.getString(ctx, "targetName"),
                                                        StringArgumentType.getString(ctx, "targetSpec")))))))
                .then(Commands.literal("recon")
                        .then(Commands.argument("handSlot", IntegerArgumentType.integer(1))
                                .then(Commands.argument("targetName", StringArgumentType.word())
                                        .executes(ctx -> playRecon(ctx,
                                                IntegerArgumentType.getInteger(ctx, "handSlot"),
                                                StringArgumentType.getString(ctx, "targetName"))))))
                .then(Commands.literal("camouflage")
                        .then(Commands.argument("handSlot", IntegerArgumentType.integer(1))
                                .then(Commands.argument("targetName", StringArgumentType.word())
                                        .then(Commands.argument("slots", StringArgumentType.greedyString())
                                                .executes(ctx -> playCamouflage(ctx,
                                                        IntegerArgumentType.getInteger(ctx, "handSlot"),
                                                        StringArgumentType.getString(ctx, "targetName"),
                                                        StringArgumentType.getString(ctx, "slots")))))))
                .then(Commands.literal("reconpick")
                        .then(Commands.argument("slots", StringArgumentType.greedyString())
                                .executes(ctx -> reconPick(ctx, StringArgumentType.getString(ctx, "slots")))))
                .then(Commands.literal("camoedit")
                        .then(Commands.argument("args", StringArgumentType.greedyString())
                                .executes(ctx -> camoEdit(ctx, StringArgumentType.getString(ctx, "args")))))
                .then(Commands.literal("op")
                        .then(Commands.literal("list")
                                .executes(ZveroCommand::showOwnOps)
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(ctx -> showOps(ctx, StringArgumentType.getString(ctx, "name")))))
                        .then(Commands.literal("initiate")
                                .then(Commands.argument("handSlot", IntegerArgumentType.integer(1))
                                        .executes(ctx -> opInitiate(ctx, IntegerArgumentType.getInteger(ctx, "handSlot"), -1))
                                        .then(Commands.argument("dropIndex", IntegerArgumentType.integer(1))
                                                .executes(ctx -> opInitiate(ctx, IntegerArgumentType.getInteger(ctx, "handSlot"),
                                                        IntegerArgumentType.getInteger(ctx, "dropIndex"))))))
                        .then(Commands.literal("pass")
                                .then(Commands.argument("handSlot", IntegerArgumentType.integer(1))
                                        .then(Commands.argument("targetName", StringArgumentType.word())
                                                .executes(ctx -> opPass(ctx, IntegerArgumentType.getInteger(ctx, "handSlot"),
                                                        StringArgumentType.getString(ctx, "targetName"))))))
                        .then(Commands.literal("use")
                                .then(Commands.argument("opIndex", IntegerArgumentType.integer(1))
                                        .executes(ctx -> opUse(ctx, IntegerArgumentType.getInteger(ctx, "opIndex"), null, null, -1))
                                        .then(Commands.literal("hand")
                                                .then(Commands.argument("handSlot", IntegerArgumentType.integer(1))
                                                        .executes(ctx -> opUse(ctx, IntegerArgumentType.getInteger(ctx, "opIndex"), null, null,
                                                                IntegerArgumentType.getInteger(ctx, "handSlot")))))
                                        .then(Commands.argument("targetName", StringArgumentType.word())
                                                .executes(ctx -> opUse(ctx, IntegerArgumentType.getInteger(ctx, "opIndex"),
                                                        StringArgumentType.getString(ctx, "targetName"), null, -1))
                                                .then(Commands.argument("targetSpec", StringArgumentType.word())
                                                        .executes(ctx -> opUse(ctx, IntegerArgumentType.getInteger(ctx, "opIndex"),
                                                                StringArgumentType.getString(ctx, "targetName"),
                                                                StringArgumentType.getString(ctx, "targetSpec"), -1))))))
                        .then(Commands.literal("stashed")
                                .then(Commands.argument("opIndex", IntegerArgumentType.integer(1))
                                        .executes(ctx -> opStashed(ctx, IntegerArgumentType.getInteger(ctx, "opIndex"), null, null))
                                        .then(Commands.argument("targetName", StringArgumentType.word())
                                                .executes(ctx -> opStashed(ctx, IntegerArgumentType.getInteger(ctx, "opIndex"),
                                                        StringArgumentType.getString(ctx, "targetName"), null))
                                                .then(Commands.argument("targetSpec", StringArgumentType.word())
                                                        .executes(ctx -> opStashed(ctx, IntegerArgumentType.getInteger(ctx, "opIndex"),
                                                                StringArgumentType.getString(ctx, "targetName"),
                                                                StringArgumentType.getString(ctx, "targetSpec"))))))))
                .then(Commands.literal("react")
                        .then(Commands.literal("pass").executes(ZveroCommand::reactPass))
                        .then(Commands.argument("slot", IntegerArgumentType.integer(1))
                                .executes(ctx -> react(ctx, IntegerArgumentType.getInteger(ctx, "slot")))))
                .then(Commands.literal("arena")
                        .then(Commands.literal("create")
                                .then(Commands.literal("rebuild").executes(ZveroCommand::arenaRebuild))
                                .executes(ctx -> arenaCreate(ctx, 32))
                                .then(Commands.argument("spacing", IntegerArgumentType.integer(16, 64))
                                        .executes(ctx -> arenaCreate(ctx, IntegerArgumentType.getInteger(ctx, "spacing")))))
                        .then(Commands.literal("visit")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .then(Commands.argument("slot", IntegerArgumentType.integer(1))
                                                .executes(ctx -> arenaVisit(ctx, StringArgumentType.getString(ctx, "name"),
                                                        IntegerArgumentType.getInteger(ctx, "slot"))))))
                        .then(Commands.literal("save")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .then(Commands.argument("pos1", BlockPosArgument.blockPos())
                                                .then(Commands.argument("pos2", BlockPosArgument.blockPos())
                                                        .executes(ctx -> arenaSave(ctx, StringArgumentType.getString(ctx, "name"),
                                                                BlockPosArgument.getBlockPos(ctx, "pos1"),
                                                                BlockPosArgument.getBlockPos(ctx, "pos2")))))))
                        .then(Commands.literal("paste")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                                .executes(ctx -> arenaPaste(ctx, StringArgumentType.getString(ctx, "name"),
                                                        BlockPosArgument.getBlockPos(ctx, "pos"))))))
                        .then(Commands.literal("templates").executes(ZveroCommand::arenaTemplates)))
                .then(Commands.literal("debug")
                        .then(Commands.literal("reveal")
                                .then(Commands.argument("slot", IntegerArgumentType.integer(1))
                                        .executes(ctx -> debugReveal(ctx, IntegerArgumentType.getInteger(ctx, "slot")))))
                        .then(Commands.literal("addbot").executes(ZveroCommand::debugAddBot))
                        .then(Commands.literal("destroy")
                                .then(Commands.argument("targetName", StringArgumentType.word())
                                        .then(Commands.argument("targetSpec", StringArgumentType.word())
                                                .executes(ctx -> debugDestroy(ctx, StringArgumentType.getString(ctx, "targetName"),
                                                        StringArgumentType.getString(ctx, "targetSpec")))))))
        );
    }

    private static class Prep {
        ServerLevel level; ZveroGame game; PlayerState actor; CardInstance card; PlayerState target; TargetRef ref;
    }

    private static boolean phaseGuard(CommandContext<CommandSourceStack> ctx, ZveroGame game) {
        if (game.nukePending) {
            ctx.getSource().sendSuccess(() -> Component.literal("☢ Ядерный удар в пути! Действия заблокированы."), false);
            return false;
        }
        if (game.reconPending || game.camoPending) {
            ctx.getSource().sendSuccess(() -> Component.literal("⏳ Инициатор завершает действие в редакторе. Приказы заблокированы."), false);
            return false;
        }
        if (!game.phase.equals("play")) {
            ctx.getSource().sendSuccess(() -> Component.literal("Сейчас не фаза игры (идёт выбор фракций/размещение)."), false);
            return false;
        }
        return true;
    }

    private static boolean checkCanAct(CommandContext<CommandSourceStack> ctx, ZveroGame game) {
        if (game.gameOver) {
            ctx.getSource().sendSuccess(() -> Component.literal("Игра окончена. Начни новую: /zvero game start"), false);
            return false;
        }
        return phaseGuard(ctx, game);
    }

    private static Prep prepare(CommandContext<CommandSourceStack> ctx, String subtype, int handSlot, String targetName, String targetSpec) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) { ctx.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return null; }
        ServerLevel level = ctx.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (!game.gameStarted) { ctx.getSource().sendSuccess(() -> Component.literal("Игра ещё не начата. /zvero game start"), false); return null; }
        if (game.gameOver) { ctx.getSource().sendSuccess(() -> Component.literal("Игра окончена. Начни новую: /zvero game start"), false); return null; }
        if (!phaseGuard(ctx, game)) return null;
        if (game.pendingOrder != null) { ctx.getSource().sendSuccess(() -> Component.literal("Дождись закрытия окна реакции."), false); return null; }
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) { ctx.getSource().sendSuccess(() -> Component.literal("Ты не в игре."), false); return null; }
        PlayerState current = game.getCurrentPlayer();
        if (current == null || !current.playerId.equals(state.playerId)) {
            String cn = current == null ? "?" : current.name;
            ctx.getSource().sendSuccess(() -> Component.literal("Сейчас не твой ход! Ходит: " + cn), false); return null;
        }
        if (state.usedOrderThisTurn) { ctx.getSource().sendSuccess(() -> Component.literal("Ты уже отдал приказ в этот ход."), false); return null; }
        if (handSlot < 1 || handSlot > state.hand.size()) { ctx.getSource().sendSuccess(() -> Component.literal("На руке нет карты с таким номером."), false); return null; }
        CardInstance card = state.hand.get(handSlot - 1);
        if (card.type != CardType.ACTION || !card.subType.equals(subtype)) { ctx.getSource().sendSuccess(() -> Component.literal("Эта карта не является нужным действием."), false); return null; }
        if (!game.canPlayCard(state, card)) { ctx.getSource().sendSuccess(() -> Component.literal("База, обеспечивающая это действие, уничтожена."), false); return null; }
        PlayerState target = game.getPlayerByName(targetName);
        if (target == null) { ctx.getSource().sendSuccess(() -> Component.literal("В игре нет игрока с именем: " + targetName), false); return null; }
        TargetRef ref = TargetRef.parse(targetSpec);
        if (ref == null) { ctx.getSource().sendSuccess(() -> Component.literal("Цель указывается как t3 (территория 3) или o1 (операция 1)."), false); return null; }
        Prep p = new Prep();
        p.level = level; p.game = game; p.actor = state; p.card = card; p.target = target; p.ref = ref;
        return p;
    }

    private static int executeHello(CommandContext<CommandSourceStack> context) {
        context.getSource().sendSuccess(() -> Component.literal("§c§lЗверократия §rприветствует тебя, командир!"), false);
        return 1;
    }

    private static int deckInit(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        game.buildDeck();
        context.getSource().sendSuccess(() -> Component.literal("Колода v2 создана и перемешана: " + game.deck.size() + " карт"), false);
        return 1;
    }

    private static int deckInfo(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        context.getSource().sendSuccess(() -> Component.literal("В колоде: " + game.deck.size() + " | В сбросе: " + game.discard.size()), false);
        return 1;
    }

    private static int drawCard(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        CardInstance card = game.draw();
        if (card == null) { context.getSource().sendSuccess(() -> Component.literal("Колода и сброс пусты! Используй /zvero deck init"), false); return 0; }
        game.discard.add(card);
        game.setDirty();
        String name = card.getDisplayName();
        context.getSource().sendSuccess(() -> Component.literal("Вытянута карта: " + name), false);
        return 1;
    }

    private static int gameStart(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (game.deck.isEmpty() && game.discard.isEmpty()) game.buildDeck();
        game.startGame(level);
        context.getSource().sendSuccess(() -> Component.literal("Игра началась! Фаза выбора фракции: планшет или /zvero faction <1-5>"), false);
        return 1;
    }

    private static int factionPick(CommandContext<CommandSourceStack> ctx, int id) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) { ctx.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = ctx.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) { ctx.getSource().sendSuccess(() -> Component.literal("Ты не в игре."), false); return 0; }
        String msg = game.chooseFaction(level, state, id);
        if (msg == null) { ctx.getSource().sendSuccess(() -> Component.literal("Нет такой фракции."), false); return 0; }
        level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
        game.checkAllFactions(level);
        return 1;
    }

    private static int placeRandom(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) { ctx.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = ctx.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) { ctx.getSource().sendSuccess(() -> Component.literal("Ты не в игре."), false); return 0; }
        if (state.placed) { ctx.getSource().sendSuccess(() -> Component.literal("Ты уже расставил территории."), false); return 0; }
        game.doRandomPlacement(state);
        ctx.getSource().sendSuccess(() -> Component.literal("🎲 Территории расставлены случайно."), false);
        return 1;
    }

    private static int place5(CommandContext<CommandSourceStack> ctx, int hq, int mb, int rc, int ib, int sb) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) { ctx.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = ctx.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) { ctx.getSource().sendSuccess(() -> Component.literal("Ты не в игре."), false); return 0; }
        if (state.placed) { ctx.getSource().sendSuccess(() -> Component.literal("Ты уже расставил территории."), false); return 0; }
        String msg = game.applyPlacement(level, state, List.of(hq - 1, mb - 1, rc - 1, ib - 1, sb - 1));
        if (msg == null) { ctx.getSource().sendSuccess(() -> Component.literal("Нужно 5 различных слотов от 1 до 10."), false); return 0; }
        ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }

    private static int showHand(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) { context.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) { context.getSource().sendSuccess(() -> Component.literal("Ты не в игре. Используй /zvero game start"), false); return 0; }
        player.sendSystemMessage(Component.literal("=== Твоя рука (" + state.hand.size() + "/" + game.getHandCap(state) + ") ==="));
        if (state.hand.isEmpty()) player.sendSystemMessage(Component.literal("Рука пуста."));
        for (int i = 0; i < state.hand.size(); i++) {
            player.sendSystemMessage(Component.literal("[" + (i + 1) + "] " + state.hand.get(i).getDisplayName()));
        }
        return 1;
    }

    private static int turnStart(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (!game.gameStarted) { context.getSource().sendSuccess(() -> Component.literal("Игра ещё не начата. /zvero game start"), false); return 0; }
        if (!checkCanAct(context, game)) return 0;
        if (game.pendingOrder != null) { context.getSource().sendSuccess(() -> Component.literal("Дождись закрытия окна реакции."), false); return 0; }
        game.startTurn();
        PlayerState current = game.getCurrentPlayer();
        String name = current == null ? "?" : current.name;
        int handSize = current == null ? 0 : current.hand.size();
        context.getSource().sendSuccess(() -> Component.literal("Ход начат. Сейчас ходит: " + name + " (карт на руке: " + handSize + ")"), false);
        return 1;
    }

    private static int turnInfo(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (game.gameOver) {
            String winner = game.winnerId != null && game.getPlayer(game.winnerId) != null ? game.getPlayer(game.winnerId).name : "—";
            context.getSource().sendSuccess(() -> Component.literal("🏆 Игра окончена. Победитель: " + winner), false);
            return 0;
        }
        PlayerState current = game.getCurrentPlayer();
        if (current == null) { context.getSource().sendSuccess(() -> Component.literal("Игра ещё не начата."), false); return 0; }
        context.getSource().sendSuccess(() -> Component.literal("Сейчас ходит: " + current.name + " (индекс хода: " + game.currentTurnIndex + ")"), false);
        return 1;
    }

    private static int dispose(CommandContext<CommandSourceStack> context, int slot) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) { context.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (!game.gameStarted) { context.getSource().sendSuccess(() -> Component.literal("Игра ещё не начата. /zvero game start"), false); return 0; }
        if (!checkCanAct(context, game)) return 0;
        if (game.pendingOrder != null) { context.getSource().sendSuccess(() -> Component.literal("Дождись закрытия окна реакции."), false); return 0; }
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) { context.getSource().sendSuccess(() -> Component.literal("Ты не в игре."), false); return 0; }
        PlayerState current = game.getCurrentPlayer();
        if (current == null || !current.playerId.equals(state.playerId)) {
            String cn = current == null ? "?" : current.name;
            context.getSource().sendSuccess(() -> Component.literal("Сейчас не твой ход! Ходит: " + cn), false); return 0;
        }
        if (state.usedOrderThisTurn) { context.getSource().sendSuccess(() -> Component.literal("Ты уже отдал приказ в этот ход."), false); return 0; }
        if (slot < 1 || slot > state.hand.size()) { context.getSource().sendSuccess(() -> Component.literal("На руке нет карты с таким номером."), false); return 0; }
        CardInstance card = state.hand.remove(slot - 1);
        game.discard.add(card);
        state.usedOrderThisTurn = true;
        game.setDirty();
        String cardName = card.getDisplayName();
        player.sendSystemMessage(Component.literal("Утилизирована карта: " + cardName));
        game.finishOrder(level);
        return 1;
    }

    private static int attack(CommandContext<CommandSourceStack> context, int handSlot, String targetName, String targetSpec) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) { context.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (!game.gameStarted) { context.getSource().sendSuccess(() -> Component.literal("Игра ещё не начата. /zvero game start"), false); return 0; }
        if (!checkCanAct(context, game)) return 0;
        if (game.pendingOrder != null) { context.getSource().sendSuccess(() -> Component.literal("Дождись закрытия окна реакции."), false); return 0; }
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) { context.getSource().sendSuccess(() -> Component.literal("Ты не в игре."), false); return 0; }
        PlayerState current = game.getCurrentPlayer();
        if (current == null || !current.playerId.equals(state.playerId)) {
            String cn = current == null ? "?" : current.name;
            context.getSource().sendSuccess(() -> Component.literal("Сейчас не твой ход! Ходит: " + cn), false); return 0;
        }
        if (state.usedOrderThisTurn) { context.getSource().sendSuccess(() -> Component.literal("Ты уже отдал приказ в этот ход."), false); return 0; }
        if (handSlot < 1 || handSlot > state.hand.size()) { context.getSource().sendSuccess(() -> Component.literal("На руке нет карты с таким номером."), false); return 0; }
        CardInstance card = state.hand.get(handSlot - 1);
        if (card.type != CardType.ATTACK) { context.getSource().sendSuccess(() -> Component.literal("Эта карта не является атакой."), false); return 0; }
        if (!game.canPlayCard(state, card)) { context.getSource().sendSuccess(() -> Component.literal("Для ядерного удара нужен живой Штаб."), false); return 0; }
        PlayerState targetPlayer = game.getPlayerByName(targetName);
        if (targetPlayer == null) { context.getSource().sendSuccess(() -> Component.literal("В игре нет игрока с именем: " + targetName), false); return 0; }
        TargetRef ref = TargetRef.parse(targetSpec);
        if (ref == null) { context.getSource().sendSuccess(() -> Component.literal("Цель указывается как t3 (территория 3) или o1 (операция 1)."), false); return 0; }
        OperationState taunt = game.getTauntOp(targetPlayer);
        if (taunt != null && !(ref.isOp && game.getOperation(targetPlayer, ref.index) == taunt)) {
            int ti = targetPlayer.operations.indexOf(taunt) + 1;
            context.getSource().sendSuccess(() -> Component.literal("🎭 У цели активен «Провокатор»: все атаки должны идти в него (o" + ti + ")."), false);
            return 0;
        }
        if (ref.isOp) {
            if (game.getOperation(targetPlayer, ref.index) == null) { context.getSource().sendSuccess(() -> Component.literal("У цели нет операции с таким номером."), false); return 0; }
        } else {
            TerritorySlot target = game.getTerritory(targetPlayer, ref.index);
            if (target == null) { context.getSource().sendSuccess(() -> Component.literal("У цели нет территории с таким номером."), false); return 0; }
            if (target.destroyed) { context.getSource().sendSuccess(() -> Component.literal("Эта территория уже уничтожена."), false); return 0; }
        }
        state.hand.remove(handSlot - 1);
        state.usedOrderThisTurn = true;
        game.startOrder(level, state, card, "attack", targetPlayer, ref, null);
        return 1;
    }

    private static int playTerritoryAction(CommandContext<CommandSourceStack> ctx, String subtype, int handSlot, String targetName, String targetSpec) {
        Prep p = prepare(ctx, subtype, handSlot, targetName, targetSpec);
        if (p == null) return 0;
        if (p.ref.isOp) {
            OperationState op = p.game.getOperation(p.target, p.ref.index);
            if (op == null) { ctx.getSource().sendSuccess(() -> Component.literal("У цели нет операции с таким номером."), false); return 0; }
            if (subtype.equals("sabotage") && p.target.playerId.equals(p.actor.playerId)) { ctx.getSource().sendSuccess(() -> Component.literal("Саботаж — только против соперников."), false); return 0; }
        } else {
            TerritorySlot t = p.game.getTerritory(p.target, p.ref.index);
            if (t == null) { ctx.getSource().sendSuccess(() -> Component.literal("У цели нет территории с таким номером."), false); return 0; }
            if (subtype.equals("defense") && t.destroyed) { ctx.getSource().sendSuccess(() -> Component.literal("Цель уже уничтожена."), false); return 0; }
            if (subtype.equals("sabotage")) {
                if (p.target.playerId.equals(p.actor.playerId)) { ctx.getSource().sendSuccess(() -> Component.literal("Саботаж — только против соперников."), false); return 0; }
                if (!t.revealed || t.destroyed || t.type == TerritoryType.FREE) { ctx.getSource().sendSuccess(() -> Component.literal("Саботаж играется только по раскрытому военному объекту соперника."), false); return 0; }
            }
        }
        p.actor.hand.remove(handSlot - 1);
        p.actor.usedOrderThisTurn = true;
        p.game.startOrder(p.level, p.actor, p.card, "action", p.target, p.ref, null);
        return 1;
    }

    private static int playRecon(CommandContext<CommandSourceStack> ctx, int handSlot, String targetName) {
        Prep p = prepare(ctx, "recon", handSlot, targetName, "t1");
        if (p == null) return 0;
        if (p.target.playerId.equals(p.actor.playerId)) { ctx.getSource().sendSuccess(() -> Component.literal("Разведка — только против соперников."), false); return 0; }
        if (p.game.hasPaths(p.target)) { ctx.getSource().sendSuccess(() -> Component.literal("🌫 «Тайные тропы»: разведка против этого игрока не работает."), false); return 0; }
        p.actor.hand.remove(handSlot - 1);
        p.actor.usedOrderThisTurn = true;
        p.game.startOrder(p.level, p.actor, p.card, "action", p.target, new TargetRef(false, 0), null);
        return 1;
    }

    private static int playCamouflage(CommandContext<CommandSourceStack> ctx, int handSlot, String targetName, String csv) {
        Prep p = prepare(ctx, "camouflage", handSlot, targetName, "t1");
        if (p == null) return 0;
        String[] parts = csv.split("[,\\s]+");
        List<Integer> slots = new ArrayList<>();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            int v;
            try { v = Integer.parseInt(part); } catch (NumberFormatException e) { ctx.getSource().sendSuccess(() -> Component.literal("Некорректный список слотов: " + part), false); return 0; }
            if (v < 1 || v > p.target.territories.size()) { ctx.getSource().sendSuccess(() -> Component.literal("У цели нет территории с номером " + v), false); return 0; }
            slots.add(v - 1);
        }
        if (slots.isEmpty()) { ctx.getSource().sendSuccess(() -> Component.literal("Укажи слоты через запятую, например: 1,3"), false); return 0; }
        if (slots.size() > p.card.value) { ctx.getSource().sendSuccess(() -> Component.literal("Номинал маскировки " + p.card.value + " — столько карт можно скрыть."), false); return 0; }
        for (int idx : slots) {
            TerritorySlot t = p.game.getTerritory(p.target, idx);
            if (t == null || !t.revealed || t.destroyed) { ctx.getSource().sendSuccess(() -> Component.literal("Слот " + (idx + 1) + " не является раскрытой и неуничтоженной картой."), false); return 0; }
        }
        p.actor.hand.remove(handSlot - 1);
        p.actor.usedOrderThisTurn = true;
        p.game.startOrder(p.level, p.actor, p.card, "action", p.target, new TargetRef(false, 0), slots);
        return 1;
    }

    private static int opInitiate(CommandContext<CommandSourceStack> ctx, int handSlot, int dropIndex) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) { ctx.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = ctx.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (!game.gameStarted) { ctx.getSource().sendSuccess(() -> Component.literal("Игра ещё не начата. /zvero game start"), false); return 0; }
        if (!checkCanAct(ctx, game)) return 0;
        if (game.pendingOrder != null) { ctx.getSource().sendSuccess(() -> Component.literal("Дождись закрытия окна реакции."), false); return 0; }
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) { ctx.getSource().sendSuccess(() -> Component.literal("Ты не в игре."), false); return 0; }
        PlayerState current = game.getCurrentPlayer();
        if (current == null || !current.playerId.equals(state.playerId)) {
            String cn = current == null ? "?" : current.name;
            ctx.getSource().sendSuccess(() -> Component.literal("Сейчас не твой ход! Ходит: " + cn), false); return 0;
        }
        if (state.usedOrderThisTurn) { ctx.getSource().sendSuccess(() -> Component.literal("Ты уже отдал приказ в этот ход."), false); return 0; }
        if (handSlot < 1 || handSlot > state.hand.size()) { ctx.getSource().sendSuccess(() -> Component.literal("На руке нет карты с таким номером."), false); return 0; }
        CardInstance card = state.hand.get(handSlot - 1);
        if (card.type != CardType.OPERATION) { ctx.getSource().sendSuccess(() -> Component.literal("Эта карта не является операцией."), false); return 0; }
        if (card.cardId.equals("operation_junkyard")) { ctx.getSource().sendSuccess(() -> Component.literal("«Свалка» не инициируется на стол: /zvero op pass <слот> <ник>"), false); return 0; }
        if (!game.canPlayCard(state, card)) { ctx.getSource().sendSuccess(() -> Component.literal("База, обеспечивающая эту операцию, уничтожена."), false); return 0; }
        int drop = -1;
        if (state.operations.size() >= 2) {
            if (dropIndex < 1 || dropIndex > state.operations.size()) {
                ctx.getSource().sendSuccess(() -> Component.literal("Уже 2 операции! Укажи, какую сбросить: /zvero op initiate " + handSlot + " <1|2>"), false); return 0;
            }
            drop = dropIndex - 1;
        }
        state.hand.remove(handSlot - 1);
        state.usedOrderThisTurn = true;
        String msg = game.initiateOperation(state, card, drop);
        level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
        game.finishOrder(level);
        return 1;
    }

    private static int opPass(CommandContext<CommandSourceStack> ctx, int handSlot, String targetName) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) { ctx.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = ctx.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (!game.gameStarted || !checkCanAct(ctx, game) || game.pendingOrder != null) { ctx.getSource().sendSuccess(() -> Component.literal("Сейчас нельзя отдавать приказы."), false); return 0; }
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) { ctx.getSource().sendSuccess(() -> Component.literal("Ты не в игре."), false); return 0; }
        PlayerState current = game.getCurrentPlayer();
        if (current == null || !current.playerId.equals(state.playerId)) { ctx.getSource().sendSuccess(() -> Component.literal("Сейчас не твой ход!"), false); return 0; }
        if (state.usedOrderThisTurn) { ctx.getSource().sendSuccess(() -> Component.literal("Ты уже отдал приказ в этот ход."), false); return 0; }
        if (handSlot < 1 || handSlot > state.hand.size()) { ctx.getSource().sendSuccess(() -> Component.literal("На руке нет карты с таким номером."), false); return 0; }
        CardInstance card = state.hand.get(handSlot - 1);
        if (!card.cardId.equals("operation_junkyard")) { ctx.getSource().sendSuccess(() -> Component.literal("Эта карта не «Свалка»."), false); return 0; }
        if (!game.canPlayCard(state, card)) { ctx.getSource().sendSuccess(() -> Component.literal("Для «Свалки» нужна живая Военная база."), false); return 0; }
        PlayerState target = game.getPlayerByName(targetName);
        if (target == null) { ctx.getSource().sendSuccess(() -> Component.literal("В игре нет игрока с именем: " + targetName), false); return 0; }
        state.hand.remove(handSlot - 1);
        target.hand.add(card);
        state.usedOrderThisTurn = true;
        game.setDirty();
        level.getServer().getPlayerList().broadcastSystemMessage(Component.literal("🗑 " + state.name + " передаёт «Свалку» игроку " + target.name + "."), false);
        game.finishOrder(level);
        return 1;
    }

    private static int opUse(CommandContext<CommandSourceStack> ctx, int opIndex, String targetName, String targetSpec, int handSlot) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) { ctx.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = ctx.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (!game.gameStarted) { ctx.getSource().sendSuccess(() -> Component.literal("Игра ещё не начата."), false); return 0; }
        if (!checkCanAct(ctx, game)) return 0;
        if (game.pendingOrder != null) { ctx.getSource().sendSuccess(() -> Component.literal("Дождись закрытия окна реакции."), false); return 0; }
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) { ctx.getSource().sendSuccess(() -> Component.literal("Ты не в игре."), false); return 0; }
        OperationState op = game.getOperation(state, opIndex - 1);
        if (op == null) { ctx.getSource().sendSuccess(() -> Component.literal("У тебя нет операции с таким номером."), false); return 0; }
        if (op.used) { ctx.getSource().sendSuccess(() -> Component.literal("Эта операция уже использована — восстановится в начале твоего хода."), false); return 0; }
        if (Operations.isPassive(op.operationId)) { ctx.getSource().sendSuccess(() -> Component.literal("Это пассивная операция, её не нужно использовать."), false); return 0; }
        PlayerState targetPlayer = null;
        TargetRef ref = null;
        if (targetName != null) {
            targetPlayer = game.getPlayerByName(targetName);
            if (targetPlayer == null) { ctx.getSource().sendSuccess(() -> Component.literal("В игре нет игрока с именем: " + targetName), false); return 0; }
            if (targetSpec != null) {
                ref = TargetRef.parse(targetSpec);
                if (ref == null) { ctx.getSource().sendSuccess(() -> Component.literal("Цель указывается как t3 или o1."), false); return 0; }
            }
        }
        String msg = game.useOperation(level, state, op, targetPlayer, ref, handSlot);
        if (msg == null) { ctx.getSource().sendSuccess(() -> Component.literal("Эффект не может быть применён (нет корректной цели)."), false); return 0; }
        level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
        return 1;
    }

    private static int opStashed(CommandContext<CommandSourceStack> ctx, int opIndex, String targetName, String targetSpec) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) { ctx.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = ctx.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (!game.gameStarted) { ctx.getSource().sendSuccess(() -> Component.literal("Игра ещё не начата."), false); return 0; }
        if (!checkCanAct(ctx, game)) return 0;
        if (game.pendingOrder != null) { ctx.getSource().sendSuccess(() -> Component.literal("Дождись закрытия окна реакции."), false); return 0; }
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) { ctx.getSource().sendSuccess(() -> Component.literal("Ты не в игре."), false); return 0; }
        OperationState op = game.getOperation(state, opIndex - 1);
        if (op == null) { ctx.getSource().sendSuccess(() -> Component.literal("У тебя нет операции с таким номером."), false); return 0; }
        if (op.stashed == null) { ctx.getSource().sendSuccess(() -> Component.literal("На «Сонном горностае» нет выложенной карты."), false); return 0; }
        PlayerState targetPlayer = null;
        TargetRef ref = null;
        if (targetName != null) {
            targetPlayer = game.getPlayerByName(targetName);
            if (targetPlayer == null) { ctx.getSource().sendSuccess(() -> Component.literal("В игре нет игрока с именем: " + targetName), false); return 0; }
            ref = TargetRef.parse(targetSpec);
            if (ref == null) { ctx.getSource().sendSuccess(() -> Component.literal("Цель указывается как t3 или o1."), false); return 0; }
        }
        String msg = game.playStashed(level, state, op, targetPlayer, ref);
        if (msg == null) { ctx.getSource().sendSuccess(() -> Component.literal("Карту из стэша так разыграть нельзя (нужна цель или это не атака/действие)."), false); return 0; }
        level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
        return 1;
    }

    private static int showOwnOps(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) { context.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) { context.getSource().sendSuccess(() -> Component.literal("Ты не в игре."), false); return 0; }
        sendOps(player, state);
        return 1;
    }

    private static int showOps(CommandContext<CommandSourceStack> context, String name) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) { context.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        PlayerState target = game.getPlayerByName(name);
        if (target == null) { context.getSource().sendSuccess(() -> Component.literal("В игре нет игрока с именем: " + name), false); return 0; }
        sendOps(player, target);
        return 1;
    }

    private static void sendOps(ServerPlayer viewer, PlayerState target) {
        viewer.sendSystemMessage(Component.literal("=== Операции игрока " + target.name + " ==="));
        if (target.operations.isEmpty()) { viewer.sendSystemMessage(Component.literal("Нет инициированных операций.")); return; }
        for (int i = 0; i < target.operations.size(); i++) {
            OperationState op = target.operations.get(i);
            String line = "[" + (i + 1) + "] " + op.getName();
            if (op.maxResistance > 0) line += " | " + op.currentResistance + "/" + op.maxResistance;
            line += " | " + (op.used ? "использована" : "активна");
            if (op.stashed != null) line += " | (стэш)";
            viewer.sendSystemMessage(Component.literal(line));
        }
    }

    private static int react(CommandContext<CommandSourceStack> context, int slot) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) { context.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (game.pendingOrder == null) { context.getSource().sendSuccess(() -> Component.literal("Сейчас нет активного приказа для реакции."), false); return 0; }
        UUID reactorId = game.pendingOrder.reactionQueue.get(game.pendingOrder.queueIndex);
        if (!reactorId.equals(player.getUUID())) {
            PlayerState r = game.getPlayer(reactorId);
            String rn = r == null ? "?" : r.name;
            context.getSource().sendSuccess(() -> Component.literal("Сейчас реагировать может только: " + rn), false); return 0;
        }
        PlayerState reactor = game.getPlayer(reactorId);
        if (slot < 1 || slot > reactor.hand.size()) { context.getSource().sendSuccess(() -> Component.literal("На руке нет карты с таким номером."), false); return 0; }
        CardInstance card = reactor.hand.get(slot - 1);
        if (!game.canReactWith(card)) { context.getSource().sendSuccess(() -> Component.literal("Эта карта не может реагировать на данный приказ."), false); return 0; }
        reactor.hand.remove(slot - 1);
        game.resolveReaction(level, reactor, card);
        return 1;
    }

    private static int reactPass(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) { context.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (game.pendingOrder == null) { context.getSource().sendSuccess(() -> Component.literal("Сейчас нет активного приказа для реакции."), false); return 0; }
        UUID reactorId = game.pendingOrder.reactionQueue.get(game.pendingOrder.queueIndex);
        if (!reactorId.equals(player.getUUID())) {
            PlayerState r = game.getPlayer(reactorId);
            String rn = r == null ? "?" : r.name;
            context.getSource().sendSuccess(() -> Component.literal("Сейчас реагировать может только: " + rn), false); return 0;
        }
        game.advanceReaction(level);
        return 1;
    }

    private static int showOwnTerritories(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) { context.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) { context.getSource().sendSuccess(() -> Component.literal("Ты не в игре. Используй /zvero game start"), false); return 0; }
        sendTerritories(player, state);
        return 1;
    }

    private static int showTerritories(CommandContext<CommandSourceStack> context, String name) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) { context.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        PlayerState target = game.getPlayerByName(name);
        if (target == null) { context.getSource().sendSuccess(() -> Component.literal("В игре нет игрока с именем: " + name), false); return 0; }
        sendTerritories(player, target);
        return 1;
    }

    private static void sendTerritories(ServerPlayer viewer, PlayerState target) {
        viewer.sendSystemMessage(Component.literal("=== Территории игрока " + target.name + " ==="));
        for (TerritorySlot slot : target.territories) {
            String line;
            if (slot.destroyed) line = "[" + (slot.slotIndex + 1) + "] §4УНИЧТОЖЕНО§r: " + slot.type.getDisplayName();
            else if (slot.revealed) {
                line = "[" + (slot.slotIndex + 1) + "] раскрыта: " + slot.type.getDisplayName();
                if (slot.type.isMilitaryObject()) line += " | ХП " + slot.currentHp + "/" + slot.maxHp + " (" + slot.type.getColorsRu() + ")";
                if (!slot.shields.isEmpty()) {
                    CardInstance top = slot.shields.get(slot.shields.size() - 1);
                    line += " | щит " + top.currentHp + "/" + top.value;
                }
            } else line = "[" + (slot.slotIndex + 1) + "] скрыта";
            viewer.sendSystemMessage(Component.literal(line));
        }
    }

    private static int arenaCreate(CommandContext<CommandSourceStack> ctx, int spacing) {
        ServerLevel level = ctx.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (!game.gameStarted) { ctx.getSource().sendSuccess(() -> Component.literal("Сначала начни игру: /zvero game start"), false); return 0; }
        ArenaManager.createArena(level, game, spacing);
        ctx.getSource().sendSuccess(() -> Component.literal("🏝 Арена создана: острова для " + game.players.size() + " игроков. Осмотр: /zvero arena visit <ник> <слот>"), false);
        return 1;
    }

    private static int arenaVisit(CommandContext<CommandSourceStack> ctx, String name, int slot) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) { ctx.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = ctx.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        PlayerState target = game.getPlayerByName(name);
        if (target == null) { ctx.getSource().sendSuccess(() -> Component.literal("В игре нет игрока с именем: " + name), false); return 0; }
        if (slot < 1 || slot > target.territories.size()) { ctx.getSource().sendSuccess(() -> Component.literal("Нет территории с таким номером."), false); return 0; }
        TerritorySlot t = target.territories.get(slot - 1);
        if (t.visualPos == null) { ctx.getSource().sendSuccess(() -> Component.literal("У этой территории ещё нет острова: /zvero arena create"), false); return 0; }
        player.teleportTo(t.visualPos.getX() + 0.5, t.visualPos.getY() + 4, t.visualPos.getZ() + 0.5);
        return 1;
    }

    private static int arenaSave(CommandContext<CommandSourceStack> ctx, String name, BlockPos a, BlockPos b) {
        if (!StructureStore.isValidName(name)) { ctx.getSource().sendSuccess(() -> Component.literal("Имя: строчные латинские буквы, цифры, _ (например hq)."), false); return 0; }
        ServerLevel level = ctx.getSource().getLevel();
        BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        BlockPos max = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        Vec3i size = new Vec3i(max.getX() - min.getX() + 1, max.getY() - min.getY() + 1, max.getZ() - min.getZ() + 1);
        long volume = (long) size.getX() * size.getY() * size.getZ();
        if (volume > 500000) { ctx.getSource().sendSuccess(() -> Component.literal("Слишком большой регион (максимум 500000 блоков)."), false); return 0; }
        try { StructureStore.save(level, name, min, size); } catch (IOException e) { ctx.getSource().sendSuccess(() -> Component.literal("Ошибка сохранения: " + e.getMessage()), false); return 0; }
        ctx.getSource().sendSuccess(() -> Component.literal("💾 Шаблон " + name + " сохранён (" + size.getX() + "×" + size.getY() + "×" + size.getZ() + ")."), false);
        return 1;
    }

    private static int arenaPaste(CommandContext<CommandSourceStack> ctx, String name, BlockPos pos) {
        ServerLevel level = ctx.getSource().getLevel();
        StructureTemplate template = StructureStore.load(name, level);
        if (template == null) { ctx.getSource().sendSuccess(() -> Component.literal("Шаблон не найден: " + name + ". Список: /zvero arena templates"), false); return 0; }
        template.placeInWorld(level, pos, pos, new StructurePlaceSettings(), level.getRandom(), 2);
        ctx.getSource().sendSuccess(() -> Component.literal("📐 Шаблон " + name + " вставлен в " + pos.getX() + " " + pos.getY() + " " + pos.getZ()), false);
        return 1;
    }

    private static int arenaTemplates(CommandContext<CommandSourceStack> ctx) {
        List<String> names = StructureStore.list();
        String list = names.isEmpty() ? "(пусто)" : String.join(", ", names);
        ctx.getSource().sendSuccess(() -> Component.literal("📚 Шаблоны: " + list), false);
        return 1;
    }
    private static int arenaRebuild(CommandContext<CommandSourceStack> ctx) {
        ServerLevel level = ctx.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (!game.gameStarted) {
            ctx.getSource().sendSuccess(() -> Component.literal("Сначала начни игру: /zvero game start"), false);
            return 0;
        }
        ArenaManager.rebuild(level, game, 32);
        ctx.getSource().sendSuccess(() -> Component.literal("🏝 Арена пересобрана: сплошные острова с клетками 16×16."), false);
        return 1;
    }

    private static int debugReveal(CommandContext<CommandSourceStack> context, int slot) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) { context.getSource().sendSuccess(() -> Component.literal("Команда доступна только игрокам."), false); return 0; }
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (game.gameOver) { context.getSource().sendSuccess(() -> Component.literal("Игра окончена. Начни новую: /zvero game start"), false); return 0; }
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) { context.getSource().sendSuccess(() -> Component.literal("Ты не в игре."), false); return 0; }
        if (slot < 1 || slot > state.territories.size()) { context.getSource().sendSuccess(() -> Component.literal("Нет территории с таким номером."), false); return 0; }
        TerritorySlot territory = state.territories.get(slot - 1);
        if (territory.revealed || territory.destroyed) { context.getSource().sendSuccess(() -> Component.literal("Эта территория уже раскрыта или уничтожена."), false); return 0; }
        territory.revealed = true;
        game.setDirty();
        String name = territory.type.getDisplayName();
        player.sendSystemMessage(Component.literal("Территория " + slot + " раскрыта: " + name));
        return 1;
    }

    private static int debugAddBot(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (!game.gameStarted) { context.getSource().sendSuccess(() -> Component.literal("Сначала начни игру: /zvero game start"), false); return 0; }
        if (game.gameOver) { context.getSource().sendSuccess(() -> Component.literal("Игра окончена. Начни новую: /zvero game start"), false); return 0; }
        PlayerState bot = game.addBot(level);
        context.getSource().sendSuccess(() -> Component.literal("🤖 Добавлен бот: " + bot.name), false);
        return 1;
    }

    private static int debugDestroy(CommandContext<CommandSourceStack> ctx, String targetName, String targetSpec) {
        ServerLevel level = ctx.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        if (!game.gameStarted) { ctx.getSource().sendSuccess(() -> Component.literal("Игра ещё не начата."), false); return 0; }
        if (game.gameOver) { ctx.getSource().sendSuccess(() -> Component.literal("Игра окончена. Начни новую: /zvero game start"), false); return 0; }
        PlayerState target = game.getPlayerByName(targetName);
        if (target == null) { ctx.getSource().sendSuccess(() -> Component.literal("В игре нет игрока с именем: " + targetName), false); return 0; }
        TargetRef ref = TargetRef.parse(targetSpec);
        if (ref == null) { ctx.getSource().sendSuccess(() -> Component.literal("Цель указывается как t3 или o1."), false); return 0; }
        if (ref.isOp) {
            OperationState op = game.getOperation(target, ref.index);
            if (op == null) { ctx.getSource().sendSuccess(() -> Component.literal("У цели нет операции с таким номером."), false); return 0; }
            game.destroyOperation(target, op);
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal("🧨 debug: уничтожена операция " + op.getName() + " игрока " + target.name), false);
        } else {
            TerritorySlot t = game.getTerritory(target, ref.index);
            if (t == null || t.destroyed) { ctx.getSource().sendSuccess(() -> Component.literal("Территория не найдена или уже уничтожена."), false); return 0; }
            t.revealed = true;
            game.destroyTerritory(t);
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal("🧨 debug: уничтожена территория #" + (t.slotIndex + 1) + " (" + t.type.getDisplayName() + ") игрока " + target.name), false);
        }
        if (game.checkElimination(target)) {
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal("§4Игрок " + target.name + " потерял все военные объекты и выбывает из игры!"), false);
        }
        game.checkGameOver(level);
        return 1;
    }
    private static int reconPick(CommandContext<CommandSourceStack> ctx, String csv) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;
        ServerLevel level = ctx.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) return 0;
        List<Integer> slots = new ArrayList<>();
        for (String s : csv.split("[,\\s]+")) {
            if (s.isEmpty()) continue;
            try { slots.add(Integer.parseInt(s) - 1); } catch (Exception e) {
                ctx.getSource().sendSuccess(() -> Component.literal("Некорректный список слотов."), false);
                return 0;
            }
        }
        String msg = game.applyReconPick(level, state, slots);
        if (msg == null) { ctx.getSource().sendSuccess(() -> Component.literal("Нет активной разведки для выбора."), false); return 0; }
        level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
        return 1;
    }

    private static int camoEdit(CommandContext<CommandSourceStack> ctx, String args) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;
        ServerLevel level = ctx.getSource().getLevel();
        ZveroGame game = ZveroGame.get(level);
        PlayerState state = game.getPlayer(player.getUUID());
        if (state == null) return 0;
        List<Integer> hide = new ArrayList<>();
        List<Integer> perm = null;
        boolean random = false;
        String mode = "";
        for (String t : args.trim().split("\\s+")) {
            if (t.equals("hide")) { mode = "hide"; continue; }
            if (t.equals("perm")) { mode = "perm"; perm = new ArrayList<>(); continue; }
            if (t.equals("random")) { random = true; mode = ""; continue; }
            if (t.isEmpty()) continue;
            List<Integer> list = mode.equals("perm") ? perm : hide;
            for (String num : t.split(",")) {
                try { list.add(Integer.parseInt(num) - (mode.equals("perm") ? 1 : 1)); } catch (Exception ignored) {}
            }
        }
        String msg = game.applyCamoEdit(level, state, hide, perm, random);
        if (msg == null) { ctx.getSource().sendSuccess(() -> Component.literal("Нет активной маскировки для редактирования."), false); return 0; }
        level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
        return 1;
    }
}

