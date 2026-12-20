package TAMARA501.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
    @Inject(method = "render(Lnet/minecraft/client/gui/DrawContext;IIF)V", at = @At("TAIL"))
    private void infinityStones$showCreatorCredit(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        String credit = "Infinity Stones - Created by Hamza Musa";
        int screenHeight = MinecraftClient.getInstance().getWindow().getScaledHeight();

        context.drawTextWithShadow(
                MinecraftClient.getInstance().textRenderer,
                Text.literal(credit),
                20,
                screenHeight - 20,
                0xD6D6D6
        );
    }
}
