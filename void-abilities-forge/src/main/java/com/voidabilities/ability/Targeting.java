package com.voidabilities.ability;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Ray-casting helpers shared by the abilities. */
public final class Targeting {
	private Targeting() {}

	/** The block the player is looking at, or null if nothing is in range. */
	public static BlockHitResult block(ServerPlayer player, double range) {
		HitResult hit = player.pick(range, 1.0f, false);
		return hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK ? bhr : null;
	}

	/** The living entity the player is looking at, or null. */
	public static LivingEntity entity(ServerPlayer player, double range) {
		Vec3 start = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Vec3 end = start.add(look.scale(range));
		AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, start, end, box,
				e -> !e.isSpectator() && e.isAlive() && e instanceof LivingEntity, range * range);
		if (hit == null) {
			return null;
		}
		Entity found = hit.getEntity();
		return found instanceof LivingEntity living ? living : null;
	}
}
