package TAMARA501;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

public class InfinityStonesMod implements ModInitializer {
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
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                InfinityStoneItem glowStone = null;

                // Apply stone abilities from a shared tick path, avoiding
                // inventoryTick signature differences between 1.21.x versions.
                for (int slot = 0; slot < player.getInventory().size(); slot++) {
                    ItemStack stack = player.getInventory().getStack(slot);
                    if (!stack.isEmpty() && stack.getItem() instanceof InfinityStoneItem stone) {
                        stone.applyStoneEffects(player);
                    }
                }

                // Main inventory only: slots 9 through 35, not hotbar or hands.
                for (int slot = 9; slot <= 35; slot++) {
                    ItemStack stack = player.getInventory().getStack(slot);
                    if (stack.getItem() instanceof InfinityStoneItem stone) {
                        glowStone = stone;
                        break;
                    }
                }

                if (glowStone != null) {
                    glowStone.applyInventoryGlow(player);
                } else {
                    InfinityStoneItem.clearInventoryGlow(player);
                }
            }
        });
    }
}
