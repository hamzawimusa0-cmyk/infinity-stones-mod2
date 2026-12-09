package TAMARA501;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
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

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(MeteorSpawner::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(MeteorSpawner::onServerStopping);
        ServerTickEvents.END_SERVER_TICK.register(MeteorSpawner::onServerTick);
    }

    private static void onServerStarted(MinecraftServer server) {
        long now = System.currentTimeMillis();
        Path stateFile = getStateFile(server);

        if (Files.exists(stateFile)) {
            try {
                String content = Files.readString(stateFile, StandardCharsets.UTF_8).trim();
                long savedTarget = Long.parseLong(content);
                // إذا كان الموعد المحفوظ في المستقبل نكمل عليه، وإلا نضبط موعد جديد بعد 5 أيام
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

        // حفظ دوري كل 20 ثانية (400 tick) حتى لا يضيع الوقت لو انطفأت اللعبة فجأة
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

        // جدولة النيزك القادم بعد 5 أيام حقيقية
        nextMeteorTimeMs = now + COOLDOWN_MS;
        saveState(server);

        ServerWorld overworld = server.getWorld(World.OVERWORLD);
        if (overworld == null || overworld.getPlayers().isEmpty()) {
            return;
        }

        List<ServerPlayerEntity> players = overworld.getPlayers();
        ServerPlayerEntity targetPlayer = players.get(RANDOM.nextInt(players.size()));

        int offsetX = RANDOM.nextInt(401) - 200;
        int offsetZ = RANDOM.nextInt(401) - 200;

        int x = targetPlayer.getBlockX() + offsetX;
        int z = targetPlayer.getBlockZ() + offsetZ;
        int y = overworld.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);

        // انفجار بدون نار (createFire = false)
        overworld.createExplosion(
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

        Item chosenStone = STONES.get(RANDOM.nextInt(STONES.size()));
        ItemEntity stoneEntity = new ItemEntity(overworld, x + 0.5, y + 1.0, z + 0.5, new ItemStack(chosenStone));
        stoneEntity.setGlowing(true);
        overworld.spawnEntity(stoneEntity);

        Text announcement = Text.literal(
                "☄️ سقط نيزك جديد! الإحداثيات: X: " + x + " | Y: " + y + " | Z: " + z
        );
        server.getPlayerManager().broadcast(announcement, false);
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
