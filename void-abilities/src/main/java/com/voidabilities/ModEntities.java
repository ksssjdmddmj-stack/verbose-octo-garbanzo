package com.voidabilities;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;

public class ModEntities {
	public static final RegistryKey<EntityType<?>> BLACK_HOLE_KEY =
			RegistryKey.of(RegistryKeys.ENTITY_TYPE, VoidAbilitiesMod.id("black_hole"));

	public static final EntityType<BlackHoleEntity> BLACK_HOLE = Registry.register(
			Registries.ENTITY_TYPE,
			BLACK_HOLE_KEY,
			EntityType.Builder.<BlackHoleEntity>create(BlackHoleEntity::new, SpawnGroup.MISC)
					.dimensions(1.0f, 1.0f)
					.maxTrackingRange(16)
					.dropsNothing()
					.build(BLACK_HOLE_KEY));

	public static void register() {
		// Static initialiser does the work; this just forces class loading.
	}
}
