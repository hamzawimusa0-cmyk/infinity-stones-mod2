package TAMARA501;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.ItemEntity;
import net.minecraft.particle.ParticleEffect;
import java.lang.reflect.Method;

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
                addStoneParticle(world, stone.createDroppedStoneParticle(),
                        itemEntity.getX(), itemEntity.getY() + 0.22, itemEntity.getZ(),
                        0.0, 0.01, 0.0);
            }
        }
    }
    private void addStoneParticle(ClientWorld world, ParticleEffect effect,
                                  double x, double y, double z,
                                  double velocityX, double velocityY, double velocityZ) {
        // ClientWorld particle method naming changed during the 1.21 series.
        String[] names = {"addParticleClient", "addParticle"};
        for (String name : names) {
            for (Method method : world.getClass().getMethods()) {
                if (!method.getName().equals(name) || method.getParameterCount() != 7) {
                    continue;
                }
                Class<?>[] types = method.getParameterTypes();
                if (!types[0].isAssignableFrom(effect.getClass())) {
                    continue;
                }
                try {
                    method.invoke(world, effect, x, y, z,
                            velocityX, velocityY, velocityZ);
                    return;
                } catch (ReflectiveOperationException exception) {
                    throw new IllegalStateException("Could not spawn stone particle", exception);
                }
            }
        }
        throw new IllegalStateException("No compatible client particle method found");
    }

}
