
package TAMARA501;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

public class InfinityStonesMod implements ModInitializer {
    @Override
    public void onInitialize() {
        ModItems.registerModItems();
        MeteorSpawner.init();

        // Infinity Stones never despawn when dropped; normal item physics and pickup remain unchanged.
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ItemEntity itemEntity
                    && itemEntity.getStack().getItem() instanceof InfinityStoneItem) {
                itemEntity.setNeverDespawn();
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                InfinityStoneItem glowStone = null;

                // الحقيبة الرئيسية فقط: الخانات 9 إلى 35.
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
