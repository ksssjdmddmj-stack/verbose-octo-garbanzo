package com.voidabilities.ability;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Regeneration & Eldritch Metamorphosis.
 * Activating arms a "fatal blow" shield for a while and grows wings (temporary flight).
 * If a lethal hit lands while armed, the player is healed instead of dying.
 */
public final class Metamorphosis {
	private static final int ARMED_TICKS = 20 * 60;
	private static final int WINGS_TICKS = 20 * 30;

	/** Player UUID -> server tick at which the fatal-blow shield expires. */
	private static final Map<UUID, Long> ARMED_UNTIL = new HashMap<>();

	private Metamorphosis() {}

	public static boolean use(ServerPlayerEntity player) {
		ServerWorld world = player.getServerWorld();
		long now = world.getTime();
		ARMED_UNTIL.put(player.getUuid(), now + ARMED_TICKS);

		player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 20 * 10, 2));
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 20 * 30, 3));
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, WINGS_TICKS, 0));

		growWings(player);

		world.spawnParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 1, player.getZ(),
				40, 0.6, 0.9, 0.6, 0.03);
		world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_WARDEN_HEARTBEAT,
				SoundCategory.PLAYERS, 2.0f, 0.6f);
		player.sendMessage(Text.literal("Your flesh rewrites itself. Wings unfurl."), true);
		return true;
	}

	private static void growWings(ServerPlayerEntity player) {
		if (player.isCreative() || player.isSpectator()) {
			return;
		}
		player.getAbilities().allowFlying = true;
		player.sendAbilitiesUpdate();
		Scheduler.runLater(WINGS_TICKS, () -> {
			if (player.isCreative() || player.isSpectator() || player.isRemoved()) {
				return;
			}
			player.getAbilities().allowFlying = false;
			player.getAbilities().flying = false;
			player.sendAbilitiesUpdate();
		});
	}

	/** Hooked into ServerLivingEntityEvents.ALLOW_DEATH. Returning false cancels the death. */
	public static boolean allowDeath(LivingEntity entity, DamageSource source, float amount) {
		if (!(entity instanceof ServerPlayerEntity player)) {
			return true;
		}
		Long until = ARMED_UNTIL.get(player.getUuid());
		ServerWorld world = player.getServerWorld();
		if (until == null || world.getTime() > until) {
			return true;
		}
		ARMED_UNTIL.remove(player.getUuid());

		player.setHealth(player.getMaxHealth() * 0.5f);
		player.clearStatusEffects();
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 20 * 15, 3));
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20 * 5, 4));
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, WINGS_TICKS, 0));
		growWings(player);

		world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1, player.getZ(),
				60, 0.7, 1.0, 0.7, 0.05);
		world.playSound(null, player.getBlockPos(), SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 1.0f, 0.5f);
		player.sendMessage(Text.literal("The wound closes. You refuse to die."), true);
		return false;
	}
}
