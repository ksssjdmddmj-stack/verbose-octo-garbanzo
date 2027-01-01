package com.voidabilities;

import com.voidabilities.ability.Ability;
import com.voidabilities.ability.Hologram;
import com.voidabilities.ability.Metamorphosis;
import com.voidabilities.ability.Possession;
import com.voidabilities.ability.Targeting;
import com.voidabilities.ability.Transmutation;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Void Scepter.
 * Sneak + right-click: cycle ability.  Right-click: use the selected ability.
 */
public class VoidScepterItem extends Item {
	/** Selected ability per player (resets when the server restarts). */
	private static final Map<UUID, Ability> SELECTED = new HashMap<>();

	public VoidScepterItem(Settings settings) {
		super(settings);
	}

	public static Ability selected(PlayerEntity player) {
		return SELECTED.getOrDefault(player.getUuid(), Ability.BLACK_HOLE);
	}

	@Override
	public ActionResult use(World world, PlayerEntity user, Hand hand) {
		if (world.isClient || !(user instanceof ServerPlayerEntity player)) {
			return ActionResult.SUCCESS;
		}
		ItemStack stack = user.getStackInHand(hand);

		if (player.isSneaking()) {
			Ability next = selected(player).next();
			SELECTED.put(player.getUuid(), next);
			player.sendMessage(Text.literal("Ability: ").append(Text.literal(next.label).formatted(Formatting.DARK_PURPLE)), true);
			return ActionResult.SUCCESS;
		}

		Ability ability = selected(player);
		boolean used = switch (ability) {
			case BLACK_HOLE -> spawnBlackHole(player);
			case TRANSMUTE_FLESH, TRANSMUTE_COPY, TRANSMUTE_REPAIR, TRANSMUTE_DISMANTLE, TRANSMUTE_ROTATE ->
					Transmutation.use(player, ability);
			case METAMORPHOSIS -> Metamorphosis.use(player);
			case POSSESSION -> Possession.use(player);
			case HOLOGRAM -> Hologram.use(player);
		};

		if (used) {
			player.getItemCooldownManager().set(stack, ability.cooldownTicks);
			return ActionResult.SUCCESS;
		}
		return ActionResult.FAIL;
	}

	private static boolean spawnBlackHole(ServerPlayerEntity player) {
		ServerWorld world = player.getServerWorld();
		Vec3d spawnAt;
		BlockHitResult hit = Targeting.block(player, 40);
		if (hit != null) {
			spawnAt = hit.getPos().add(Vec3d.of(hit.getSide().getVector()).multiply(2.5));
		} else {
			spawnAt = player.getCameraPosVec(1.0f).add(player.getRotationVec(1.0f).multiply(14));
		}
		BlackHoleEntity hole = ModEntities.BLACK_HOLE.create(world, SpawnReason.TRIGGERED);
		if (hole == null) {
			return false;
		}
		hole.setPosition(spawnAt);
		hole.setOwner(player);
		hole.setCustomName(Text.literal("[NULL]"));
		world.spawnEntity(hole);
		return true;
	}
}
