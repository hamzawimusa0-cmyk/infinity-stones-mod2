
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
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Style;
import net.minecraft.util.Formatting;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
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
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class MeteorSpawner {

    private static final Random RANDOM = new Random();

    // نيزك طبيعي جديد بعد مدة عشوائية بين يومين وثلاثة أيام حقيقية.
    private static final long DAY_MS = 24L * 60L * 60L * 1000L;

    private static long getRandomMeteorCooldownMs() {
        return 2L * DAY_MS + RANDOM.nextLong(DAY_MS + 1L);
    }

    // 30 دقيقة لعب فعلي = 36,000 tick
    private static final int RESPAWN_TICKS = 30 * 60 * 20;

    private static long nextMeteorTimeMs = 0L;
    private static int saveTickCounter = 0;

    // الأحجار التي سبق إطلاقها وعدّاد فقدانها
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
                                .requires(MeteorSpawner::hasMeteorPermission)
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

    /**
     * Supports both the legacy permission-level API and the 1.21.11
     * permission predicate API without linking directly to either newer
     * or removed Minecraft methods.
     */
    private static boolean hasMeteorPermission(ServerCommandSource source) {
        try {
            Method legacyCheck = ServerCommandSource.class.getMethod(
                    "hasPermissionLevel",
                    int.class
            );
            return Boolean.TRUE.equals(legacyCheck.invoke(source, 2));
        } catch (NoSuchMethodException legacyApiMissing) {
            try {
                Class<?> permissionCheckClass = Class.forName(
                        "net.minecraft.command.permission.PermissionCheck"
                );
                Field gamemasterCheck = CommandManager.class.getField(
                        "GAMEMASTERS_CHECK"
                );
                Object check = gamemasterCheck.get(null);

                Method factory = CommandManager.class.getMethod(
                        "requirePermissionLevel",
                        permissionCheckClass
                );
                Object predicate = factory.invoke(null, check);

                for (Method method : predicate.getClass().getMethods()) {
                    if (method.getName().equals("test")
                            && method.getParameterCount() == 1
                            && method.getParameterTypes()[0].isAssignableFrom(source.getClass())) {
                        return Boolean.TRUE.equals(method.invoke(predicate, source));
                    }
                }

                throw new NoSuchMethodException(
                        "Permission predicate has no compatible test method"
                );
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(
                        "Could not verify meteor command permissions",
                        exception
                );
            }
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                    "Could not verify legacy meteor command permissions",
                    exception
            );
        }
    }

    private static int summonMeteorForSource(
            ServerCommandSource source,
            String stoneArg
    ) {
        MinecraftServer server = source.getServer();
        ServerWorld world = source.getWorld();

        List<Item> available = getUnusedStones(server);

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

            String stoneId = getStoneId(chosenStone);

            if (stoneTimers.containsKey(stoneId)) {
                source.sendError(Text.literal(
                        "هذا الحجر سبق إطلاقه. لن يتم إنشاء نسخة إضافية."
                ));
                return 0;
            }

            if (isStonePresent(server, chosenStone)) {
                stoneTimers.put(stoneId, 0);
                saveStoneTimers(server);

                source.sendError(Text.literal(
                        "هذا الحجر موجود بالفعل. لن يتم إنشاء نسخة إضافية."
                ));
                return 0;
            }
        }

        // حتى الاستدعاء اليدوي يضع النيزك على بعد 500 إلى 800 بلوك.
        int originX;
        int originZ;

        if (source.getPlayer() != null) {
            ServerPlayerEntity player = source.getPlayer();
            originX = player.getBlockX();
            originZ = player.getBlockZ();
        } else {
            originX = (int) Math.floor(source.getPosition().x);
            originZ = (int) Math.floor(source.getPosition().z);
        }

        BlockPos spawnPos = findLandSpawn(world, originX, originZ);

        if (spawnPos == null) {
            source.sendError(Text.literal(
                    "تعذر العثور على موقع يابسة مناسب للنيزك ضمن المسافة المطلوبة."
            ));
            return 0;
        }

        int centerX = spawnPos.getX();
        int y = spawnPos.getY();
        int centerZ = spawnPos.getZ();

        spawnMeteorAt(
                server,
                world,
                centerX,
                y,
                centerZ,
                chosenStone,
                false
        );

        source.sendFeedback(
                () -> Text.literal("تم استدعاء النيزك عند ")
                        .append(createTeleportCoordinates(centerX, y, centerZ)),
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

    private static List<Item> getUnusedStones(
            MinecraftServer server
    ) {
        List<Item> available = new ArrayList<>();
        boolean changed = false;

        for (Item stone : STONES) {
            String id = getStoneId(stone);

            if (stoneTimers.containsKey(id)) {
                continue;
            }

            // إذا وجدنا حجرًا قديمًا موجودًا بالفعل،
            // نسجله حتى لا ينشئ المود نسخة إضافية منه.
            if (isStonePresent(server, stone)) {
                stoneTimers.put(id, 0);
                changed = true;
                continue;
            }

            available.add(stone);
        }

        if (changed) {
            saveStoneTimers(server);
        }

        return available;
    }

    private static String getStoneId(Item stone) {
        return Registries.ITEM.getId(stone).toString();
    }


    /**
     * يبحث عن سطح يابسة صالح، بعد توليد المنطقة أولًا.
     * يرفض البحار والمحيطات والأنهار وأي سطح مغمور بالماء.
     */
    private static BlockPos findLandSpawn(
            ServerWorld world,
            int originX,
            int originZ
    ) {
        for (int attempt = 0; attempt < 100; attempt++) {
            int distance = 500 + RANDOM.nextInt(301);
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;

            int x = originX +
                    (int) Math.round(Math.cos(angle) * distance);
            int z = originZ +
                    (int) Math.round(Math.sin(angle) * distance);

            // ضمان تحميل/توليد المنطقة قبل قراءة ارتفاع السطح.
            world.getChunk(x >> 4, z >> 4);

            int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y <= world.getBottomY()) {
                continue;
            }

            BlockPos surfacePos = new BlockPos(x, y - 1, z);
            var surfaceState = world.getBlockState(surfacePos);

            if (!surfaceState.getFluidState().isEmpty()
                    || !surfaceState.isSolidBlock(world, surfacePos)) {
                continue;
            }

            String biomePath = world.getBiome(surfacePos)
                    .getKey()
                    .map(key -> key.getValue().getPath())
                    .orElse("");

            if (biomePath.contains("ocean")
                    || biomePath.contains("river")) {
                continue;
            }

            return new BlockPos(x, y, z);
        }

        return null;
    }

    private static ClickEvent createRunCommandClickEvent(String command) {
        // ClickEvent constructors changed in later Minecraft 1.21.x versions.
        try {
            Class<?> runCommandClass = Class.forName(
                    "net.minecraft.text.ClickEvent$RunCommand"
            );
            Constructor<?> constructor = runCommandClass.getConstructor(String.class);
            return (ClickEvent) constructor.newInstance(command);
        } catch (ReflectiveOperationException ignored) {
            try {
                Class<?> actionClass = Class.forName("net.minecraft.text.ClickEvent$Action");
                @SuppressWarnings({"rawtypes", "unchecked"})
                Object runCommand = Enum.valueOf((Class<? extends Enum>) actionClass, "RUN_COMMAND");
                Constructor<ClickEvent> constructor = ClickEvent.class.getConstructor(
                        actionClass, String.class
                );
                return constructor.newInstance(runCommand, command);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("No compatible run-command click event", exception);
            }
        }
    }

    private static net.minecraft.text.HoverEvent createShowTextHoverEvent(Text text) {
        // HoverEvent changed from Action + Text to typed ShowText in later 1.21.x.
        try {
            Class<?> showTextClass = Class.forName("net.minecraft.text.HoverEvent$ShowText");
            Constructor<?> constructor = showTextClass.getConstructor(Text.class);
            return (net.minecraft.text.HoverEvent) constructor.newInstance(text);
        } catch (ReflectiveOperationException ignored) {
            try {
                Class<?> actionClass = Class.forName("net.minecraft.text.HoverEvent$Action");
                @SuppressWarnings({"rawtypes", "unchecked"})
                Object showText = Enum.valueOf((Class<? extends Enum>) actionClass, "SHOW_TEXT");
                Constructor<net.minecraft.text.HoverEvent> constructor =
                        net.minecraft.text.HoverEvent.class.getConstructor(actionClass, Text.class);
                return constructor.newInstance(showText, text);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("No compatible show-text hover event", exception);
            }
        }
    }

    private static Object getPlayerWorld(ServerPlayerEntity player) {
        // The player world accessor was renamed during the 1.21 series.
        for (String methodName : new String[]{"getEntityWorld", "getServerWorld", "getWorld"}) {
            try {
                return player.getClass().getMethod(methodName).invoke(player);
            } catch (ReflectiveOperationException ignored) {
                // Try the next accessor supported by this Minecraft version.
            }
        }
        throw new IllegalStateException("Could not access the player's world");
    }

    private static Text createTeleportCoordinates(int x, int y, int z) {
        String command = "/tp " + x + " " + y + " " + z;
        Style style = Style.EMPTY
                .withColor(Formatting.GREEN)
                .withClickEvent(createRunCommandClickEvent(command))
                .withHoverEvent(createShowTextHoverEvent(
                        Text.literal("اضغط للانتقال إلى موقع النيزك")
                ));

        return Text.literal("[" + x + " " + y + " " + z + "]").setStyle(style);
    }

    private static void announceNaturalMeteor(
            MinecraftServer server,
            ServerWorld world,
            int x,
            int y,
            int z
    ) {
        Text title = Text.literal("☄️ سقط نيزك جديد!");
        Text subtitle = Text.literal("الإحداثيات: " + x + " " + y + " " + z);

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (getPlayerWorld(player) == world) {
                player.networkHandler.sendPacket(new TitleS2CPacket(title));
                player.networkHandler.sendPacket(new SubtitleS2CPacket(subtitle));
            }
        }
    }

    private static void spawnMeteorAt(
            MinecraftServer server,
            ServerWorld world,
            int x,
            int y,
            int z,
            Item chosenStone,
            boolean naturalAnnouncement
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

        if (naturalAnnouncement) {
            announceNaturalMeteor(server, world, x, y, z);
        }
    }

    private static void onServerStarted(MinecraftServer server) {
        long now = System.currentTimeMillis();

        loadStoneTimers(server);
        migrateLegacySpawnedStones(server);

        Path stateFile = getStateFile(server);

        if (Files.exists(stateFile)) {
            try {
                String content = Files.readString(
                        stateFile,
                        StandardCharsets.UTF_8
                ).trim();

                long savedTarget = Long.parseLong(content);

                nextMeteorTimeMs = savedTarget > now
                        ? Math.min(savedTarget, now + getRandomMeteorCooldownMs())
                        : now + getRandomMeteorCooldownMs();

            } catch (Exception e) {
                nextMeteorTimeMs = now + getRandomMeteorCooldownMs();
            }

        } else {
            nextMeteorTimeMs = now + getRandomMeteorCooldownMs();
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

        if (saveTickCounter >= 100) {
            saveTickCounter = 0;
            saveState(server);
            saveStoneTimers(server);
        }

        // موعد النيزك الدوري
        long now = System.currentTimeMillis();

        if (nextMeteorTimeMs == 0L) {
            nextMeteorTimeMs = now + getRandomMeteorCooldownMs();
            saveState(server);
            return;
        }

        if (now < nextMeteorTimeMs) {
            return;
        }

        List<Item> availableStones = getUnusedStones(server);

        if (availableStones.isEmpty()) {
            nextMeteorTimeMs = now + getRandomMeteorCooldownMs();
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

        // اختيار موقع يابسة مولّد فعليًا على بعد 500 إلى 800 بلوك.
        BlockPos spawnPos = findLandSpawn(
                overworld,
                targetPlayer.getBlockX(),
                targetPlayer.getBlockZ()
        );

        if (spawnPos == null) {
            // لا نسقط الحجر في البحر أو تحت العالم؛ نعيد المحاولة لاحقًا.
            nextMeteorTimeMs = now + 60L * 60L * 1000L;
            saveState(server);
            return;
        }

        int x = spawnPos.getX();
        int y = spawnPos.getY();
        int z = spawnPos.getZ();

        Item chosenStone = availableStones.get(
                RANDOM.nextInt(availableStones.size())
        );

        spawnMeteorAt(
                server,
                overworld,
                x,
                y,
                z,
                chosenStone,
                true
        );

        nextMeteorTimeMs = now + getRandomMeteorCooldownMs();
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

        BlockPos spawnPos = findLandSpawn(
                overworld,
                player.getBlockX(),
                player.getBlockZ()
        );

        if (spawnPos == null) {
            // نؤجل إعادة الظهور بدل إسقاط الحجر في موقع غير صالح.
            stoneTimers.put(getStoneId(stone), RESPAWN_TICKS - 1);
            return;
        }

        spawnMeteorAt(
                server,
                overworld,
                spawnPos.getX(),
                spawnPos.getY(),
                spawnPos.getZ(),
                stone,
                true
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

    private static void migrateLegacySpawnedStones(
            MinecraftServer server
    ) {
        Path oldFile = server.getSavePath(WorldSavePath.ROOT)
                .resolve("tamara501_spawned_stones.txt");

        if (!Files.exists(oldFile)) {
            return;
        }

        try {
            List<String> oldIds = Files.readAllLines(
                    oldFile,
                    StandardCharsets.UTF_8
            );

            boolean changed = false;

            for (String oldId : oldIds) {
                String id = oldId.trim();

                if (id.isEmpty()) {
                    continue;
                }

                for (Item stone : STONES) {
                    if (getStoneId(stone).equals(id)
                            && !stoneTimers.containsKey(id)) {
                        stoneTimers.put(id, 0);
                        changed = true;
                    }
                }
            }

            if (changed) {
                saveStoneTimers(server);
            }

        } catch (IOException e) {
            System.err.println(
                    "Failed to migrate old Infinity Stones data: "
                            + e.getMessage()
            );
        }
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
