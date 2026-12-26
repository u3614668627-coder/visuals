package dev.visualplus;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Smooth rounded shapes and clean text. All coordinates are menu units. */
final class Ui {
	static final StyleSpriteSource REGULAR = font("regular"), BOLD = font("bold"), TITLE = font("title");

	/** Screen pixels per menu unit, set by the menu every frame. */
	static int px = 3;

	private static StyleSpriteSource font(String name) {
		return new StyleSpriteSource.Font(Identifier.of("visualplus", name));
	}

	private static Text styled(String s, StyleSpriteSource font) {
		return Text.literal(s).setStyle(Style.EMPTY.withFont(font));
	}

	static void text(DrawContext c, String s, int x, int y, int color, StyleSpriteSource font) {
		c.drawText(MinecraftClient.getInstance().textRenderer, styled(s, font), x, y, color, false);
	}

	static int width(String s, StyleSpriteSource font) {
		return MinecraftClient.getInstance().textRenderer.getWidth(styled(s, font));
	}

	static String fit(String s, int max, StyleSpriteSource font) {
		if (width(s, font) <= max) return s;
		while (!s.isEmpty() && width(s + "...", font) > max) s = s.substring(0, s.length() - 1);
		return s + "...";
	}

	static void rect(DrawContext c, int x, int y, int w, int h, int r, int color) {
		gradient(c, x, y, w, h, r, color, color);
	}

	/** Rounded rectangle with a vertical gradient and anti-aliased corners. */
	static void gradient(DrawContext c, int x, int y, int w, int h, int r, int top, int bottom) {
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(1f / px, 1f / px);
		int left = x * px, right = (x + w) * px, height = h * px, radius = Math.min(r * px, height / 2);
		for (int row = 0; row < height; row++) {
			int color = blend(top, bottom, row / (float) height);
			int edge = Math.min(row, height - 1 - row);
			float inset = 0;
			if (edge < radius) {
				float d = radius - edge - 0.5f;
				inset = radius - (float) Math.sqrt(Math.max(0, radius * radius - d * d));
			}
			int full = (int) Math.ceil(inset);
			int sy = y * px + row;
			c.fill(left + full, sy, right - full, sy + 1, color);
			float part = full - inset;
			if (part > 0.05f) {
				int soft = (int) ((color >>> 24) * part) << 24 | color & 0xFFFFFF;
				c.fill(left + full - 1, sy, left + full, sy + 1, soft);
				c.fill(right - full, sy, right - full + 1, sy + 1, soft);
			}
		}
		c.getMatrices().popMatrix();
	}

	static void outline(DrawContext c, int x, int y, int w, int h, int r, int color) {
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(1f / px, 1f / px);
		int left = x * px, right = (x + w) * px, height = h * px, radius = Math.min(r * px, height / 2);
		int previous = radius;
		for (int row = 0; row < height; row++) {
			int edge = Math.min(row, height - 1 - row);
			int inset = 0;
			if (edge < radius) {
				float d = radius - edge - 0.5f;
				inset = Math.round(radius - (float) Math.sqrt(Math.max(0, radius * radius - d * d)));
			}
			int sy = y * px + row;
			if (row == 0 || row == height - 1) {
				c.fill(left + inset, sy, right - inset, sy + 1, color);
			} else {
				int other = row < height / 2 ? previous : insetAt(edge - 1, radius);
				int run = Math.max(1, other - inset);
				c.fill(left + inset, sy, left + inset + run, sy + 1, color);
				c.fill(right - inset - run, sy, right - inset, sy + 1, color);
			}
			previous = inset;
		}
		c.getMatrices().popMatrix();
	}

	private static int insetAt(int edge, int radius) {
		if (edge >= radius) return 0;
		float d = radius - Math.max(0, edge) - 0.5f;
		return Math.round(radius - (float) Math.sqrt(Math.max(0, radius * radius - d * d)));
	}

	private static int blend(int a, int b, float t) {
		int alpha = (int) ((a >>> 24) + ((b >>> 24) - (a >>> 24)) * t);
		return alpha << 24 | Col.mix(a & 0xFFFFFF, b & 0xFFFFFF, t);
	}

	/** Pixel art where every non-dot character is filled. */
	static void art(DrawContext c, String[] rows, int x, int y, int size, int color) {
		for (int r = 0; r < rows.length; r++) {
			for (int i = 0; i < rows[r].length(); i++) {
				if (rows[r].charAt(i) != '.') c.fill(x + i * size, y + r * size, x + (i + 1) * size, y + (r + 1) * size, color);
			}
		}
	}
}
