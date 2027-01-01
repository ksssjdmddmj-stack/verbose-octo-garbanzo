package com.voidabilities.ability;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Holographic Projection & Illusions.
 * Sends fake block updates to nearby players, so the terrain looks different to them
 * while the real world is untouched. After a while the real blocks are sent back.
 */
public final class Hologram {
	private static final int DURATION_TICKS = 20 * 15;
	private static final int RADIUS = 4;
	private static final double VIEW_DISTANCE = 64.0;

	private static final BlockState[] ILLUSIONS = {
			Blocks.LAVA.getDefaultState(),   // a lava moat
			Blocks.AIR.getDefaultState(),    // a bottomless pit
			Blocks.WATER.getDefaultState(),  // a pond
			Blocks.MAGMA_BLOCK.getDefaultState()
	};

	private Hologram() {}

	public static boolean use(ServerPlayerEntity player) {
		ServerWorld world = player.getServerWorld();

		BlockHitResult hit = Targeting.block(player, 40);
		BlockPos center;
		if (hit != null) {
			center = hit.getBlockPos();
		} else {
			Vec3d ahead = player.getCameraPosVec(1.0f).add(player.getRotationVec(1.0f).multiply(12));
			center = BlockPos.ofFloored(ahead).down(2);
		}

		BlockState illusion = ILLUSIONS[world.random.nextInt(ILLUSIONS.length)];
		List<BlockPos> changed = new ArrayList<>();

		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dz = -RADIUS; dz <= RADIUS; dz++) {
				if (dx * dx + dz * dz > RADIUS * RADIUS) {
					continue;
				}
				BlockPos pos = center.add(dx, 0, dz);
				if (!world.getBlockState(pos).isAir()) {
					changed.add(pos.toImmutable());
				}
			}
		}
		if (changed.isEmpty()) {
			return false;
		}

		List<ServerPlayerEntity> viewers = world.getPlayers(p -> p.squaredDistanceTo(Vec3d.ofCenter(center)) < VIEW_DISTANCE * VIEW_DISTANCE);
		for (BlockPos pos : changed) {
			BlockUpdateS2CPacket fake = new BlockUpdateS2CPacket(pos, illusion);
			for (ServerPlayerEntity viewer : viewers) {
				viewer.networkHandler.sendPacket(fake);
			}
		}

		world.spawnParticles(ParticleTypes.END_ROD, center.getX() + 0.5, center.getY() + 1.5, center.getZ() + 0.5,
				50, RADIUS * 0.5, 0.5, RADIUS * 0.5, 0.02);
		world.playSound(null, center, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 1.0f, 1.8f);

		// Send the real blocks back when the hologram fades.
		Scheduler.runLater(DURATION_TICKS, () -> {
			List<ServerPlayerEntity> nearby = world.getPlayers(p -> p.squaredDistanceTo(Vec3d.ofCenter(center)) < (VIEW_DISTANCE + 16) * (VIEW_DISTANCE + 16));
			for (BlockPos pos : changed) {
				BlockUpdateS2CPacket real = new BlockUpdateS2CPacket(pos, world.getBlockState(pos));
				for (ServerPlayerEntity viewer : nearby) {
					viewer.networkHandler.sendPacket(real);
				}
			}
			world.spawnParticles(ParticleTypes.POOF, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5,
					20, RADIUS * 0.5, 0.3, RADIUS * 0.5, 0.01);
		});
		return true;
	}
}
