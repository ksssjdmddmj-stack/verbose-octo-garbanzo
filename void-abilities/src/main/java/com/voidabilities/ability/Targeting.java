package com.voidabilities.ability;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Ray-casting helpers shared by the abilities. */
public final class Targeting {
	private Targeting() {}

	/** The block the player is looking at, or null if nothing is in range. */
	public static BlockHitResult block(ServerPlayerEntity player, double range) {
		HitResult hit = player.raycast(range, 1.0f, false);
		return hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK ? bhr : null;
	}

	/** The living entity the player is looking at, or null. */
	public static LivingEntity entity(ServerPlayerEntity player, double range) {
		Vec3d start = player.getCameraPosVec(1.0f);
		Vec3d look = player.getRotationVec(1.0f);
		Vec3d end = start.add(look.multiply(range));
		Box box = player.getBoundingBox().stretch(look.multiply(range)).expand(1.0);
		EntityHitResult hit = ProjectileUtil.raycast(player, start, end, box,
				e -> !e.isSpectator() && e.isAlive() && e instanceof LivingEntity, range * range);
		if (hit == null) {
			return null;
		}
		Entity found = hit.getEntity();
		return found instanceof LivingEntity living ? living : null;
	}
}
