package TAMARA501;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

public class InfinityStonesMod implements ModInitializer {
    private static int particleTick = 0;

    @Override
    public void onInitialize() {
        ModItems.registerModItems();
        MeteorSpawner.init();

        // Dropped stones keep their colored outline and never despawn.
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ItemEntity itemEntity
                    && itemEntity.getStack().getItem() instanceof InfinityStoneItem stone
                    && world instanceof ServerWorld serverWorld) {
                itemEntity.setNeverDespawn();
                stone.applyDroppedGlow(itemEntity, serverWorld.getScoreboard());
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            particleTick++;
            boolean emitParticles = particleTick >= 4;
            if (emitParticles) particleTick = 0;

            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                InfinityStoneItem glowStone = null;

                // Main inventory only: slots 9 through 35, preserving the established rule.
                for (int slot = 9; slot <= 35; slot++) {
                    ItemStack stack = player.getInventory().getStack(slot);
                    if (stack.getItem() instanceof InfinityStoneItem stone) {
                        glowStone = stone;
                        break;
                    }
                }

                if (glowStone != null) {
                    glowStone.applyInventoryGlow(player);
                    if (emitParticles) {
                        ServerWorld world = player.getServerWorld();
                        world.spawnParticles(glowStone.createStoneParticle(),
                                player.getX(), player.getY() + 1.05, player.getZ(),
                                3, 0.28, 0.32, 0.28, 0.015);
                    }
                } else {
                    InfinityStoneItem.clearInventoryGlow(player);
                }
            }

            if (emitParticles) {
                for (ServerWorld world : server.getWorlds()) {
                    for (var entity : world.iterateEntities()) {
                        if (entity instanceof ItemEntity itemEntity
                                && itemEntity.getStack().getItem() instanceof InfinityStoneItem stone) {
                            stone.applyDroppedGlow(itemEntity, world.getScoreboard());
                            world.spawnParticles(stone.createDroppedStoneParticle(),
                                    itemEntity.getX(), itemEntity.getY() + 0.22, itemEntity.getZ(),
                                    10, 0.22, 0.24, 0.22, 0.012);
                        }
                    }
                }
            }
        });
    }
}
