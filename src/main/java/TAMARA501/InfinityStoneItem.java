package TAMARA501;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.joml.Vector3f;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Formatting;
import net.minecraft.text.Text;
import net.minecraft.world.World;

public class InfinityStoneItem extends Item {
    private static final Map<UUID, String> PREVIOUS_TEAMS = new HashMap<>();

    private final Formatting glowColor;
    private final Formatting nameColor;
    private final boolean regeneration;
    private final boolean nohunger;
    private final boolean speed;
    private final boolean strength;
    private final boolean resistance;

    public InfinityStoneItem(
            Settings settings,
            Formatting glowColor,
            Formatting nameColor,
            boolean regeneration,
            boolean nohunger,
            boolean speed,
            boolean strength,
            boolean resistance
    ) {
        super(settings);
        this.glowColor = glowColor;
        this.nameColor = nameColor;
        this.regeneration = regeneration;
        this.nohunger = nohunger;
        this.speed = speed;
        this.strength = strength;
        this.resistance = resistance;
    }

    @Override
    public Text getName(ItemStack stack) {
        return Text.translatable(this.getTranslationKey()).formatted(nameColor).styled(style -> style.withBold(true));
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!world.isClient && entity instanceof LivingEntity living) {
            applyStoneEffects(living);
        }
        super.inventoryTick(stack, world, entity, slot, selected);
    }

    private void applyStoneEffects(LivingEntity living) {
        if (regeneration) {
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 40, 1, true, false, true));
        }
        if (nohunger) {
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
    }

    public Formatting getGlowColor() {
        return glowColor;
    }

    private DustParticleEffect createParticle(float size) {
        Vector3f color = switch (glowColor) {
            case AQUA -> new Vector3f(0.12f, 0.48f, 1.0f);
            case YELLOW -> new Vector3f(0.62f, 0.12f, 1.0f);
            case DARK_PURPLE -> new Vector3f(0.62f, 0.12f, 1.0f);
            case RED -> new Vector3f(1.0f, 0.08f, 0.12f);
            case GREEN -> new Vector3f(0.12f, 1.0f, 0.22f);
            case BLACK -> new Vector3f(0.28f, 0.20f, 0.38f);
            default -> new Vector3f(1.0f, 1.0f, 1.0f);
        };
        return new DustParticleEffect(color, size);
    }

    // Keep the player's particle appearance unchanged.
    public DustParticleEffect createStoneParticle() {
        return createParticle(0.85f);
    }

    // Dropped stones use larger, more visible particles.
    public DustParticleEffect createDroppedStoneParticle() {
        return createParticle(1.3f);
    }

    private Team getOrCreateGlowTeam(Scoreboard scoreboard) {
        String teamName = "infinity_glow_" + glowColor.name().toLowerCase();
        Team team = scoreboard.getTeam(teamName);
        if (team == null) {
            team = scoreboard.addTeam(teamName);
            team.setColor(glowColor);
        }
        return team;
    }

    public void applyDroppedGlow(ItemEntity itemEntity, Scoreboard scoreboard) {
        itemEntity.setGlowing(true);
        Team team = getOrCreateGlowTeam(scoreboard);
        String entryName = itemEntity.getNameForScoreboard();
        Team currentTeam = itemEntity.getScoreboardTeam();
        if (currentTeam == null || !currentTeam.equals(team)) {
            if (currentTeam != null && currentTeam.getName().startsWith("infinity_glow_")) {
                scoreboard.removeScoreHolderFromTeam(entryName, currentTeam);
            }
            scoreboard.addScoreHolderToTeam(entryName, team);
        }
    }

    public void applyInventoryGlow(ServerPlayerEntity player) {
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 2, 0, true, false, true));

        Scoreboard scoreboard = player.getServer().getScoreboard();
        String entryName = player.getNameForScoreboard();
        Team currentTeam = player.getScoreboardTeam();

        if (currentTeam == null || !currentTeam.getName().startsWith("infinity_glow_")) {
            PREVIOUS_TEAMS.putIfAbsent(player.getUuid(), currentTeam == null ? null : currentTeam.getName());
        }

        Team glowTeam = getOrCreateGlowTeam(scoreboard);
        if (currentTeam == null || !currentTeam.equals(glowTeam)) {
            scoreboard.addScoreHolderToTeam(entryName, glowTeam);
        }
    }

    public static void clearInventoryGlow(ServerPlayerEntity player) {
        player.removeStatusEffect(StatusEffects.GLOWING);
        Scoreboard scoreboard = player.getServer().getScoreboard();
        String entryName = player.getNameForScoreboard();
        Team currentTeam = player.getScoreboardTeam();

        if (currentTeam != null && currentTeam.getName().startsWith("infinity_glow_")) {
            scoreboard.removeScoreHolderFromTeam(entryName, currentTeam);
            String previousTeamName = PREVIOUS_TEAMS.remove(player.getUuid());
            if (previousTeamName != null) {
                Team previousTeam = scoreboard.getTeam(previousTeamName);
                if (previousTeam != null) {
                    scoreboard.addScoreHolderToTeam(entryName, previousTeam);
                }
            }
        } else {
            PREVIOUS_TEAMS.remove(player.getUuid());
        }
    }
}
