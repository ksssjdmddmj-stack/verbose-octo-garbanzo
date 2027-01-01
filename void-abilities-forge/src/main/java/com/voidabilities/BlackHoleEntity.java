package com.voidabilities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** A "[NULL]" void sphere: grows, drags entities in, kills at the core, erases blocks. */
public class BlackHoleEntity extends Entity {
	public static final int LIFETIME = 20 * 12;
	public static final double MAX_RADIUS = 6.0;
	private static final int BLOCK_ERASE_ATTEMPTS_PER_TICK = 24;

	private UUID ownerId;
	private int age;

	public BlackHoleEntity(EntityType<? extends BlackHoleEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
		this.setNoGravity(true);
	}

	public void setOwner(Player owner) {
		this.ownerId = owner.getUUID();
	}

	public double getRadius() {
		return Math.min(1.0 + this.age / 20.0, MAX_RADIUS);
	}

	@Override
	protected void defineSynchedData() {
	}

	@Override
	public void tick() {
		super.tick();
		this.age++;
		double radius = getRadius();
		Vec3 center = this.position().add(0, 0.5, 0);

		if (this.level().isClientSide) {
			spawnParticles(radius, center);
			return;
		}

		ServerLevel level = (ServerLevel) this.level();

		if (this.age == 1) {
			level.playSound(null, this.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 3.0f, 0.5f);
		}
		if (this.age % 40 == 0) {
			level.playSound(null, this.blockPosition(), SoundEvents.PORTAL_AMBIENT, SoundSource.HOSTILE, 2.0f, 0.4f);
		}
		if (this.age >= LIFETIME) {
			level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.0f, 0.3f);
			this.discard();
			return;
		}

		pullEntities(level, center, radius);
		eraseBlocks(level, center, radius);
	}

	private void pullEntities(ServerLevel level, Vec3 center, double radius) {
		double reach = radius * 3.0;
		AABB box = new AABB(center, center).inflate(reach);
		List<Entity> targets = level.getEntities(this, box, e -> !(e instanceof BlackHoleEntity));
		for (Entity target : targets) {
			boolean isOwner = this.ownerId != null && this.ownerId.equals(target.getUUID());
			if (isOwner) {
				continue; // the caster is never dragged in or hurt
			}
			Vec3 delta = center.subtract(target.position().add(0, target.getBbHeight() / 2, 0));
			double dist = Math.max(delta.length(), 0.001);

			if (dist <= radius * 0.6) {
				if (target instanceof ItemEntity) {
					target.discard();
				} else if (target instanceof Player p) {
					p.hurt(level.damageSources().fellOutOfWorld(), 6.0f);
				} else if (target instanceof LivingEntity living) {
					living.hurt(level.damageSources().fellOutOfWorld(), 1000.0f);
				} else {
					target.discard();
				}
				continue;
			}

			double strength = 0.18 * (1.0 - dist / reach) + 0.04;
			Vec3 pull = delta.normalize().scale(strength);
			target.setDeltaMovement(target.getDeltaMovement().add(pull));
			target.hurtMarked = true;
			target.fallDistance = 0;
		}
	}

	private void eraseBlocks(ServerLevel level, Vec3 center, double radius) {
		double erase = radius * 0.7;
		for (int i = 0; i < BLOCK_ERASE_ATTEMPTS_PER_TICK; i++) {
			double dx = (level.random.nextDouble() * 2 - 1) * erase;
			double dy = (level.random.nextDouble() * 2 - 1) * erase;
			double dz = (level.random.nextDouble() * 2 - 1) * erase;
			if (dx * dx + dy * dy + dz * dz > erase * erase) {
				continue;
			}
			BlockPos pos = BlockPos.containing(center.add(dx, dy, dz));
			BlockState state = level.getBlockState(pos);
			if (state.isAir() || state.getDestroySpeed(level, pos) < 0) {
				continue; // skip air and unbreakable blocks such as bedrock
			}
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
		}
	}

	private void spawnParticles(double radius, Vec3 center) {
		for (int i = 0; i < 12; i++) {
			double theta = this.random.nextDouble() * Math.PI * 2;
			double phi = Math.acos(2 * this.random.nextDouble() - 1);
			double r = radius * (0.9 + this.random.nextDouble() * 0.2);
			double x = center.x + r * Math.sin(phi) * Math.cos(theta);
			double y = center.y + r * Math.cos(phi);
			double z = center.z + r * Math.sin(phi) * Math.sin(theta);
			this.level().addParticle(ParticleTypes.PORTAL, x, y, z,
					(center.x - x) * 0.4, (center.y - y) * 0.4, (center.z - z) * 0.4);
		}
		this.level().addParticle(ParticleTypes.SQUID_INK, center.x, center.y, center.z, 0, 0, 0);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		this.age = tag.getInt("Age");
		if (tag.hasUUID("Owner")) {
			this.ownerId = tag.getUUID("Owner");
		}
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.putInt("Age", this.age);
		if (this.ownerId != null) {
			tag.putUUID("Owner", this.ownerId);
		}
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean isAttackable() {
		return false;
	}
}
