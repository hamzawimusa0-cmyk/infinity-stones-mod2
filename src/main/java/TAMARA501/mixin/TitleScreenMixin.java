package TAMARA501.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
    @Shadow protected int height;

    @Inject(method = "render", at = @At("TAIL"))
    private void infinityStones$showCreatorCredit(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        String credit = "Infinity Stones - Created by Hamza Musa (Al-Tamari)";
        context.drawTextWithShadow(
                net.minecraft.client.MinecraftClient.getInstance().textRenderer,
                Text.literal(credit),
                8,
                this.height - 16,
                0xD6D6D6
        );
    }
}