package dev.visualplus;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class VisualPlus implements ClientModInitializer {
	public static Config config;

	@Override
	public void onInitializeClient() {
		config = Config.load();

		KeyBinding menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.visualplus.menu",
				GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.create(Identifier.of("visualplus", "main"))));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.wasPressed()) {
				if (client.currentScreen == null) client.setScreen(new MenuScreen());
			}
			Effects.tick(client);
		});

		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (context, tickCounter) -> {
			if (config.crosshair.design == Designs.Crosshair.VANILLA) vanilla.render(context, tickCounter);
			else CrosshairHud.render(context);
		});

		AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (world.isClient() && player == MinecraftClient.getInstance().player && !player.isSpectator()) {
				Effects.hit(world, player, entity);
			}
			return ActionResult.PASS;
		});

		WorldRenderEvents.AFTER_ENTITIES.register(context -> {
			SkyRenderer.render(context);
			JumpCircles.render(context);
		});

		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof PlayerEntityRenderer<?> playerRenderer) {
				helper.register(new EarsFeature(playerRenderer));
			}
		});
	}
}
