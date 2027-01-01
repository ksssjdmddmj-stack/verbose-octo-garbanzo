package com.voidabilities.ability;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockRotation;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;

import java.util.Map;

/** Matter & Transmutation: copy, repair, dismantle, rotate or turn inorganic blocks into flesh. */
public final class Transmutation {
	private static final double RANGE = 30.0;

	/** Blocks the "flesh" transmutation can produce; the first one is the base "flesh". */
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
	public static boolean use(ServerPlayerEntity player, Ability ability) {
		ServerWorld world = player.getServerWorld();

		if (ability == Ability.TRANSMUTE_REPAIR) {
			boolean repaired = repairHeldItems(player);
			BlockHitResult hit = Targeting.block(player, RANGE);
			if (hit != null) {
				repaired |= repairBlocks(world, hit.getBlockPos());
			}
			if (repaired) {
				world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_SMITHING_TABLE_USE,
						SoundCategory.PLAYERS, 1.0f, 1.2f);
			}
			return repaired;
		}

		BlockHitResult hit = Targeting.block(player, RANGE);
		if (hit == null) {
			return false;
		}
		BlockPos pos = hit.getBlockPos();

		boolean changed = switch (ability) {
			case TRANSMUTE_FLESH -> toFlesh(world, pos, 2);
			case TRANSMUTE_COPY -> copy(world, pos, hit);
			case TRANSMUTE_DISMANTLE -> dismantle(world, player, pos, 1);
			case TRANSMUTE_ROTATE -> rotate(world, pos, 1);
			default -> false;
		};
		if (changed) {
			world.spawnParticles(ParticleTypes.WITCH, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
					30, 0.8, 0.8, 0.8, 0.05);
			world.playSound(null, pos, SoundEvents.BLOCK_SCULK_SPREAD, SoundCategory.PLAYERS, 1.0f, 0.8f);
		}
		return changed;
	}

	/** Anything that is a solid, breakable, non-living block counts as inorganic. */
	private static boolean isInorganic(ServerWorld world, BlockPos pos, BlockState state) {
		if (state.isAir() || state.getHardness(world, pos) < 0 || state.hasBlockEntity()) {
			return false;
		}
		if (!state.getFluidState().isEmpty()) {
			return false;
		}
		return state.isIn(BlockTags.PICKAXE_MINEABLE) || state.isIn(BlockTags.BASE_STONE_OVERWORLD)
				|| state.isIn(BlockTags.BASE_STONE_NETHER) || state.isIn(BlockTags.DEEPSLATE_ORE_REPLACEABLES);
	}

	private static boolean toFlesh(ServerWorld world, BlockPos center, int radius) {
		boolean any = false;
		for (BlockPos pos : BlockPos.iterate(center.add(-radius, -radius, -radius), center.add(radius, radius, radius))) {
			if (pos.getSquaredDistance(center) > radius * radius + 1) {
				continue;
			}
			BlockState state = world.getBlockState(pos);
			if (isInorganic(world, pos, state)) {
				Block flesh = FLESH[world.random.nextInt(FLESH.length)];
				world.setBlockState(pos, flesh.getDefaultState());
				any = true;
			}
		}
		return any;
	}

	private static boolean copy(ServerWorld world, BlockPos source, BlockHitResult hit) {
		BlockState state = world.getBlockState(source);
		if (state.isAir() || state.hasBlockEntity()) {
			return false;
		}
		BlockPos target = source.offset(hit.getSide());
		if (!world.getBlockState(target).isReplaceable()) {
			return false;
		}
		world.setBlockState(target, state);
		return true;
	}

	private static boolean dismantle(ServerWorld world, ServerPlayerEntity player, BlockPos center, int radius) {
		boolean any = false;
		for (BlockPos pos : BlockPos.iterate(center.add(-radius, -radius, -radius), center.add(radius, radius, radius))) {
			BlockState state = world.getBlockState(pos.toImmutable());
			if (isInorganic(world, pos, state)) {
				world.breakBlock(pos.toImmutable(), true, player);
				any = true;
			}
		}
		return any;
	}

	private static boolean rotate(ServerWorld world, BlockPos center, int radius) {
		boolean any = false;
		for (BlockPos pos : BlockPos.iterate(center.add(-radius, -radius, -radius), center.add(radius, radius, radius))) {
			BlockState state = world.getBlockState(pos);
			if (state.isAir()) {
				continue;
			}
			BlockState rotated = state.rotate(BlockRotation.CLOCKWISE_90);
			if (rotated != state) {
				world.setBlockState(pos.toImmutable(), rotated);
				any = true;
			}
		}
		return any;
	}

	private static boolean repairBlocks(ServerWorld world, BlockPos center) {
		boolean any = false;
		int radius = 2;
		for (BlockPos pos : BlockPos.iterate(center.add(-radius, -radius, -radius), center.add(radius, radius, radius))) {
			BlockState state = world.getBlockState(pos);
			Block fixed = REPAIRS.get(state.getBlock());
			if (fixed != null) {
				world.setBlockState(pos.toImmutable(), fixed.getDefaultState());
				any = true;
			}
		}
		return any;
	}

	private static boolean repairHeldItems(ServerPlayerEntity player) {
		boolean any = false;
		for (ItemStack stack : new ItemStack[] {player.getOffHandStack(), player.getMainHandStack()}) {
			if (stack.isDamageable() && stack.getDamage() > 0) {
				stack.setDamage(0);
				any = true;
			}
		}
		return any;
	}
}
