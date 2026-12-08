package TAMARA501;

import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModItems {
    public static final String MOD_ID = "infinity_stones";

    public static final Item SPACE_STONE = registerItem("space_stone", new Item(new Item.Settings()));
    public static final Item POWER_STONE = registerItem("power_stone", new Item(new Item.Settings()));
    public static final Item REALITY_STONE = registerItem("reality_stone", new Item(new Item.Settings()));
    public static final Item TIME_STONE = registerItem("time_stone", new Item(new Item.Settings()));
    public static final Item SOUL_STONE = registerItem("soul_stone", new Item(new Item.Settings()));

    private static Item registerItem(String name, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of(MOD_ID, name), item);
    }

    public static void registerModItems() {
    }
}
