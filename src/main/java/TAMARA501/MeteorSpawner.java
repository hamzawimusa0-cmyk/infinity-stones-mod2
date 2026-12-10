
package TAMARA501;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.command.CommandSource;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class MeteorSpawner {

    private static final Random RANDOM = new Random();

    // نيزك جديد كل خمسة أيام حقيقية
    private static final long REAL_DAYS = 5L;
    private static final long COOLDOWN_MS =
            REAL_DAYS * 24L * 60L * 60L * 1000L;

    // 30 دقيقة لعب فعلي = 36,000 tick
    private static final int RESPAWN_TICKS = 30 * 60 * 20;

    private static long nextMeteorTimeMs = 0L;
    private static int saveTickCounter = 0;

    // الحجر الذي لم يسبق إطلاقه لا يكون موجوداً في هذه القائمة.
    // الحجر الذي أطلقناه يبدأ عداده من صفر.
    private static final Map<String, Integer> stoneTimers =
            new HashMap<>();

    private static final List<Item> STONES = List.of(
            ModItems.SPACE_STONE,
            ModItems.POWER_STONE,
            ModItems.REALITY_STONE,
            ModItems.TIME_STONE,
            ModItems.SOUL_STONE
    );

    private static final SuggestionProvider<ServerCommandSource>
            STONE_SUGGESTIONS = (context, builder) ->
            CommandSource.suggestMatching(
                    List.of("space", "power", "reality",
                            "time", "soul", "random"),
                    builder
            );

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(
                MeteorSpawner::onServerStarted
        );

        ServerLifecycleEvents.SERVER_STOPPING.register(
                MeteorSpawner::onServerStopping
        );

        ServerTickEvents.END_SERVER_TICK.register(
                MeteorSpawner::onServerTick
        );

        registerCommands();
    }

    private static void registerCommands() {
        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) ->

                dispatcher.register(
                        CommandManager.literal("meteor")
                                .requires(source ->
                                        source.hasPermissionLevel(2)
                                )
                                .executes(context ->
                                        summonMeteorForSource(
                                                context.getSource(),
                                                "random"
                                        )
                                )
                                .then(
                                        CommandManager.argument(
                                                "stone",
                                                StringArgumentType.word()
                                        )
                                        .suggests(STONE_SUGGESTIONS)
                                        .executes(context ->
                                                summonMeteorForSource(
                                                        context.getSource(),
                                                        StringArgumentType.getString(
                                                                context,
                                                                "stone"
                                                        )
                                                )
                                        )
                                )
                )
        );
    }

    private static int summonMeteorForSource(
            ServerCommandSource source,
            String stoneArg
    ) {
        MinecraftServer server = source.getServer();
        ServerWorld world = source.getWorld();

        List<Item> available = getUnusedStones();

        if (available.isEmpty()) {
            source.sendError(Text.literal(
                    "لا توجد أحجار جديدة متاحة للاستدعاء."
            ));
            return 0;
        }

        Item chosenStone;

        if (stoneArg == null ||
                stoneArg.equalsIgnoreCase("random")) {

            chosenStone = available.get(
                    RANDOM.nextInt(available.size())
            );

        } else {
            chosenStone = resolveStone(stoneArg);

            if (chosenStone == null) {
                source.sendError(Text.literal(
                        "نوع الحجر غير معروف."
                ));
                return 0;
            }

            if (stoneTimers.containsKey(getStoneId(chosenStone))) {
                source.sendError(Text.literal(
                        "هذا الحجر سبق إطلاقه. لن يتم إنشاء نسخة إضافية."
                ));
                return 0;
            }
        }

        int centerX;
        int centerZ;

        if (source.getPlayer() != null) {
            ServerPlayerEntity player = source.getPlayer();

            centerX = player.getBlockX() +
                    (RANDOM.nextInt(31) - 15);

            centerZ = player.getBlockZ() +
                    (RANDOM.nextInt(31) - 15);

        } else {
            centerX = (int) Math.floor(source.getPosition().x);
            centerZ = (int) Math.floor(source.getPosition().z);
        }

        int y = world.getTopY(
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                centerX,
                centerZ
        );

        spawnMeteorAt(
                server,
                world,
                centerX,
                y,
                centerZ,
                chosenStone
        );

        source.sendFeedback(
                () -> Text.literal(
                        "تم استدعاء النيزك عند X: " +
                        centerX + " | Y: " + y +
                        " | Z: " + centerZ
                ),
                true
        );

        return 1;
    }

    private static Item resolveStone(String stoneArg) {
        if (stoneArg == null || stoneArg.isBlank()) {
            return null;
        }

        return switch (stoneArg.toLowerCase(Locale.ROOT)) {
            case "space", "space_stone" ->
                    ModItems.SPACE_STONE;

            case "power", "power_stone" ->
                    ModItems.POWER_STONE;

            case "reality", "reality_stone" ->
                    ModItems.REALITY_STONE;

            case "time", "time_stone" ->
                    ModItems.TIME_STONE;

            case "soul", "soul_stone" ->
                    ModItems.SOUL_STONE;

            default -> null;
        };
    }

    private static List<Item> getUnusedStones() {
        List<Item> available = new ArrayList<>();

        for (Item stone : STONES) {
            if (!stoneTimers.containsKey(getStoneId(stone))) {
                available.add(stone);
            }
        }

        return available;
    }

    private static String getStoneId(Item stone) {
        return Registries.ITEM.getId(stone).toString();
    }

    private static void spawnMeteorAt(
            MinecraftServer server,
            ServerWorld world,
            int x,
            int y,
            int z,
            Item chosenStone
    ) {
        // انفجار دون إشعال النار
        world.createExplosion(
                null,
                null,
                null,
                x + 0.5,
                y + 0.5,
                z + 0.5,
                3.0f,
                false,
                World.ExplosionSourceType.NONE
        );

        ItemEntity stoneEntity = new ItemEntity(
                world,
                x + 0.5,
                y + 1.0,
                z + 0.5,
                new ItemStack(chosenStone)
        );

        stoneEntity.setGlowing(true);
        world.spawnEntity(stoneEntity);

        // تسجيل الحجر وبدء عداد فقدانه
        stoneTimers.put(getStoneId(chosenStone), 0);
        saveStoneTimers(server);

        Text announcement = Text.literal(
                "☄️ سقط نيزك جديد! الإحداثيات | X: " +
                x + " | Y: " + y + " | Z: " + z
        );

        server.getPlayerManager().broadcast(
                announcement,
                false
        );
    }

    private static void onServerStarted(MinecraftServer server) {
        long now = System.currentTimeMillis();

        loadStoneTimers(server);

        Path stateFile = getStateFile(server);

        if (Files.exists(stateFile)) {
            try {
                String content = Files.readString(
                        stateFile,
                        StandardCharsets.UTF_8
                ).trim();

                long savedTarget = Long.parseLong(content);

                nextMeteorTimeMs = savedTarget > now
                        ? savedTarget
                        : now + COOLDOWN_MS;

            } catch (Exception e) {
                nextMeteorTimeMs = now + COOLDOWN_MS;
            }

        } else {
            nextMeteorTimeMs = now + COOLDOWN_MS;
            saveState(server);
        }
    }

    private static void onServerStopping(MinecraftServer server) {
        saveState(server);
        saveStoneTimers(server);
    }

    private static void onServerTick(MinecraftServer server) {

        // لا نحسب وقت إعادة الظهور إذا لم يكن هناك لاعبون.
        if (server.getPlayerManager().getPlayerList().isEmpty()) {
            return;
        }

        // عداد اللعب الفعلي للأحجار
        for (Item stone : STONES) {

            String id = getStoneId(stone);

            if (!stoneTimers.containsKey(id)) {
                continue;
            }

            if (isStonePresent(server, stone)) {
                stoneTimers.put(id, 0);
                continue;
            }

            int ticks = stoneTimers.get(id) + 1;
            stoneTimers.put(id, ticks);

            if (ticks >= RESPAWN_TICKS) {
                respawnLostStone(server, stone);
            }
        }

        // حفظ العدادات دورياً
        saveTickCounter++;

        if (saveTickCounter >= 400) {
            saveTickCounter = 0;
            saveState(server);
            saveStoneTimers(server);
        }

        // موعد النيزك الدوري
        long now = System.currentTimeMillis();

        if (nextMeteorTimeMs == 0L) {
            nextMeteorTimeMs = now + COOLDOWN_MS;
            saveState(server);
            return;
        }

        if (now < nextMeteorTimeMs) {
            return;
        }

        List<Item> availableStones = getUnusedStones();

        if (availableStones.isEmpty()) {
            nextMeteorTimeMs = now + COOLDOWN_MS;
            saveState(server);
            return;
        }

        ServerWorld overworld = server.getWorld(World.OVERWORLD);

        if (overworld == null || overworld.getPlayers().isEmpty()) {
            return;
        }

        ServerPlayerEntity targetPlayer =
                overworld.getPlayers().get(
                        RANDOM.nextInt(overworld.getPlayers().size())
                );

        // مسافة شعاعية حقيقية بين 500 و800 بلوك
        int distance = 500 + RANDOM.nextInt(301);

        double angle = RANDOM.nextDouble() * Math.PI * 2.0;

        int x = targetPlayer.getBlockX() +
                (int) Math.round(Math.cos(angle) * distance);

        int z = targetPlayer.getBlockZ() +
                (int) Math.round(Math.sin(angle) * distance);

        int y = overworld.getTopY(
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                x,
                z
        );

        Item chosenStone = availableStones.get(
                RANDOM.nextInt(availableStones.size())
        );

        spawnMeteorAt(
                server,
                overworld,
                x,
                y,
                z,
                chosenStone
        );

        nextMeteorTimeMs = now + COOLDOWN_MS;
        saveState(server);
    }

    private static void respawnLostStone(
            MinecraftServer server,
            Item stone
    ) {
        ServerWorld overworld = server.getWorld(World.OVERWORLD);

        if (overworld == null || overworld.getPlayers().isEmpty()) {
            return;
        }

        ServerPlayerEntity player =
                overworld.getPlayers().get(
                        RANDOM.nextInt(overworld.getPlayers().size())
                );

        int distance = 500 + RANDOM.nextInt(301);
        double angle = RANDOM.nextDouble() * Math.PI * 2.0;

        int x = player.getBlockX() +
                (int) Math.round(Math.cos(angle) * distance);

        int z = player.getBlockZ() +
                (int) Math.round(Math.sin(angle) * distance);

        int y = overworld.getTopY(
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                x,
                z
        );

        spawnMeteorAt(
                server,
                overworld,
                x,
                y,
                z,
                stone
        );
    }

    private static boolean isStonePresent(
            MinecraftServer server,
            Item stone
    ) {
        // فحص مخازن اللاعبين
        for (ServerPlayerEntity player :
                server.getPlayerManager().getPlayerList()) {

            for (int i = 0;
                    i < player.getInventory().size();
                    i++) {

                ItemStack stack =
                        player.getInventory().getStack(i);

                if (!stack.isEmpty() && stack.isOf(stone)) {
                    return true;
                }
            }
        }

        // فحص الأغراض الملقاة في العوالم المحملة
        for (ServerWorld world : server.getWorlds()) {

            for (var entity : world.iterateEntities()) {

                if (entity instanceof ItemEntity itemEntity) {

                    ItemStack stack = itemEntity.getStack();

                    if (!stack.isEmpty() && stack.isOf(stone)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private static Path getStoneTimersFile(
            MinecraftServer server
    ) {
        return server.getSavePath(WorldSavePath.ROOT)
                .resolve("tamara501_stone_timers.txt");
    }

    private static void saveStoneTimers(
            MinecraftServer server
    ) {
        try {
            Path file = getStoneTimersFile(server);

            Files.createDirectories(file.getParent());

            List<String> lines = new ArrayList<>();

            for (Map.Entry<String, Integer> entry :
                    stoneTimers.entrySet()) {

                lines.add(
                        entry.getKey() + "=" + entry.getValue()
                );
            }

            Files.write(
                    file,
                    lines,
                    StandardCharsets.UTF_8
            );

        } catch (IOException ignored) {
        }
    }

    private static void loadStoneTimers(
            MinecraftServer server
    ) {
        stoneTimers.clear();

        Path file = getStoneTimersFile(server);

        if (!Files.exists(file)) {
            return;
        }

        try {
            for (String line :
                    Files.readAllLines(file, StandardCharsets.UTF_8)) {

                String[] parts = line.split("=");

                if (parts.length != 2) {
                    continue;
                }

                try {
                    stoneTimers.put(
                            parts[0].trim(),
                            Math.max(0, Integer.parseInt(parts[1].trim()))
                    );
                } catch (NumberFormatException ignored) {
                }
            }

        } catch (IOException ignored) {
        }
    }

    private static Path getStateFile(
            MinecraftServer server
    ) {
        return server.getSavePath(WorldSavePath.ROOT)
                .resolve("tamara501_next_meteor.txt");
    }

    private static void saveState(
            MinecraftServer server
    ) {
        try {
            Path stateFile = getStateFile(server);

            Files.createDirectories(stateFile.getParent());

            Files.writeString(
                    stateFile,
                    Long.toString(nextMeteorTimeMs),
                    StandardCharsets.UTF_8
            );

        } catch (IOException ignored) {
        }
    }
}
