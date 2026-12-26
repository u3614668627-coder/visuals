package dev.visualplus;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;

final class CrosshairHud {
	static String[] rows() {
		var cfg = VisualPlus.config.crosshair;
		return cfg.design == Designs.Crosshair.CUSTOM ? cfg.custom : cfg.design.rows;
	}

	static void render(DrawContext context) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || !client.options.getPerspective().isFirstPerson()) return;

		var cfg = VisualPlus.config.crosshair;
		int cx = context.getScaledWindowWidth() / 2, cy = context.getScaledWindowHeight() / 2;
		boolean target = cfg.highlight && client.targetedEntity instanceof LivingEntity;
		int color = (target ? cfg.targetColor : cfg.color).argb(cfg.opacity);
		int size = Math.round(cfg.size);
		draw(context, rows(), cx, cy, size, color, cfg.outline ? cfg.outlineColor.argb(cfg.opacity * 0.7f) : 0);

		// Replacing the vanilla crosshair also removes its attack indicator, so draw a small one.
		float cooldown = client.player.getAttackCooldownProgress(0f);
		if (cfg.cooldown && cooldown < 1f) {
			int y = cy + 7 * size + 3;
			context.fill(cx - 8, y, cx + 8, y + 2, 0x80000000);
			context.fill(cx - 8, y, cx - 8 + (int) (16 * cooldown), y + 2, color);
		}
	}

	/** Draws pixel art centred on (cx, cy); outline 0 means none. */
	static void draw(DrawContext context, String[] rows, int cx, int cy, int size, int color, int outline) {
		if (rows.length == 0) return;
		int left = cx - rows[0].length() * size / 2, top = cy - rows.length * size / 2;
		for (int pass = outline == 0 ? 1 : 0; pass < 2; pass++) {
			for (int r = 0; r < rows.length; r++) {
				for (int c = 0; c < rows[r].length(); c++) {
					if (rows[r].charAt(c) != '#') continue;
					int x = left + c * size, y = top + r * size;
					if (pass == 0) context.fill(x - 1, y - 1, x + size + 1, y + size + 1, outline);
					else context.fill(x, y, x + size, y + size, color);
				}
			}
		}
	}
}
