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
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class MeteorSpawner {
    private static final Random RANDOM = new Random();

    // 5 أيام حقيقية بالملي ثانية (لتغييرها إلى أسبوع حقيقي غيّر 5 إلى 7)
    private static final long REAL_DAYS = 5L;
    private static final long COOLDOWN_MS = REAL_DAYS * 24L * 60L * 60L * 1000L;

    private static long nextMeteorTimeMs = 0L;
    private static int saveTickCounter = 0;

    private static final List<Item> STONES = List.of(
            ModItems.SPACE_STONE,
            ModItems.POWER_STONE,
            ModItems.REALITY_STONE,
            ModItems.TIME_STONE,
            ModItems.SOUL_STONE
    );

    private static final SuggestionProvider<ServerCommandSource> STONE_SUGGESTIONS = (context, builder) ->
            CommandSource.suggestMatching(List.of("space", "power", "reality", "time", "soul", "random"), builder);

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(MeteorSpawner::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(MeteorSpawner::onServerStopping);
        ServerTickEvents.END_SERVER_TICK.register(MeteorSpawner::onServerTick);
        registerCommands();
    }

    private static void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(CommandManager.literal("meteor")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(context -> summonMeteorForSource(context.getSource(), "random"))
                        .then(CommandManager.argument("stone", StringArgumentType.word())
                                .suggests(STONE_SUGGESTIONS)
                                .executes(context -> {
                                    String stoneArg = StringArgumentType.getString(context, "stone");
                                    return summonMeteorForSource(context.getSource(), stoneArg);
                                })))
        );
    }

    private static int summonMeteorForSource(ServerCommandSource source, String stoneArg) {
        ServerWorld world = source.getWorld();
        if (world == null) {
            source.sendError(Text.literal("❌ تعذر الوصول إلى العالم."));
            return 0;
        }

        Item chosenStone = resolveStone(stoneArg);
        if (chosenStone == null) {
            source.sendError(Text.literal("❌ نوع الحجر غير معروف. استخدم: space, power, reality, time, soul, random"));
            return 0;
        }

        int centerX;
        int centerZ;
        if (source.getPlayer() != null) {
            ServerPlayerEntity player = source.getPlayer();
            centerX = player.getBlockX() + (RANDOM.nextInt(31) - 15);
            centerZ = player.getBlockZ() + (RANDOM.nextInt(31) - 15);
        } else {
            centerX = (int) Math.floor(source.getPosition().x);
            centerZ = (int) Math.floor(source.getPosition().z);
        }

        int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, centerX, centerZ);
        spawnMeteorAt(source.getServer(), world, centerX, y, centerZ, chosenStone);
        source.sendFeedback(() -> Text.literal("✅ تم استدعاء نيزك بالحجر المطلوب عند X: " + centerX + " | Y: " + y + " | Z: " + centerZ), true);
        return 1;
    }

    private static Item resolveStone(String stoneArg) {
        if (stoneArg == null || stoneArg.isBlank() || stoneArg.equalsIgnoreCase("random")) {
            return STONES.get(RANDOM.nextInt(STONES.size()));
        }
        return switch (stoneArg.toLowerCase(Locale.ROOT)) {
            case "space", "space_stone" -> ModItems.SPACE_STONE;
            case "power", "power_stone" -> ModItems.POWER_STONE;
            case "reality", "reality_stone" -> ModItems.REALITY_STONE;
            case "time", "time_stone" -> ModItems.TIME_STONE;
            case "soul", "soul_stone" -> ModItems.SOUL_STONE;
            default -> null;
        };
    }

    private static void spawnMeteorAt(MinecraftServer server, ServerWorld world, int x, int y, int z, Item chosenStone) {
        // انفجار بدون نار (createFire = false)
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

        ItemEntity stoneEntity = new ItemEntity(world, x + 0.5, y + 1.0, z + 0.5, new ItemStack(chosenStone));
        stoneEntity.setGlowing(true);
        world.spawnEntity(stoneEntity);

        Text announcement = Text.literal(
                "☄️ سقط نيزك جديد! الإحداثيات: X: " + x + " | Y: " + y + " | Z: " + z
        );
        server.getPlayerManager().broadcast(announcement, false);
    }

    private static void onServerStarted(MinecraftServer server) {
        long now = System.currentTimeMillis();
        Path stateFile = getStateFile(server);

        if (Files.exists(stateFile)) {
            try {
                String content = Files.readString(stateFile, StandardCharsets.UTF_8).trim();
                long savedTarget = Long.parseLong(content);
                nextMeteorTimeMs = (savedTarget > now) ? savedTarget : (now + COOLDOWN_MS);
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
    }

    private static void onServerTick(MinecraftServer server) {
        long now = System.currentTimeMillis();

        saveTickCounter++;
        if (saveTickCounter >= 400) {
            saveTickCounter = 0;
            saveState(server);
        }

        if (nextMeteorTimeMs == 0L) {
            nextMeteorTimeMs = now + COOLDOWN_MS;
            saveState(server);
            return;
        }

        if (now < nextMeteorTimeMs) {
            return;
        }

        nextMeteorTimeMs = now + COOLDOWN_MS;
        saveState(server);

        ServerWorld overworld = server.getWorld(World.OVERWORLD);
        if (overworld == null || overworld.getPlayers().isEmpty()) {
            return;
        }

        List<ServerPlayerEntity> players = overworld.getPlayers();
        ServerPlayerEntity targetPlayer = players.get(RANDOM.nextInt(players.size()));

int minDist = 300;
int maxDist = 550;

int distX = minDist + RANDOM.nextInt(maxDist - minDist + 1);
int distZ = minDist + RANDOM.nextInt(maxDist - minDist + 1);

int offsetX = RANDOM.nextBoolean() ? distX : -distX;
int offsetZ = RANDOM.nextBoolean() ? distZ : -distZ;
        

        int x = targetPlayer.getBlockX() + offsetX;
        int z = targetPlayer.getBlockZ() + offsetZ;
        int y = overworld.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);

        Item chosenStone = STONES.get(RANDOM.nextInt(STONES.size()));
        spawnMeteorAt(server, overworld, x, y, z, chosenStone);
    }

    private static Path getStateFile(MinecraftServer server) {
        return server.getSavePath(WorldSavePath.ROOT).resolve("tamara501_next_meteor.txt");
    }

    private static void saveState(MinecraftServer server) {
        try {
            Path stateFile = getStateFile(server);
            Files.createDirectories(stateFile.getParent());
            Files.writeString(stateFile, Long.toString(nextMeteorTimeMs), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }
    }
