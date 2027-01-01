package com.springlock;

import com.springlock.client.ClientHooks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * One piece of the Spring-Lock Suit (or of the rotted husk it turns into).
 * The body piece stores which of the 8 springs are unlocked as a bitmask.
 */
public class SpringSuitItem extends ArmorItem {
	public static final int SPRING_COUNT = 8;
	public static final int ALL = (1 << SPRING_COUNT) - 1;
	private static final String TAG = "Springs";
	/** Ticks of being wet (with a spring unlocked) before the springs snap. */
	private static final int SNAP_AFTER_TICKS = 30;

	/** Player UUID -> ticks spent wet while a spring is unlocked. */
	private static final Map<UUID, Integer> WET = new HashMap<>();

	private final boolean husk;

	public SpringSuitItem(ArmorMaterial material, Type type, Properties properties, boolean husk) {
		super(material, type, properties);
		this.husk = husk;
	}

	public boolean isHusk() {
		return husk;
	}

	public static int getMask(ItemStack stack) {
		if (!(stack.getItem() instanceof SpringSuitItem) || !stack.hasTag()) {
			return 0;
		}
		return stack.getTag().getInt(TAG) & ALL;
	}

	public static void setMask(ItemStack stack, int mask) {
		stack.getOrCreateTag().putInt(TAG, mask & ALL);
	}

	/** The suit body the player is wearing, else one in their hands, else EMPTY. */
	public static ItemStack findSuit(Player player) {
		for (ItemStack stack : new ItemStack[] {player.getItemBySlot(EquipmentSlot.CHEST),
				player.getMainHandItem(), player.getOffhandItem()}) {
			if (stack.getItem() instanceof SpringSuitItem suit && !suit.husk
					&& suit.getType() == Type.CHESTPLATE) {
				return stack;
			}
		}
		return ItemStack.EMPTY;
	}

	public static void clearState(UUID id) {
		WET.remove(id);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		// Sneak + right-click the body piece: open the spring panel. Plain right-click equips it as usual.
		if (!husk && getType() == Type.CHESTPLATE && player.isShiftKeyDown()) {
			if (level.isClientSide) {
				DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientHooks::openSpringScreen);
			}
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
		}
		return super.use(level, player, hand);
	}

	@Override
	public void onArmorTick(ItemStack stack, Level level, Player player) {
		if (level.isClientSide || getType() != Type.CHESTPLATE) {
			return;
		}
		if (husk) {
			tickHusk(player);
		} else {
			tickSuit(stack, player);
		}
	}

	private static void tickHusk(Player player) {
		if (player.tickCount % 20 != 0) {
			return;
		}
		effect(player, MobEffects.MOVEMENT_SPEED, 60, 1);
		effect(player, MobEffects.DAMAGE_BOOST, 60, 1);
		effect(player, MobEffects.DAMAGE_RESISTANCE, 60, 0);
		effect(player, MobEffects.HEALTH_BOOST, 60, 1);
		effect(player, MobEffects.NIGHT_VISION, 260, 0);
	}

	private static void tickSuit(ItemStack stack, Player player) {
		int mask = getMask(stack);
		UUID id = player.getUUID();
		ServerLevel level = (ServerLevel) player.level();

		boolean wet = player.isInWaterRainOrBubble();
		if (mask != 0 && wet && !player.isCreative() && !player.isSpectator()) {
			int ticks = WET.merge(id, 1, Integer::sum);
			if (ticks == 1) {
				player.displayClientMessage(Component.literal("Moisture is seeping into the springs...")
						.withStyle(ChatFormatting.RED), true);
			}
			if (ticks % 10 == 0) {
				level.playSound(null, player.blockPosition(), SoundEvents.IRON_TRAPDOOR_CLOSE,
						SoundSource.PLAYERS, 0.8f, 0.5f);
			}
			if (ticks >= SNAP_AFTER_TICKS) {
				WET.remove(id);
				snap(player, level);
				return;
			}
		} else {
			WET.computeIfPresent(id, (k, v) -> v > 2 ? v - 2 : null);
		}

		if (player.tickCount % 20 == 0) {
			if (mask == ALL) {
				// Fully unlocked: you are inside the suit.
				effect(player, MobEffects.MOVEMENT_SPEED, 60, 0);
				effect(player, MobEffects.DAMAGE_BOOST, 60, 0);
			} else if (mask == 0) {
				effect(player, MobEffects.DAMAGE_RESISTANCE, 60, 0);
			}
		}
	}

	private static void snap(Player player, ServerLevel level) {
		level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_BREAK, SoundSource.PLAYERS, 1.5f, 0.6f);
		level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 2.0f, 0.5f);
		level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1, player.getZ(), 40, 0.4, 0.6, 0.4, 0.3);
		if (player instanceof ServerPlayer sp && sp.getServer() != null) {
			sp.getServer().getPlayerList().broadcastSystemMessage(
					Component.literal(sp.getGameProfile().getName() + "'s springs snapped.")
							.withStyle(ChatFormatting.DARK_RED), false);
		}
		player.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
	}

	private static void effect(Player player, MobEffect effect, int duration, int amplifier) {
		player.addEffect(new MobEffectInstance(effect, duration, amplifier, false, false, true));
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
		if (husk) {
			tooltip.add(Component.literal("Something still lives in here.").withStyle(ChatFormatting.DARK_GREEN));
			return;
		}
		if (getType() != Type.CHESTPLATE) {
			tooltip.add(Component.literal("Part of the Spring-Lock Suit.").withStyle(ChatFormatting.GRAY));
			return;
		}
		int open = Integer.bitCount(getMask(stack));
		tooltip.add(Component.literal("Springs unlocked: " + open + "/" + SPRING_COUNT)
				.withStyle(open == 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
		tooltip.add(Component.literal("Sneak + right-click, or press G while worn, for the spring panel.")
				.withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.literal("Keep it dry.").withStyle(ChatFormatting.DARK_RED));
	}
}
