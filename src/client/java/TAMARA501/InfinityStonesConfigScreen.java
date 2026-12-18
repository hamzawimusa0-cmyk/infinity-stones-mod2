package TAMARA501;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class InfinityStonesConfigScreen extends Screen {
    private final Screen parent;
    private ButtonWidget particlesButton;

    public InfinityStonesConfigScreen(Screen parent) {
        super(Text.literal("Infinity Stones Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        InfinityStonesConfig.load();
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        particlesButton = ButtonWidget.builder(particlesLabel(), button -> {
            InfinityStonesConfig.setParticlesEnabled(!InfinityStonesConfig.areParticlesEnabled());
            button.setMessage(particlesLabel());
        }).dimensions(centerX - 100, centerY - 10, 200, 20).build();
        addDrawableChild(particlesButton);

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), button -> close())
                .dimensions(centerX - 100, centerY + 20, 200, 20).build());
    }

    private Text particlesLabel() {
        return Text.literal("Particles: " + (InfinityStonesConfig.areParticlesEnabled() ? "ON" : "OFF"));
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }
}
