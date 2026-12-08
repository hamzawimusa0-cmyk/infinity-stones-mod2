package TAMARA501;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

public class InfinityStoneItem extends Item {
    private final Formatting glowColor;
    private final boolean regeneration;
    private final boolean noHunger;
    private final boolean speed;
    private final boolean strength;
    private final boolean resistance;

    public InfinityStoneItem(
            Settings settings,
            Formatting glowColor,
            boolean regeneration,
            boolean noHunger,
            boolean speed,
            boolean strength,
            boolean resistance
    ) {
        super(settings);
        this.glowColor = glowColor;
        this.regeneration = regeneration;
        this.noHunger = noHunger;
        this.speed = speed;
        this.strength = strength;
        this.resistance = resistance;
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!world.isClient && entity instanceof LivingEntity living) {
            boolean holdingInHand = selected || living.getOffHandStack() == stack;
            if (holdingInHand) {
                applyStoneEffects(world, living);
            }
        }
        super.inventoryTick(stack, world, entity, slot, selected);
    }

    private void applyStoneEffects(World world, LivingEntity living) {
        living.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 40, 0, true, false, true));

        if (regeneration) {
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 40, 1, true, false, true));
        }

        if (noHunger) {
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.SATURATION, 40, 0, true, false, true));
            if (living instanceof PlayerEntity player) {
                player.getHungerManager().setFoodLevel(20);
                player.getHungerManager().setSaturationLevel(20.0f);
            }
        }

        if (speed) {
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 40, 1, true, false, true));
        }

        if (strength) {
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 40, 1, true, false, true));
        }

        if (resistance) {
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 40, 1, true, false, true));
        }

        if (world.getServer() != null) {
            Scoreboard scoreboard = world.getServer().getScoreboard();
            String teamName = "infinity_glow_" + glowColor.name().toLowerCase();
            Team team = scoreboard.getTeam(teamName);
            if (team == null) {
                team = scoreboard.addTeam(teamName);
                team.setColor(glowColor);
            }

            String entryName = living instanceof PlayerEntity player
                    ? player.getNameForScoreboard()
                    : living.getUuidAsString();

            if (living instanceof ServerPlayerEntity || living.getScoreboardTeam() == null || !living.getScoreboardTeam().equals(team)) {
                scoreboard.addScoreHolderToTeam(entryName, team);
            }
        }
    }
}
