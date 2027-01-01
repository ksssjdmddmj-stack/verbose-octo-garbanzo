package com.voidabilities;

import com.voidabilities.ability.Ability;
import com.voidabilities.ability.Hologram;
import com.voidabilities.ability.Metamorphosis;
import com.voidabilities.ability.Possession;
import com.voidabilities.ability.Targeting;
import com.voidabilities.ability.Transmutation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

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

	public VoidScepterItem(Properties properties) {
		super(properties);
	}

	public static Ability selected(Player player) {
		return SELECTED.getOrDefault(player.getUUID(), Ability.BLACK_HOLE);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
		ItemStack stack = user.getItemInHand(hand);
		if (level.isClientSide || !(user instanceof ServerPlayer player)) {
			return InteractionResultHolder.success(stack);
		}

		if (player.isShiftKeyDown()) {
			Ability next = selected(player).next();
			SELECTED.put(player.getUUID(), next);
			player.displayClientMessage(Component.literal("Ability: ")
					.append(Component.literal(next.label).withStyle(ChatFormatting.DARK_PURPLE)), true);
			return InteractionResultHolder.success(stack);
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
			player.getCooldowns().addCooldown(this, ability.cooldownTicks);
			return InteractionResultHolder.success(stack);
		}
		return InteractionResultHolder.fail(stack);
	}

	private static boolean spawnBlackHole(ServerPlayer player) {
		ServerLevel level = (ServerLevel) player.level();
		Vec3 spawnAt;
		BlockHitResult hit = Targeting.block(player, 40);
		if (hit != null) {
			Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
			spawnAt = hit.getLocation().add(normal.scale(2.5));
		} else {
			spawnAt = player.getEyePosition().add(player.getLookAngle().scale(14));
		}
		BlackHoleEntity hole = ModEntities.BLACK_HOLE.get().create(level);
		if (hole == null) {
			return false;
		}
		hole.setPos(spawnAt);
		hole.setOwner(player);
		hole.setCustomName(Component.literal("[NULL]"));
		level.addFreshEntity(hole);
		return true;
	}
}
