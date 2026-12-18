package TAMARA501;

import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.function.Function;

public class ModItems {
    public static final String MOD_ID = "infinity_stones";

    public static final Item SPACE_STONE = registerItem(
            "space_stone",
            settings -> new InfinityStoneItem(settings.maxCount(1), Formatting.AQUA, Formatting.AQUA, false, false, true, false, false)
    );

    public static final Item POWER_STONE = registerItem(
            "power_stone",
            settings -> new InfinityStoneItem(settings.maxCount(1), Formatting.DARK_PURPLE, Formatting.YELLOW, false, false, false, true, false)
    );

    public static final Item REALITY_STONE = registerItem(
            "reality_stone",
            settings -> new InfinityStoneItem(settings.maxCount(1), Formatting.RED, Formatting.RED, true, false, false, false, false)
    );

    public static final Item TIME_STONE = registerItem(
            "time_stone",
            settings -> new InfinityStoneItem(settings.maxCount(1), Formatting.GREEN, Formatting.GREEN, false, true, false, false, false)
    );

    public static final Item SOUL_STONE = registerItem(
            "soul_stone",
            settings -> new InfinityStoneItem(settings.maxCount(1), Formatting.BLACK, Formatting.BLACK, false, false, false, false, true)
    );

    private static Item registerItem(String name, Function<Item.Settings, Item> factory) {
        Identifier id = Identifier.of(MOD_ID, name);
        RegistryKey<Item> itemKey = RegistryKey.of(RegistryKeys.ITEM, id);
        Item.Settings settings = new Item.Settings().registryKey(itemKey);
        Item item = factory.apply(settings);
        return Registry.register(Registries.ITEM, id, item);
    }

    public static void registerModItems() {
    }
}
