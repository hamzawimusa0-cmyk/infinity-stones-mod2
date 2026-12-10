
package TAMARA501;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

public class InfinityStonesMod implements ModInitializer {
    @Override
    public void onInitialize() {
        ModItems.registerModItems();
        MeteorSpawner.init();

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
