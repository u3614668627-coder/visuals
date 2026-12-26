package dev.visualplus;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

final class CrosshairHud {
	static void render(DrawContext context) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || !client.options.getPerspective().isFirstPerson()) return;

		var config = VisualPlus.config;
		int cx = context.getScaledWindowWidth() / 2, cy = context.getScaledWindowHeight() / 2;
		int color = 0xFF000000 | config.crosshairTint.rgb(0xFFFFFF);
		draw(context, config.crosshair.rows, cx, cy, config.crosshairSize, color);

		// Replacing the vanilla crosshair also removes its attack indicator, so draw a small one.
		float cooldown = client.player.getAttackCooldownProgress(0f);
		if (cooldown < 1f) {
			int y = cy + 6 * config.crosshairSize + 2;
			context.fill(cx - 8, y, cx + 8, y + 2, 0x80000000);
			context.fill(cx - 8, y, cx - 8 + (int) (16 * cooldown), y + 2, color);
		}
	}

	static void draw(DrawContext context, String[] rows, int cx, int cy, int size, int color) {
		if (rows.length == 0) return;
		int left = cx - rows[0].length() * size / 2, top = cy - rows.length * size / 2;
		// pass 0 = shadow, pass 1 = colour
		for (int pass = 0; pass < 2; pass++) {
			for (int r = 0; r < rows.length; r++) {
				for (int c = 0; c < rows[r].length(); c++) {
					if (rows[r].charAt(c) != '#') continue;
					int x = left + c * size + (1 - pass), y = top + r * size + (1 - pass);
					context.fill(x, y, x + size, y + size, pass == 0 ? 0x80000000 : color);
				}
			}
		}
	}
}
