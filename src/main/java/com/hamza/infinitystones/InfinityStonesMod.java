package com.hamza.infinitystones;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class InfinityStonesMod implements ModInitializer {
    public static final String MOD_ID = "infinity_stones";

    public static final Item POWER_STONE = registerStone("power_stone");
    public static final Item SPACE_STONE = registerStone("space_stone");
    public static final Item REALITY_STONE = registerStone("reality_stone");
    public static final Item SOUL_STONE = registerStone("soul_stone");
    public static final Item TIME_STONE = registerStone("time_stone");

    private static Item registerStone(String name) {
        return Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, name),
            new Item(new Item.Settings().maxCount(1))
        );
    }

    @Override
    public void onInitialize() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> {
            entries.add(POWER_STONE);
            entries.add(SPACE_STONE);
            entries.add(REALITY_STONE);
            entries.add(SOUL_STONE);
            entries.add(TIME_STONE);
        });
    }
}
