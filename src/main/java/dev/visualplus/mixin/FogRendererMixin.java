package dev.visualplus.mixin;

import dev.visualplus.Designs;
import dev.visualplus.SkyRenderer;
import dev.visualplus.VisualPlus;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class FogRendererMixin {
	@Inject(method = "getFogColor", at = @At("RETURN"))
	private void visualplus$fog(Camera camera, float tickProgress, ClientWorld world, int viewDistance,
			float skyDarkness, CallbackInfoReturnable<Vector4f> cir) {
		var sky = VisualPlus.config.sky;
		if (sky.design == Designs.Sky.VANILLA || !sky.matchFog || world.getRegistryKey() != World.OVERWORLD
				|| camera.getSubmersionType() != CameraSubmersionType.NONE) return;
		int rgb = SkyRenderer.fog;
		Vector4f color = cir.getReturnValue();
		color.set((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, color.w);
	}
}
