package com.voidabilities.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Map;

/** Matter & Transmutation: copy, repair, dismantle, rotate or turn inorganic blocks into flesh. */
public final class Transmutation {
	private static final double RANGE = 30.0;

	private static final Block[] FLESH = {
			Blocks.NETHER_WART_BLOCK, Blocks.NETHER_WART_BLOCK, Blocks.NETHER_WART_BLOCK,
			Blocks.SHROOMLIGHT, Blocks.MOSS_BLOCK, Blocks.WARPED_WART_BLOCK
	};

	private static final Map<Block, Block> REPAIRS = Map.of(
			Blocks.CRACKED_STONE_BRICKS, Blocks.STONE_BRICKS,
			Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICKS,
			Blocks.CRACKED_DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES,
			Blocks.CRACKED_NETHER_BRICKS, Blocks.NETHER_BRICKS,
			Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS,
			Blocks.DAMAGED_ANVIL, Blocks.ANVIL,
			Blocks.CHIPPED_ANVIL, Blocks.ANVIL,
			Blocks.INFESTED_CRACKED_STONE_BRICKS, Blocks.STONE_BRICKS,
			Blocks.COBBLESTONE, Blocks.STONE);

	private Transmutation() {}

	/** @return true if the ability did something (so the cooldown should start). */
	public static boolean use(ServerPlayer player, Ability ability) {
		ServerLevel level = (ServerLevel) player.level();

		if (ability == Ability.TRANSMUTE_REPAIR) {
			boolean repaired = repairHeldItems(player);
			BlockHitResult hit = Targeting.block(player, RANGE);
			if (hit != null) {
				repaired |= repairBlocks(level, hit.getBlockPos());
			}
			if (repaired) {
				level.playSound(null, player.blockPosition(), SoundEvents.SMITHING_TABLE_USE,
						SoundSource.PLAYERS, 1.0f, 1.2f);
			}
			return repaired;
		}

		BlockHitResult hit = Targeting.block(player, RANGE);
		if (hit == null) {
			return false;
		}
		BlockPos pos = hit.getBlockPos();

		boolean changed = switch (ability) {
			case TRANSMUTE_FLESH -> toFlesh(level, pos, 2);
			case TRANSMUTE_COPY -> copy(level, pos, hit);
			case TRANSMUTE_DISMANTLE -> dismantle(level, player, pos, 1);
			case TRANSMUTE_ROTATE -> rotate(level, pos, 1);
			default -> false;
		};
		if (changed) {
			level.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
					30, 0.8, 0.8, 0.8, 0.05);
			level.playSound(null, pos, SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.PLAYERS, 1.0f, 0.8f);
		}
		return changed;
	}

	/** Anything that is a solid, breakable, non-living block counts as inorganic. */
	private static boolean isInorganic(ServerLevel level, BlockPos pos, BlockState state) {
		if (state.isAir() || state.getDestroySpeed(level, pos) < 0 || state.hasBlockEntity()) {
			return false;
		}
		if (!state.getFluidState().isEmpty()) {
			return false;
		}
		return state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.BASE_STONE_OVERWORLD)
				|| state.is(BlockTags.BASE_STONE_NETHER) || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES);
	}

	private static boolean toFlesh(ServerLevel level, BlockPos center, int radius) {
		boolean any = false;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
			if (pos.distSqr(center) > radius * radius + 1) {
				continue;
			}
			BlockState state = level.getBlockState(pos);
			if (isInorganic(level, pos, state)) {
				Block flesh = FLESH[level.random.nextInt(FLESH.length)];
				level.setBlockAndUpdate(pos.immutable(), flesh.defaultBlockState());
				any = true;
			}
		}
		return any;
	}

	private static boolean copy(ServerLevel level, BlockPos source, BlockHitResult hit) {
		BlockState state = level.getBlockState(source);
		if (state.isAir() || state.hasBlockEntity()) {
			return false;
		}
		BlockPos target = source.relative(hit.getDirection());
		if (!level.getBlockState(target).canBeReplaced()) {
			return false;
		}
		level.setBlockAndUpdate(target, state);
		return true;
	}

	private static boolean dismantle(ServerLevel level, ServerPlayer player, BlockPos center, int radius) {
		boolean any = false;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
			BlockPos p = pos.immutable();
			BlockState state = level.getBlockState(p);
			if (isInorganic(level, p, state)) {
				level.destroyBlock(p, true, player);
				any = true;
			}
		}
		return any;
	}

	private static boolean rotate(ServerLevel level, BlockPos center, int radius) {
		boolean any = false;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
			BlockState state = level.getBlockState(pos);
			if (state.isAir()) {
				continue;
			}
			BlockState rotated = state.rotate(Rotation.CLOCKWISE_90);
			if (rotated != state) {
				level.setBlockAndUpdate(pos.immutable(), rotated);
				any = true;
			}
		}
		return any;
	}

	private static boolean repairBlocks(ServerLevel level, BlockPos center) {
		boolean any = false;
		int radius = 2;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
			BlockState state = level.getBlockState(pos);
			Block fixed = REPAIRS.get(state.getBlock());
			if (fixed != null) {
				level.setBlockAndUpdate(pos.immutable(), fixed.defaultBlockState());
				any = true;
			}
		}
		return any;
	}

	private static boolean repairHeldItems(ServerPlayer player) {
		boolean any = false;
		for (ItemStack stack : new ItemStack[] {player.getOffhandItem(), player.getMainHandItem()}) {
			if (stack.isDamageableItem() && stack.getDamageValue() > 0) {
				stack.setDamageValue(0);
				any = true;
			}
		}
		return any;
	}
}
