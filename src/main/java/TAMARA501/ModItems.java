package TAMARA501;

import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.lang.reflect.Method;

public class ModItems {
    public static final String MOD_ID = "infinity_stones";

    public static final Item SPACE_STONE = registerItem(
            "space_stone",
            Formatting.AQUA, Formatting.AQUA, false, false, true, false, false
    );

    public static final Item POWER_STONE = registerItem(
            "power_stone",
            Formatting.DARK_PURPLE, Formatting.YELLOW, false, false, false, true, false
    );

    public static final Item REALITY_STONE = registerItem(
            "reality_stone",
            Formatting.RED, Formatting.RED, true, false, false, false, false
    );

    public static final Item TIME_STONE = registerItem(
            "time_stone",
            Formatting.GREEN, Formatting.GREEN, false, true, false, false, false
    );

    public static final Item SOUL_STONE = registerItem(
            "soul_stone",
            Formatting.BLACK, Formatting.BLACK, false, false, false, false, true
    );

    private static Item registerItem(
            String name,
            Formatting glowColor,
            Formatting nameColor,
            boolean regeneration,
            boolean nohunger,
            boolean speed,
            boolean strength,
            boolean resistance
    ) {
        Identifier id = Identifier.of(MOD_ID, name);
        Item.Settings settings = new Item.Settings().maxCount(1);

        /*
         * Minecraft 1.21.11 requires registry keys to be attached to
         * Item.Settings before registration. The method is looked up at
         * runtime so the same bytecode can still load on 1.21.1, where
         * this method does not exist.
         */
        try {
            RegistryKey<Item> itemKey = RegistryKey.of(RegistryKeys.ITEM, id);
            Method registryKeyMethod = Item.Settings.class.getMethod(
                    "registryKey", RegistryKey.class
            );
            registryKeyMethod.invoke(settings, itemKey);
        } catch (NoSuchMethodException ignored) {
            // Older 1.21 releases do not require this setting.
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                    "Could not configure registry key for " + id, exception
            );
        }

        Item item = new InfinityStoneItem(
                settings, glowColor, nameColor,
                regeneration, nohunger, speed, strength, resistance
        );
        return Registry.register(Registries.ITEM, id, item);
    }

    public static void registerModItems() {
    }
}
