package dev.visualplus;

import java.util.function.Consumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
	private static final String[] LABELS = {"Sky", "Crosshair", "Jump circle", "Walk particles", "Hit particles", "Ears"};
	private static final int PANEL = 376, ROW = 24;

	public MenuScreen() {
		super(Text.literal("VisualPlus"));
	}

	private int left() { return (width - PANEL) / 2; }
	private int top() { return Math.max(4, (height - 224) / 2); }

	@Override
	protected void init() {
		var c = VisualPlus.config;
		picker(0, c.sky, v -> c.sky = v);
		picker(1, c.crosshair, v -> c.crosshair = v);
		picker(2, c.circle, v -> c.circle = v);
		picker(3, c.walk, v -> c.walk = v);
		picker(4, c.hit, v -> c.hit = v);
		picker(5, c.ears, v -> c.ears = v);

		// The crosshair, circle and particles have no "design default" colour, so AUTO is skipped.
		tint(1, c.crosshairTint, false, v -> c.crosshairTint = v);
		tint(2, c.circleTint, false, v -> c.circleTint = v);
		tint(3, c.walkTint, false, v -> c.walkTint = v);
		tint(4, c.hitTint, false, v -> c.hitTint = v);
		tint(5, c.earTint, true, v -> c.earTint = v);

		button("Size " + c.crosshairSize, 322, 1, 50, () -> c.crosshairSize = c.crosshairSize % 3 + 1);
		button("x" + c.hitAmount, 322, 4, 50, () -> c.hitAmount = c.hitAmount >= 40 ? 4 : c.hitAmount + 4);

		addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
				.dimensions(width / 2 - 50, top() + 200, 100, 20).build());
	}

	private <E extends Enum<E>> void picker(int row, E current, Consumer<E> set) {
		E[] all = current.getDeclaringClass().getEnumConstants();
		int i = current.ordinal(), n = all.length;
		button("<", 82, row, 20, () -> set.accept(all[(i + n - 1) % n]));
		button(Designs.pretty(current), 104, row, 108, () -> set.accept(all[(i + 1) % n]));
		button(">", 214, row, 20, () -> set.accept(all[(i + 1) % n]));
	}

	private void tint(int row, Designs.Tint current, boolean allowAuto, Consumer<Designs.Tint> set) {
		var all = Designs.Tint.values();
		int next = (current.ordinal() + 1) % all.length;
		if (!allowAuto && next == 0) next = 1;
		Designs.Tint value = all[next];
		button(Designs.pretty(current), 238, row, 80, () -> set.accept(value));
	}

	private void button(String label, int x, int row, int w, Runnable action) {
		addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
			action.run();
			VisualPlus.config.save();
			clearAndInit();
		}).dimensions(left() + x, top() + 20 + row * ROW, w, 20).build());
	}

	// No blur or dimming, so sky and ear changes stay visible behind the menu.
	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		context.fill(left() - 6, top(), left() + PANEL + 2, top() + 224, 0xC0101018);
		context.fill(left() - 6, top(), left() + PANEL + 2, top() + 2, 0xFF000000 | Designs.hsb(Designs.time(6), 0.7f, 1f));
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		var c = VisualPlus.config;
		context.drawCenteredTextWithShadow(textRenderer, "VisualPlus", width / 2, top() + 7, 0xFFFFFFFF);
		for (int i = 0; i < LABELS.length; i++) {
			context.drawTextWithShadow(textRenderer, LABELS[i], left(), top() + 26 + i * ROW, 0xFFE0E0E0);
		}

		// Previews: sky swatch, crosshair and ears.
		if (c.sky != Designs.Sky.VANILLA) {
			context.fillGradient(left() + 238, top() + 20, left() + 372, top() + 40,
					0xFF000000 | c.sky.top(), 0xFF000000 | c.sky.horizon());
		}
		int y = top() + 182;
		CrosshairHud.draw(context, c.crosshair.rows, left() + 130, y, 2, 0xFF000000 | c.crosshairTint.rgb(0xFFFFFF));
		if (c.ears != Designs.Ears.OFF) {
			int cx = left() + 260, s = 2;
			context.fill(cx - 8, y - 1, cx + 8, y + 15, 0xFFB98A68);
			String[] rows = c.ears.rows;
			for (int r = 0; r < rows.length; r++) {
				for (int col = 0; col < rows[r].length(); col++) {
					char p = rows[r].charAt(col);
					if (p == '.') continue;
					int color = 0xFF000000 | (p == 'B' ? c.ears.inner : c.earTint.rgb(c.ears.main));
					int x = (int) ((c.ears.x + col) * s);
					int py = y - 1 + (int) ((c.ears.bottom + 8 - rows.length + r) * s);
					context.fill(cx + x, py, cx + x + s, py + s, color);
					context.fill(cx - x - s, py, cx - x, py + s, color);
				}
			}
		}
	}

	@Override
	public void close() {
		VisualPlus.config.save();
		super.close();
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
