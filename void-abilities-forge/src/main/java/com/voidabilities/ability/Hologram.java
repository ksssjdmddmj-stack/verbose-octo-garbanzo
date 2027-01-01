package com.voidabilities.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Holographic Projection & Illusions.
 * Sends fake block updates to nearby players; the real world is untouched and is
 * sent back to them when the hologram fades.
 */
public final class Hologram {
	private static final int DURATION_TICKS = 20 * 15;
	private static final int RADIUS = 4;
	private static final double VIEW_DISTANCE = 64.0;

	private static final BlockState[] ILLUSIONS = {
			Blocks.LAVA.defaultBlockState(),
			Blocks.AIR.defaultBlockState(),
			Blocks.WATER.defaultBlockState(),
			Blocks.MAGMA_BLOCK.defaultBlockState()
	};

	private Hologram() {}

	public static boolean use(ServerPlayer player) {
		ServerLevel level = (ServerLevel) player.level();

		BlockHitResult hit = Targeting.block(player, 40);
		BlockPos center;
		if (hit != null) {
			center = hit.getBlockPos();
		} else {
			Vec3 ahead = player.getEyePosition().add(player.getLookAngle().scale(12));
			center = BlockPos.containing(ahead).below(2);
		}

		BlockState illusion = ILLUSIONS[level.random.nextInt(ILLUSIONS.length)];
		List<BlockPos> changed = new ArrayList<>();

		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dz = -RADIUS; dz <= RADIUS; dz++) {
				if (dx * dx + dz * dz > RADIUS * RADIUS) {
					continue;
				}
				BlockPos pos = center.offset(dx, 0, dz);
				if (!level.getBlockState(pos).isAir()) {
					changed.add(pos.immutable());
				}
			}
		}
		if (changed.isEmpty()) {
			return false;
		}

		Vec3 centerVec = Vec3.atCenterOf(center);
		List<ServerPlayer> viewers = level.getPlayers(p -> p.distanceToSqr(centerVec) < VIEW_DISTANCE * VIEW_DISTANCE);
		for (BlockPos pos : changed) {
			ClientboundBlockUpdatePacket fake = new ClientboundBlockUpdatePacket(pos, illusion);
			for (ServerPlayer viewer : viewers) {
				viewer.connection.send(fake);
			}
		}

		level.sendParticles(ParticleTypes.END_ROD, center.getX() + 0.5, center.getY() + 1.5, center.getZ() + 0.5,
				50, RADIUS * 0.5, 0.5, RADIUS * 0.5, 0.02);
		level.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.8f);

		// Send the real blocks back when the hologram fades.
		Scheduler.runLater(DURATION_TICKS, () -> {
			List<ServerPlayer> nearby = level.getPlayers(p -> p.distanceToSqr(centerVec) < (VIEW_DISTANCE + 16) * (VIEW_DISTANCE + 16));
			for (BlockPos pos : changed) {
				ClientboundBlockUpdatePacket real = new ClientboundBlockUpdatePacket(pos, level.getBlockState(pos));
				for (ServerPlayer viewer : nearby) {
					viewer.connection.send(real);
				}
			}
			level.sendParticles(ParticleTypes.POOF, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5,
					20, RADIUS * 0.5, 0.3, RADIUS * 0.5, 0.01);
		});
		return true;
	}
}
