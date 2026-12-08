package com.hamza.infinitystones;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class InfinityStoneItem extends Item {
    public enum StoneType {
        POWER,
        SPACE,
        REALITY,
        SOUL,
        TIME
    }

    private final StoneType stoneType;

    public InfinityStoneItem(StoneType stoneType, Settings settings) {
        super(settings);
        this.stoneType = stoneType;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);

        if (!world.isClient) {
            switch (stoneType) {
                case POWER -> user.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 400, 2));
                case SPACE -> user.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 400, 2));
                case REALITY -> user.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 400, 2));
                case SOUL -> user.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 400, 2));
                case TIME -> user.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 400, 2));
            }
            user.getItemCooldownManager().set(this, 60);
        }

        return TypedActionResult.success(stack, world.isClient());
    }
}
