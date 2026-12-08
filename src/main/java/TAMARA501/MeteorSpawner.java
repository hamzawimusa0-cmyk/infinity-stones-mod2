package TAMARA501;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.List;
import java.util.Random;

public class MeteorSpawner {
    private static final Random RANDOM = new Random();
    private static int ticksUntilNextMeteor = 20 * 180;

    private static final List<Item> STONES = List.of(
            ModItems.SPACE_STONE,
            ModItems.POWER_STONE,
            ModItems.REALITY_STONE,
            ModItems.TIME_STONE,
            ModItems.SOUL_STONE
    );

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(MeteorSpawner::onServerTick);
    }

    private static void onServerTick(MinecraftServer server) {
        if (ticksUntilNextMeteor > 0) {
            ticksUntilNextMeteor--;
            return;
        }

        ticksUntilNextMeteor = 20 * (180 + RANDOM.nextInt(181));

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
        int y = overworld.getTopY(Heightmap.Type.WORLD_SURFACE, x, z);

        overworld.createExplosion(null, x + 0.5, y + 0.5, z + 0.5, 3.0f, World.ExplosionSourceType.NONE);

        Item chosenStone = STONES.get(RANDOM.nextInt(STONES.size()));
        ItemEntity stoneEntity = new ItemEntity(overworld, x + 0.5, y + 1.0, z + 0.5, new ItemStack(chosenStone));
        stoneEntity.setGlowing(true);
        overworld.spawnEntity(stoneEntity);

        Text announcement = Text.literal(
                "☄️ سقط نيزك جديد! الإحداثيات: X: " + x + " | Y: " + y + " | Z: " + z
        );
        server.getPlayerManager().broadcast(announcement, false);
    }
}
