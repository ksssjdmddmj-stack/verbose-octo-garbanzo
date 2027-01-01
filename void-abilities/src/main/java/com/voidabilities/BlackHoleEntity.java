package com.voidabilities;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.UUID;

/**
 * A "[NULL]" void sphere. It grows while it lives, drags nearby entities inward,
 * kills whatever reaches the core and erases blocks inside its event horizon.
 */
public class BlackHoleEntity extends Entity {
	public static final int LIFETIME = 20 * 12;
	public static final double MAX_RADIUS = 6.0;
	private static final int BLOCK_ERASE_ATTEMPTS_PER_TICK = 24;

	private UUID ownerId;
	private int age;

	public BlackHoleEntity(EntityType<? extends BlackHoleEntity> type, World world) {
		super(type, world);
		this.noClip = true;
		this.setNoGravity(true);
	}

	public void setOwner(PlayerEntity owner) {
		this.ownerId = owner.getUuid();
	}

	public double getRadius() {
		return Math.min(1.0 + this.age / 20.0, MAX_RADIUS);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
	}

	@Override
	public void tick() {
		super.tick();
		this.age++;
		double radius = getRadius();
		Vec3d center = this.getPos().add(0, 0.5, 0);

		if (this.getWorld().isClient) {
			spawnParticles(radius, center);
			return;
		}

		ServerWorld world = (ServerWorld) this.getWorld();

		if (this.age == 1) {
			world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_WARDEN_SONIC_CHARGE,
					SoundCategory.HOSTILE, 3.0f, 0.5f);
		}
		if (this.age % 40 == 0) {
			world.playSound(null, this.getBlockPos(), SoundEvents.BLOCK_PORTAL_AMBIENT,
					SoundCategory.HOSTILE, 2.0f, 0.4f);
		}
		if (this.age >= LIFETIME) {
			world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(),
					SoundCategory.HOSTILE, 2.0f, 0.3f);
			this.discard();
			return;
		}

		pullEntities(world, center, radius);
		eraseBlocks(world, center, radius);
	}

	private void pullEntities(ServerWorld world, Vec3d center, double radius) {
		double reach = radius * 3.0;
		Box box = new Box(center, center).expand(reach);
		List<Entity> targets = world.getOtherEntities(this, box, e -> !(e instanceof BlackHoleEntity));
		for (Entity target : targets) {
			boolean isOwner = this.ownerId != null && this.ownerId.equals(target.getUuid());
			Vec3d delta = center.subtract(target.getPos().add(0, target.getHeight() / 2, 0));
			double dist = Math.max(delta.length(), 0.001);

			if (dist <= radius * 0.6) {
				if (isOwner) {
					continue;
				}
				if (target instanceof ItemEntity) {
					target.discard();
				} else if (target instanceof PlayerEntity p) {
					p.damage(world, world.getDamageSources().outOfWorld(), 6.0f);
				} else if (target instanceof LivingEntity living) {
					living.damage(world, world.getDamageSources().outOfWorld(), 1000.0f);
				} else {
					target.discard();
				}
				continue;
			}

			if (isOwner) {
				continue; // the caster is never dragged in
			}
			double strength = 0.18 * (1.0 - dist / reach) + 0.04;
			Vec3d pull = delta.normalize().multiply(strength);
			target.addVelocity(pull.x, pull.y, pull.z);
			target.velocityModified = true;
			target.fallDistance = 0;
		}
	}

	private void eraseBlocks(ServerWorld world, Vec3d center, double radius) {
		double erase = radius * 0.7;
		for (int i = 0; i < BLOCK_ERASE_ATTEMPTS_PER_TICK; i++) {
			double dx = (world.random.nextDouble() * 2 - 1) * erase;
			double dy = (world.random.nextDouble() * 2 - 1) * erase;
			double dz = (world.random.nextDouble() * 2 - 1) * erase;
			if (dx * dx + dy * dy + dz * dz > erase * erase) {
				continue;
			}
			BlockPos pos = BlockPos.ofFloored(center.add(dx, dy, dz));
			BlockState state = world.getBlockState(pos);
			if (state.isAir() || state.getHardness(world, pos) < 0) {
				continue; // skip air and unbreakable blocks such as bedrock
			}
			world.setBlockState(pos, net.minecraft.block.Blocks.AIR.getDefaultState(), 3);
		}
	}

	private void spawnParticles(double radius, Vec3d center) {
		for (int i = 0; i < 12; i++) {
			double theta = this.random.nextDouble() * Math.PI * 2;
			double phi = Math.acos(2 * this.random.nextDouble() - 1);
			double r = radius * (0.9 + this.random.nextDouble() * 0.2);
			double x = center.x + r * Math.sin(phi) * Math.cos(theta);
			double y = center.y + r * Math.cos(phi);
			double z = center.z + r * Math.sin(phi) * Math.sin(theta);
			this.getWorld().addParticle(ParticleTypes.PORTAL, x, y, z,
					(center.x - x) * 0.4, (center.y - y) * 0.4, (center.z - z) * 0.4);
		}
		this.getWorld().addParticle(ParticleTypes.SQUID_INK, center.x, center.y, center.z, 0, 0, 0);
	}

	@Override
	protected void readCustomDataFromNbt(NbtCompound nbt) {
		this.age = nbt.getInt("Age");
		if (nbt.containsUuid("Owner")) {
			this.ownerId = nbt.getUuid("Owner");
		}
	}

	@Override
	protected void writeCustomDataToNbt(NbtCompound nbt) {
		nbt.putInt("Age", this.age);
		if (this.ownerId != null) {
			nbt.putUuid("Owner", this.ownerId);
		}
	}

	@Override
	public boolean damage(ServerWorld world, DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean isAttackable() {
		return false;
	}
}
