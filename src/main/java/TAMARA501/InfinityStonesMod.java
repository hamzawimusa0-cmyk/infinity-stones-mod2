package TAMARA501;

import net.fabricmc.api.ModInitializer;

public class InfinityStonesMod implements ModInitializer {
    @Override
    public void onInitialize() {
        ModItems.registerModItems();
        MeteorSpawner.init();
    }
}
