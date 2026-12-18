package TAMARA501;

import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public class ModItems {
    public static final String MOD_ID = "infinity_stones";

    public static final Item SPACE_STONE = registerItem(
            "space_stone",
            new InfinityStoneItem(new Item.Settings().maxCount(1), Formatting.AQUA, Formatting.AQUA, false, false, true, false, false)
    );

    public static final Item POWER_STONE = registerItem(
            "power_stone",
            new InfinityStoneItem(new Item.Settings().maxCount(1), Formatting.DARK_PURPLE, Formatting.YELLOW, false, false, false, true, false)
    );

    public static final Item REALITY_STONE = registerItem(
            "reality_stone",
            new InfinityStoneItem(new Item.Settings().maxCount(1), Formatting.RED, Formatting.RED, true, false, false, false, false)
    );

    public static final Item TIME_STONE = registerItem(
            "time_stone",
            new InfinityStoneItem(new Item.Settings().maxCount(1), Formatting.GREEN, Formatting.GREEN, false, true, false, false, false)
    );

    public static final Item SOUL_STONE = registerItem(
            "soul_stone",
            new InfinityStoneItem(new Item.Settings().maxCount(1), Formatting.BLACK, Formatting.BLACK, false, false, false, false, true)
    );

    private static Item registerItem(String name, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of(MOD_ID, name), item);
    }

    public static void registerModItems() {
    }
}
