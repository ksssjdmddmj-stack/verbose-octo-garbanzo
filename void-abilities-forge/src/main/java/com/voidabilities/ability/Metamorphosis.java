package com.voidabilities.ability;

import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Regeneration & Eldritch Metamorphosis.
 * Arms a fatal-blow shield for a while and grows wings (temporary flight).
 */
public final class Metamorphosis {
	private static final int ARMED_TICKS = 20 * 60;
	private static final int WINGS_TICKS = 20 * 30;

	/** Player UUID -> game time at which the fatal-blow shield expires. */
	private static final Map<UUID, Long> ARMED_UNTIL = new HashMap<>();

	private Metamorphosis() {}

	public static boolean use(ServerPlayer player) {
		ServerLevel level = (ServerLevel) player.level();
		ARMED_UNTIL.put(player.getUUID(), level.getGameTime() + ARMED_TICKS);

		player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 10, 2));
		player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 20 * 30, 3));
		player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, WINGS_TICKS, 0));

		growWings(player);

		level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 1, player.getZ(),
				40, 0.6, 0.9, 0.6, 0.03);
		level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.0f, 0.6f);
		player.displayClientMessage(Component.literal("Your flesh rewrites itself. Wings unfurl."), true);
		return true;
	}

	private static void growWings(ServerPlayer player) {
		if (player.isCreative() || player.isSpectator()) {
			return;
		}
		player.getAbilities().mayfly = true;
		player.onUpdateAbilities();
		Scheduler.runLater(WINGS_TICKS, () -> {
			if (player.isCreative() || player.isSpectator() || player.isRemoved()) {
				return;
			}
			player.getAbilities().mayfly = false;
			player.getAbilities().flying = false;
			player.onUpdateAbilities();
		});
	}

	/** Called from LivingDeathEvent. Returns true if the death should be cancelled. */
	public static boolean cancelDeath(LivingEntity entity) {
		if (!(entity instanceof ServerPlayer player)) {
			return false;
		}
		Long until = ARMED_UNTIL.get(player.getUUID());
		ServerLevel level = (ServerLevel) player.level();
		if (until == null || level.getGameTime() > until) {
			return false;
		}
		ARMED_UNTIL.remove(player.getUUID());

		player.setHealth(player.getMaxHealth() * 0.5f);
		player.removeAllEffects();
		player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 15, 3));
		player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 5, 4));
		player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, WINGS_TICKS, 0));
		growWings(player);

		level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1, player.getZ(),
				60, 0.7, 1.0, 0.7, 0.05);
		level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 0.5f);
		player.displayClientMessage(Component.literal("The wound closes. You refuse to die."), true);
		return true;
	}
}
