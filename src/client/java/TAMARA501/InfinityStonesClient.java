package TAMARA501;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.ItemEntity;

public class InfinityStonesClient implements ClientModInitializer {
    private int particleTick = 0;

    @Override
    public void onInitializeClient() {
        InfinityStonesConfig.load();
        ClientTickEvents.END_CLIENT_TICK.register(client -> tickParticles(client));
    }

    private void tickParticles(MinecraftClient client) {
        if (!InfinityStonesConfig.areParticlesEnabled()) return;
        ClientWorld world = client.world;
        if (world == null || client.player == null) return;

        particleTick++;
        if (particleTick < 4) return;
        particleTick = 0;

        for (ItemEntity itemEntity : world.getEntitiesByClass(
                ItemEntity.class, client.player.getBoundingBox().expand(128.0), item -> true)) {
            if (itemEntity.getStack().getItem() instanceof InfinityStoneItem stone) {
                world.addParticle(stone.createDroppedStoneParticle(),
                        itemEntity.getX(), itemEntity.getY() + 0.22, itemEntity.getZ(),
                        0.0, 0.01, 0.0);
            }
        }
    }
}
