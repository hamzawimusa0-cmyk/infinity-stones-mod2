package TAMARA501;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.text.Text;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.ItemEntity;

public class InfinityStonesClient implements ClientModInitializer {
    private int particleTick = 0;

    @Override
    public void onInitializeClient() {
        InfinityStonesConfig.load();
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof TitleScreen) {
                ScreenEvents.afterRender(screen).register((currentScreen, context, mouseX, mouseY, delta) ->
                        context.drawTextWithShadow(
                                client.textRenderer,
                                Text.literal("Infinity Stones - Created by Hamza Musa"),
                                20,
                                currentScreen.height - 20,
                                0xD6D6D6
                        )
                );
            }
        });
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
                world.addParticle(stone.createDroppedStoneParticle(), false, false,
                        itemEntity.getX(), itemEntity.getY() + 0.22, itemEntity.getZ(),
                        0.0, 0.01, 0.0);
            }
        }
    }
}
