package com.voidabilities.ability;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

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

	public static boolean use(ServerPlayerEntity player) {
		ServerWorld world = player.getServerWorld();
		Set<UUID> mine = POSSESSED.computeIfAbsent(player.getUuid(), k -> new LinkedHashSet<>());
		LivingEntity aimed = Targeting.entity(player, RANGE);

		if (aimed instanceof MobEntity mob) {
			if (mine.remove(mob.getUuid())) {
				mob.removeStatusEffect(StatusEffects.GLOWING);
				player.sendMessage(Text.literal("Released " + mob.getDisplayName().getString() + "."), true);
				return true;
			}
			if (mine.size() >= MAX_POSSESSED) {
				player.sendMessage(Text.literal("You can only hold " + MAX_POSSESSED + " minds at once."), true);
				return false;
			}
			possess(player, mob);
			return true;
		}

		return ping(player, world, mine, aimed);
	}

	private static void possess(ServerPlayerEntity player, MobEntity mob) {
		POSSESSED.computeIfAbsent(player.getUuid(), k -> new LinkedHashSet<>()).add(mob.getUuid());
		mob.setTarget(null);
		mob.setPersistent();
		mob.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, StatusEffectInstance.INFINITE, 0, false, false));
		ServerWorld world = (ServerWorld) mob.getWorld();
		world.spawnParticles(ParticleTypes.SCULK_SOUL, mob.getX(), mob.getBodyY(0.5), mob.getZ(), 25, 0.4, 0.6, 0.4, 0.02);
		world.playSound(null, mob.getBlockPos(), SoundEvents.ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM,
				SoundCategory.PLAYERS, 1.5f, 0.4f);
		player.sendMessage(Text.literal("Possessed " + mob.getDisplayName().getString() + "."), true);
	}

	private static boolean ping(ServerPlayerEntity player, ServerWorld world, Set<UUID> mine, LivingEntity aimed) {
		int reached = 0;
		for (UUID id : mine.toArray(new UUID[0])) {
			Entity found = findEntity(player.getServer(), id);
			if (!(found instanceof MobEntity mob) || !mob.isAlive()) {
				mine.remove(id);
				continue;
			}
			reached++;
			if (aimed != null && !mine.contains(aimed.getUuid()) && aimed != player) {
				mob.setTarget(aimed);
			} else {
				mob.setTarget(null);
				if (mob.getWorld() == world && mob.squaredDistanceTo(player) < 32 * 32) {
					mob.getNavigation().startMovingTo(player, 1.3);
				} else if (mob.getWorld() == world) {
					mob.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw(), 0);
				}
			}
			world.spawnParticles(ParticleTypes.SONIC_BOOM, mob.getX(), mob.getBodyY(0.5), mob.getZ(), 1, 0, 0, 0, 0);
		}
		if (reached == 0) {
			player.sendMessage(Text.literal("No possessed minds answer. Aim at a mob to possess it."), true);
			return false;
		}
		world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_BELL_RESONATE, SoundCategory.PLAYERS, 2.0f, 0.5f);
		player.sendMessage(Text.literal("Callback ping sent to " + reached + " possessed."), true);
		return true;
	}

	/** Called every server tick: possessed mobs never turn on their owner. */
	public static void tick(MinecraftServer server) {
		if (server.getTicks() % 10 != 0) {
			return;
		}
		for (Map.Entry<UUID, Set<UUID>> entry : POSSESSED.entrySet()) {
			for (UUID id : entry.getValue()) {
				Entity e = findEntity(server, id);
				if (e instanceof MobEntity mob && mob.getTarget() != null
						&& mob.getTarget().getUuid().equals(entry.getKey())) {
					mob.setTarget(null);
				}
			}
		}
	}

	/** Hooked into ServerLivingEntityEvents.AFTER_DEATH. */
	public static void onDeath(LivingEntity entity, DamageSource source) {
		if (entity.getWorld().isClient || !(entity.getWorld() instanceof ServerWorld world)) {
			return;
		}
		for (Map.Entry<UUID, Set<UUID>> entry : POSSESSED.entrySet()) {
			if (!entry.getValue().remove(entity.getUuid())) {
				continue;
			}
			ZombieEntity corpse = EntityType.ZOMBIE.create(world, SpawnReason.MOB_SUMMONED);
			if (corpse == null) {
				return;
			}
			corpse.refreshPositionAndAngles(entity.getX(), entity.getY(), entity.getZ(), entity.getYaw(), 0);
			corpse.setCustomName(Text.literal("Risen " + entity.getDisplayName().getString()));
			corpse.setPersistent();
			corpse.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, StatusEffectInstance.INFINITE, 0, false, false));
			corpse.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, StatusEffectInstance.INFINITE, 0, false, false));
			world.spawnEntity(corpse);
			entry.getValue().add(corpse.getUuid());
			world.spawnParticles(ParticleTypes.SOUL, corpse.getX(), corpse.getY() + 1, corpse.getZ(), 20, 0.3, 0.5, 0.3, 0.05);
			return;
		}
	}

	private static Entity findEntity(MinecraftServer server, UUID id) {
		if (server == null) {
			return null;
		}
		for (ServerWorld world : server.getWorlds()) {
			Entity e = world.getEntity(id);
			if (e != null) {
				return e;
			}
		}
		return null;
	}
}
