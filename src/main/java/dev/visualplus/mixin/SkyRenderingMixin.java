package dev.visualplus.mixin;

import dev.visualplus.Designs;
import dev.visualplus.VisualPlus;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRendering.class)
public class SkyRenderingMixin {
	@Inject(method = "updateRenderState", at = @At("TAIL"))
	private void visualplus$sky(ClientWorld world, float tickProgress, Camera camera, SkyRenderState state, CallbackInfo ci) {
		var sky = VisualPlus.config.sky;
		if (sky == Designs.Sky.VANILLA || world.getRegistryKey() != World.OVERWORLD) return;
		state.skyColor = 0xFF000000 | sky.top();
		state.sunriseAndSunsetColor = 0;
		state.starBrightness = sky.stars;
	}
}
