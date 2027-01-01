package com.voidabilities.ability;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Possession & Callback Ping.
 * - Aim at a mob: possess it (or release it if it is already yours).
 * - Aim at nothing: ping every possessed mob. They converge on you, or attack whatever you are aiming at.
 * - When a possessed mob dies, its corpse is animated as a possessed zombie.
 */
public final class Possession {
	private static final int MAX_POSSESSED = 8;
	private static final double RANGE = 40.0;

	/** Owner UUID -> UUIDs of the mobs they control. */
	private static final Map<UUID, Set<UUID>> POSSESSED = new HashMap<>();

	private Possession() {}

	public static boolean use(ServerPlayer player) {
		ServerLevel level = (ServerLevel) player.level();
		Set<UUID> mine = POSSESSED.computeIfAbsent(player.getUUID(), k -> new LinkedHashSet<>());
		LivingEntity aimed = Targeting.entity(player, RANGE);

		if (aimed instanceof Mob mob) {
			if (mine.remove(mob.getUUID())) {
				mob.removeEffect(MobEffects.GLOWING);
				player.displayClientMessage(Component.literal("Released " + mob.getDisplayName().getString() + "."), true);
				return true;
			}
			if (mine.size() >= MAX_POSSESSED) {
				player.displayClientMessage(Component.literal("You can only hold " + MAX_POSSESSED + " minds at once."), true);
				return false;
			}
			possess(player, mob);
			return true;
		}

		return ping(player, level, mine, aimed);
	}

	private static void possess(ServerPlayer player, Mob mob) {
		POSSESSED.computeIfAbsent(player.getUUID(), k -> new LinkedHashSet<>()).add(mob.getUUID());
		mob.setTarget(null);
		mob.setPersistenceRequired();
		mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, MobEffectInstance.INFINITE_DURATION, 0, false, false));
		ServerLevel level = (ServerLevel) mob.level();
		level.sendParticles(ParticleTypes.SCULK_SOUL, mob.getX(), mob.getY(0.5), mob.getZ(), 25, 0.4, 0.6, 0.4, 0.02);
		level.playSound(null, mob.blockPosition(), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundSource.PLAYERS, 1.5f, 0.4f);
		player.displayClientMessage(Component.literal("Possessed " + mob.getDisplayName().getString() + "."), true);
	}

	private static boolean ping(ServerPlayer player, ServerLevel level, Set<UUID> mine, LivingEntity aimed) {
		int reached = 0;
		for (UUID id : mine.toArray(new UUID[0])) {
			Entity found = findEntity(player.getServer(), id);
			if (!(found instanceof Mob mob) || !mob.isAlive()) {
				mine.remove(id);
				continue;
			}
			reached++;
			if (aimed != null && !mine.contains(aimed.getUUID()) && aimed != player) {
				mob.setTarget(aimed);
			} else {
				mob.setTarget(null);
				if (mob.level() == level && mob.distanceToSqr(player) < 32 * 32) {
					mob.getNavigation().moveTo(player, 1.3);
				} else if (mob.level() == level) {
					mob.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
				}
			}
			level.sendParticles(ParticleTypes.SONIC_BOOM, mob.getX(), mob.getY(0.5), mob.getZ(), 1, 0, 0, 0, 0);
		}
		if (reached == 0) {
			player.displayClientMessage(Component.literal("No possessed minds answer. Aim at a mob to possess it."), true);
			return false;
		}
		level.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 2.0f, 0.5f);
		player.displayClientMessage(Component.literal("Callback ping sent to " + reached + " possessed."), true);
		return true;
	}

	/** Called every server tick: possessed mobs never turn on their owner. */
	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 10 != 0) {
			return;
		}
		for (Map.Entry<UUID, Set<UUID>> entry : POSSESSED.entrySet()) {
			for (UUID id : entry.getValue()) {
				Entity e = findEntity(server, id);
				if (e instanceof Mob mob && mob.getTarget() != null
						&& mob.getTarget().getUUID().equals(entry.getKey())) {
					mob.setTarget(null);
				}
			}
		}
	}

	/** Called from LivingDeathEvent: a possessed mob's corpse rises as a possessed zombie. */
	public static void onDeath(LivingEntity entity) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return;
		}
		for (Map.Entry<UUID, Set<UUID>> entry : POSSESSED.entrySet()) {
			if (!entry.getValue().remove(entity.getUUID())) {
				continue;
			}
			Zombie corpse = EntityType.ZOMBIE.create(level);
			if (corpse == null) {
				return;
			}
			corpse.moveTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), 0);
			corpse.setCustomName(Component.literal("Risen " + entity.getDisplayName().getString()));
			corpse.setPersistenceRequired();
			corpse.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0, false, false));
			corpse.addEffect(new MobEffectInstance(MobEffects.GLOWING, MobEffectInstance.INFINITE_DURATION, 0, false, false));
			level.addFreshEntity(corpse);
			entry.getValue().add(corpse.getUUID());
			level.sendParticles(ParticleTypes.SOUL, corpse.getX(), corpse.getY() + 1, corpse.getZ(), 20, 0.3, 0.5, 0.3, 0.05);
			return;
		}
	}

	private static Entity findEntity(MinecraftServer server, UUID id) {
		if (server == null) {
			return null;
		}
		for (ServerLevel level : server.getAllLevels()) {
			Entity e = level.getEntity(id);
			if (e != null) {
				return e;
			}
		}
		return null;
	}
}
