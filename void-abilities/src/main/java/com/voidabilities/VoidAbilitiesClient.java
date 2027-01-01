package com.voidabilities;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.render.entity.EmptyEntityRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class VoidAbilitiesClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// The black hole is drawn entirely with particles (see BlackHoleEntity), so no model is needed.
		EntityRendererRegistry.register(ModEntities.BLACK_HOLE, EmptyEntityRenderer::new);
	}
}
