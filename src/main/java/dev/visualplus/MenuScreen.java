package dev.visualplus;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

/** Sidebar, list of designs with switches, and a settings window with sliders and colour pickers. */
public class MenuScreen extends Screen {
	private static final int W = 480, H = 290, ROW = 32;
	private static final int WHITE = 0xFFFFFFFF, GREY = 0xFF9AA6CF, LINE = 0x22FFFFFF;

	private interface Setting {}
	private record Slider(String name, String desc, float min, float max, float step, Supplier<Float> get, Consumer<Float> set) implements Setting {}
	private record Check(String name, String desc, BooleanSupplier get, Runnable flip) implements Setting {}
	private record Colour(String name, String desc, Col col) implements Setting {}
	private record Pixels(String name, String desc, String[] rows, String cycle) implements Setting {}
	private record Category(String name, String[] icon, Designs.Described[] designs, Supplier<Enum<?>> current,
			Consumer<Object> select, List<Setting> settings) {}
	private record Hit(int x, int y, int w, int h, Runnable click, BiConsumer<Integer, Integer> drag) {}

	private final List<Hit> hits = new ArrayList<>();
	private final Map<String, Float> animation = new HashMap<>();
	private final List<Category> categories = new ArrayList<>();
	private Hit dragging;
	private int selected, mx, my, clipTop, clipBottom = H;
	private float scroll, settingsScroll, scale = 1, originX, originY, hue;
	private boolean settingsOpen, themeTab;
	private Col picking;
	private String search = "", hex = "", focus = "";

	public MenuScreen() {
		super(Text.literal("VisualPlus"));
		buildCategories();
	}

	private static Slider slider(String name, String desc, float min, float max, float step, Supplier<Float> get, Consumer<Float> set) {
		return new Slider(name, desc, min, max, step, get, set);
	}

	private void buildCategories() {
		var cfg = VisualPlus.config;
		var sky = cfg.sky;
		categories.add(new Category("Sky", new String[] {".........", "...##....", "..####.#.", ".########", "#########", "#########", ".#######."},
				Designs.Sky.values(), () -> sky.design, v -> sky.design = (Designs.Sky) v, List.of(
				slider("Clouds", "How cloudy the sky is", 0, 2, 0.05f, () -> sky.clouds, v -> sky.clouds = v),
				slider("Cloud speed", "How fast clouds drift", 0, 5, 0.1f, () -> sky.cloudSpeed, v -> sky.cloudSpeed = v),
				slider("Stars", "Brightness of stars and Milky Way", 0, 1.5f, 0.05f, () -> sky.stars, v -> sky.stars = v),
				slider("Brightness", "Darker or lighter sky", 0.3f, 1.5f, 0.05f, () -> sky.brightness, v -> sky.brightness = v),
				new Check("Sun and moon", "Draw the sun or moon", () -> sky.sun, () -> sky.sun = !sky.sun),
				new Check("Match fog", "Blend distant terrain into the sky", () -> sky.matchFog, () -> sky.matchFog = !sky.matchFog),
				new Colour("Top colour", "Used by the Custom sky", sky.top),
				new Colour("Horizon colour", "Used by the Custom sky", sky.horizon))));

		var cross = cfg.crosshair;
		categories.add(new Category("Crosshair", new String[] {"....#....", "....#....", "....#....", ".........", "###.#.###", ".........", "....#....", "....#....", "....#...."},
				Designs.Crosshair.values(), () -> cross.design, v -> cross.design = (Designs.Crosshair) v, List.of(
				new Colour("Colour", "Main crosshair colour", cross.color),
				slider("Size", "Pixel size", 1, 4, 1, () -> cross.size, v -> cross.size = v),
				slider("Opacity", "Transparency", 0.1f, 1, 0.05f, () -> cross.opacity, v -> cross.opacity = v),
				new Check("Outline", "Border around the crosshair", () -> cross.outline, () -> cross.outline = !cross.outline),
				new Colour("Outline colour", "Border colour", cross.outlineColor),
				new Check("Target highlight", "Change colour when aiming at a mob", () -> cross.highlight, () -> cross.highlight = !cross.highlight),
				new Colour("Target colour", "Colour while aiming at a mob", cross.targetColor),
				new Check("Cooldown bar", "Attack indicator under the crosshair", () -> cross.cooldown, () -> cross.cooldown = !cross.cooldown),
				new Pixels("Draw your own", "Used by the Custom design", cross.custom, ".#"))));

		var circle = cfg.circle;
		categories.add(new Category("Jump circles", new String[] {"..#####..", ".#.....#.", "#.......#", "#.......#", "#.......#", ".#.....#.", "..#####.."},
				Designs.Circle.values(), () -> circle.design, v -> circle.design = (Designs.Circle) v, List.of(
				new Colour("Colour one", "Start of the gradient", circle.color),
				new Colour("Colour two", "End of the gradient", circle.color2),
				slider("Size", "Radius in blocks", 0.6f, 4, 0.1f, () -> circle.size, v -> circle.size = v),
				slider("Duration", "Seconds on screen", 0.3f, 3, 0.1f, () -> circle.seconds, v -> circle.seconds = v),
				slider("Thickness", "Line width", 0.03f, 0.4f, 0.01f, () -> circle.thickness, v -> circle.thickness = v),
				slider("Spin", "Rotation speed", 0, 3, 0.1f, () -> circle.spin, v -> circle.spin = v),
				new Check("Glow", "Soft edges", () -> circle.glow, () -> circle.glow = !circle.glow),
				new Check("On landing", "Also show a circle when you land", () -> circle.landing, () -> circle.landing = !circle.landing))));

		categories.add(particles("Walk particles", new String[] {"..###....", "..###....", "..###....", "..####...", "..######.", "..#######", "..##...##"},
				cfg.walk, "Only sprinting", "Show only while sprinting", 6));
		categories.add(particles("Hit particles", new String[] {"......###", ".....###.", "....###..", "#..###...", ".####....", "..##.....", ".#..#....", "#........"},
				cfg.hit, "Only critical hits", "Show only on a critical hit", 40));

		var ears = cfg.ears;
		categories.add(new Category("Ears", new String[] {"#.......#", "##.....##", "###...###", "#########", "#########", ".#######."},
				Designs.Ears.values(), () -> ears.design, v -> ears.design = (Designs.Ears) v, List.of(
				slider("Size", "Scale of the ears", 0.5f, 2, 0.05f, () -> ears.size, v -> ears.size = v),
				slider("Height", "Move up or down", -4, 4, 0.25f, () -> ears.height, v -> ears.height = v),
				slider("Spacing", "Distance between the ears", -3, 4, 0.25f, () -> ears.spacing, v -> ears.spacing = v),
				new Check("Shading", "Darker edges for more depth", () -> ears.shading, () -> ears.shading = !ears.shading),
				new Check("Wiggle", "Flick the ears now and then", () -> ears.wiggle, () -> ears.wiggle = !ears.wiggle),
				new Check("Own colours", "Use the two colours below", () -> ears.ownColors, () -> ears.ownColors = !ears.ownColors),
				new Colour("Main colour", "Outside of the ear", ears.main),
				new Colour("Inner colour", "Inside of the ear", ears.inner),
				new Pixels("Draw your own", "Left ear: click for main, inner, empty", ears.custom, ".AB"))));
	}

	private Category particles(String name, String[] icon, Config.Particles p, String only, String onlyDesc, int max) {
		return new Category(name, icon, Designs.Particle.values(), () -> p.design, v -> p.design = (Designs.Particle) v, List.of(
				new Colour("Colour one", "For Color dust and Gradient dust", p.color),
				new Colour("Colour two", "For Gradient dust", p.color2),
				slider("Amount", "Particles each time", 1, max, 1, () -> p.amount, v -> p.amount = v),
				slider("Spread", "How wide they appear", 0, 1.5f, 0.05f, () -> p.spread, v -> p.spread = v),
				slider("Speed", "How fast they move", 0, 3, 0.1f, () -> p.speed, v -> p.speed = v),
				slider("Dust size", "Size of dust particles", 0.3f, 3, 0.1f, () -> p.dust, v -> p.dust = v),
				new Check(only, onlyDesc, () -> p.only, () -> p.only = !p.only)));
	}

	// ---------------------------------------------------------------- drawing

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		context.fill(0, 0, width, height, 0x30000000);
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		var window = client.getWindow();
		int guiScale = window.getScaleFactor();
		Ui.px = Math.max(1, (int) Math.min(window.getFramebufferWidth() * 0.95f / W, window.getFramebufferHeight() * 0.95f / H));
		scale = (float) Ui.px / guiScale;
		originX = (width - W * scale) / 2;
		originY = (height - H * scale) / 2;
		mx = (int) ((mouseX - originX) / scale);
		my = (int) ((mouseY - originY) / scale);
		hits.clear();

		c.getMatrices().pushMatrix();
		c.getMatrices().translate(originX, originY);
		c.getMatrices().scale(scale, scale);

		var theme = VisualPlus.config.theme;
		int panel = theme.panel.get(), accent = 0xFF000000 | theme.accent.get();
		int alpha = (int) (theme.opacity * 255) << 24;
		Ui.gradient(c, 0, 0, W, H, 12, alpha | panel, alpha | Col.mix(panel, theme.accent.get(), 0.28f));
		Ui.outline(c, 0, 0, W, H, 12, 0x40FFFFFF);

		sidebar(c, accent);
		topBar(c, accent);
		if (themeTab) themePage(c, accent);
		else list(c, accent);
		if (settingsOpen) settingsWindow(c, accent);

		c.getMatrices().popMatrix();
		if (dragging != null) dragging.drag().accept(mx, my);
	}

	private void sidebar(DrawContext c, int accent) {
		Ui.art(c, new String[] {"#...#...#", "##.###.##", "#########", "#########", ".#######."}, 12, 14, 2, accent);
		Ui.text(c, "VisualPlus", 34, 12, WHITE, Ui.TITLE);

		Ui.rect(c, 10, 34, 102, 18, 5, 0x22FFFFFF);
		if (focus.equals("search")) Ui.outline(c, 10, 34, 102, 18, 5, accent);
		Ui.text(c, search.isEmpty() ? "Search designs  /" : Ui.fit(search, 90, Ui.REGULAR), 17, 38, search.isEmpty() ? GREY : WHITE, Ui.REGULAR);
		hit(10, 34, 102, 18, () -> focus = "search");

		for (int i = 0; i < categories.size(); i++) {
			var category = categories.get(i);
			int y = 62 + i * 25, index = i;
			boolean active = i == selected && !themeTab;
			if (active) Ui.rect(c, 10, y, 102, 21, 6, accent);
			else if (hover(10, y, 102, 21)) Ui.rect(c, 10, y, 102, 21, 6, 0x18FFFFFF);
			Ui.art(c, category.icon(), 17, y + 6, 1, active ? WHITE : GREY);
			Ui.text(c, category.name(), 31, y + 6, active ? WHITE : 0xFFCBD3F0, Ui.BOLD);
			String count = String.valueOf(category.designs().length - 1);
			Ui.text(c, count, 105 - Ui.width(count, Ui.REGULAR), y + 6, active ? WHITE : GREY, Ui.REGULAR);
			hit(10, y, 102, 21, () -> {
				selected = index;
				themeTab = false;
				scroll = 0;
			});
		}

		Ui.rect(c, 10, H - 40, 102, 30, 7, 0x18FFFFFF);
		Ui.text(c, Ui.fit(client.getSession().getUsername(), 90, Ui.BOLD), 17, H - 36, WHITE, Ui.BOLD);
		Ui.text(c, "VisualPlus 2.0", 17, H - 24, GREY, Ui.REGULAR);
		c.fill(120, 10, 121, H - 10, LINE);
	}

	private void topBar(DrawContext c, int accent) {
		Ui.rect(c, 222, 8, 132, 20, 7, 0x40000000);
		tab(c, "Visuals", 224, !themeTab, accent, () -> themeTab = false);
		tab(c, "Theme", 289, themeTab, accent, () -> themeTab = true);
		Ui.rect(c, W - 30, 8, 20, 20, 6, hover(W - 30, 8, 20, 20) ? 0x40FFFFFF : 0x20FFFFFF);
		Ui.text(c, "×", W - 23, 12, WHITE, Ui.BOLD);
		hit(W - 30, 8, 20, 20, this::close);
	}

	private void tab(DrawContext c, String name, int x, boolean active, int accent, Runnable action) {
		if (active) Ui.rect(c, x, 10, 63, 16, 5, accent);
		Ui.text(c, name, x + (63 - Ui.width(name, Ui.BOLD)) / 2, 13, WHITE, Ui.BOLD);
		hit(x, 10, 63, 16, action);
	}

	private void list(DrawContext c, int accent) {
		var category = categories.get(selected);
		Enum<?> current = category.current().get();
		Ui.text(c, category.name(), 130, 34, WHITE, Ui.TITLE);
		String status = (category.designs().length - 1) + " designs  ·  " + (current.ordinal() == 0 ? "off" : Designs.pretty(current) + " active");
		Ui.text(c, status, 130, 52, GREY, Ui.REGULAR);

		Ui.rect(c, W - 76, 38, 66, 20, 6, hover(W - 76, 38, 66, 20) ? accent : 0x28FFFFFF);
		Ui.text(c, "Settings", W - 43 - Ui.width("Settings", Ui.BOLD) / 2, 43, WHITE, Ui.BOLD);
		hit(W - 76, 38, 66, 20, this::openSettings);

		List<Designs.Described> shown = new ArrayList<>();
		for (int i = 1; i < category.designs().length; i++) {
			var design = category.designs()[i];
			if (Designs.pretty((Enum<?>) design).toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))) shown.add(design);
		}
		int top = 68, bottom = H - 10;
		scroll = Math.clamp(scroll, 0, Math.max(0, shown.size() * ROW - (bottom - top)));

		c.enableScissor(128, top, W - 8, bottom);
		clipTop = top;
		clipBottom = bottom;
		int y = top - (int) scroll;
		for (var design : shown) {
			if (y + ROW > top && y < bottom) row(c, category, design, current, y, accent);
			y += ROW;
		}
		c.disableScissor();
		clipTop = 0;
		clipBottom = H;
	}

	private void row(DrawContext c, Category category, Designs.Described design, Enum<?> current, int y, int accent) {
		boolean on = design == (Object) current;
		boolean over = hover(128, y, W - 138, 28) && my >= clipTop && my < clipBottom;
		Ui.rect(c, 128, y, W - 138, 28, 8, on ? 0x40000000 | accent & 0xFFFFFF : over ? 0x1CFFFFFF : 0x10FFFFFF);
		Ui.outline(c, 128, y, W - 138, 28, 8, on ? accent : LINE);
		thumbnail(c, design, 137, y + 5, accent);
		Ui.text(c, Designs.pretty((Enum<?>) design), 164, y + 4, WHITE, Ui.BOLD);
		Ui.text(c, Ui.fit(design.desc(), 220, Ui.REGULAR), 164, y + 16, GREY, Ui.REGULAR);
		toggle(c, category.name() + design, on, W - 62, y + 9, accent);
		c.fill(W - 33, y + 8, W - 32, y + 20, LINE);
		Ui.text(c, "›", W - 23, y + 8, WHITE, Ui.BOLD);

		Runnable flip = () -> category.select().accept(on ? category.designs()[0] : design);
		hit(128, y, W - 164, 28, flip);
		hit(W - 30, y, 20, 28, () -> {
			category.select().accept(design);
			openSettings();
		});
	}

	/** Small preview in front of every row. */
	private void thumbnail(DrawContext c, Designs.Described design, int x, int y, int accent) {
		Ui.rect(c, x, y, 19, 19, 5, 0x50000000);
		if (design instanceof Designs.Crosshair cross) {
			String[] rows = cross == Designs.Crosshair.CUSTOM ? VisualPlus.config.crosshair.custom : cross.rows;
			Ui.art(c, rows, x + (19 - rows[0].length()) / 2, y + (19 - rows.length) / 2, 1, WHITE);
		} else if (design instanceof Designs.Ears ears) {
			String[] rows = ears == Designs.Ears.CUSTOM ? VisualPlus.config.ears.custom : ears.rows;
			Ui.art(c, rows, x + (19 - rows[0].length() * 2) / 2, y + (19 - rows.length * 2) / 2, 2, 0xFF000000 | ears.main);
		} else if (design instanceof Designs.Sky sky) {
			int[] colors = switch (sky) {
				case REALISTIC, CLEAR_DAY -> new int[] {0x2C62C2, 0xC3DEF6};
				case PINK_DAWN -> new int[] {0x6F7FC4, 0xFFB7B0};
				case GOLDEN_HOUR -> new int[] {0x3D6FB8, 0xF5CF9C};
				case SUNSET -> new int[] {0x2E4A8A, 0xF58E55};
				case BLUE_HOUR -> new int[] {0x0E1A48, 0x8A5273};
				case STARRY_NIGHT -> new int[] {0x02040D, 0x111C38};
				case NORTHERN_LIGHTS -> new int[] {0x2CFF9A, 0x0E1A48};
				case OVERCAST -> new int[] {0x8793A3, 0xD5DAE0};
				case STORM -> new int[] {0x1E232E, 0x596070};
				default -> new int[] {VisualPlus.config.sky.top.get(), VisualPlus.config.sky.horizon.get()};
			};
			Ui.gradient(c, x, y, 19, 19, 5, 0xFF000000 | colors[0], 0xFF000000 | colors[1]);
		} else {
			// circles and particles: a dot with the initial of the design
			String initial = Designs.pretty((Enum<?>) design).substring(0, 1);
			Ui.text(c, initial, x + (19 - Ui.width(initial, Ui.BOLD)) / 2, y + 4, accent, Ui.BOLD);
		}
	}

	private void toggle(DrawContext c, String id, boolean on, int x, int y, int accent) {
		float target = on ? 1 : 0;
		float value = animation.getOrDefault(id, target);
		value += (target - value) * 0.3f;
		animation.put(id, value);
		Ui.rect(c, x, y, 20, 11, 6, 0xFF000000 | Col.mix(0x39436E, accent & 0xFFFFFF, value));
		Ui.rect(c, x + 2 + Math.round(value * 9), y + 2, 7, 7, 4, WHITE);
	}

	private void themePage(DrawContext c, int accent) {
		var theme = VisualPlus.config.theme;
		Ui.text(c, "Theme", 130, 34, WHITE, Ui.TITLE);
		Ui.text(c, "Colours of this menu", 130, 52, GREY, Ui.REGULAR);
		List<Setting> settings = List.of(
				new Colour("Accent colour", "Switches, tabs and highlights", theme.accent),
				new Colour("Background colour", "The menu panel", theme.panel),
				slider("Opacity", "How solid the panel is", 0.4f, 1, 0.05f, () -> theme.opacity, v -> theme.opacity = v));
		int y = 68;
		for (var setting : settings) y = setting(c, setting, 130, y, W - 142, accent);
	}

	private void openSettings() {
		settingsOpen = true;
		settingsScroll = 0;
		picking = null;
	}

	private void settingsWindow(DrawContext c, int accent) {
		var category = categories.get(selected);
		int x = 108, y = 12, w = 264, h = H - 24;
		Ui.rect(c, 0, 0, W, H, 12, 0x99000010);
		hit(0, 0, W, H, () -> settingsOpen = false);
		Ui.gradient(c, x, y, w, h, 10, 0xFA131D4E, 0xFA0C1334);
		Ui.outline(c, x, y, w, h, 10, 0x50FFFFFF);
		hit(x, y, w, h, () -> {});

		Ui.text(c, category.name(), x + 12, y + 8, WHITE, Ui.TITLE);
		Enum<?> current = category.current().get();
		Ui.text(c, current.ordinal() == 0 ? "Off" : Designs.pretty(current), x + 12, y + 26, GREY, Ui.REGULAR);
		Ui.text(c, "×", x + w - 18, y + 12, WHITE, Ui.BOLD);
		hit(x + w - 24, y + 6, 20, 22, () -> settingsOpen = false);
		c.fill(x + 10, y + 40, x + w - 10, y + 41, LINE);

		int top = y + 44, bottom = y + h - 6;
		c.enableScissor(x, top, x + w, bottom);
		clipTop = top;
		clipBottom = bottom;
		int cursor = top - (int) settingsScroll;
		for (var setting : category.settings()) cursor = setting(c, setting, x + 12, cursor, w - 24, accent);
		c.disableScissor();
		clipTop = 0;
		clipBottom = H;
		int total = cursor + (int) settingsScroll - top;
		settingsScroll = Math.clamp(settingsScroll, 0, Math.max(0, total - (bottom - top)));
	}

	/** Draws one setting and returns the y of the next one. */
	private int setting(DrawContext c, Setting setting, int x, int y, int w, int accent) {
		if (setting instanceof Slider s) {
			label(c, s.name(), s.desc(), x, y);
			float value = s.get().get();
			int bx = x + w - 98, bw = 58;
			float t = Math.clamp((value - s.min()) / (s.max() - s.min()), 0f, 1f);
			Ui.rect(c, bx, y + 11, bw, 3, 1, 0x40FFFFFF);
			Ui.rect(c, bx, y + 11, Math.max(1, (int) (bw * t)), 3, 1, accent);
			Ui.rect(c, bx + (int) (bw * t) - 4, y + 8, 9, 9, 5, WHITE);
			String shown = s.step() >= 1 ? String.valueOf(Math.round(value)) : String.format(Locale.ROOT, "%.2f", value);
			Ui.outline(c, x + w - 32, y + 5, 32, 15, 4, LINE);
			Ui.text(c, shown, x + w - 16 - Ui.width(shown, Ui.BOLD) / 2, y + 8, WHITE, Ui.BOLD);
			drag(bx - 4, y + 5, bw + 8, 15, (px, py) -> {
				float raw = s.min() + Math.clamp((px - bx) / (float) bw, 0f, 1f) * (s.max() - s.min());
				s.set().accept(Math.round(raw / s.step()) * s.step());
			});
			return y + 30;
		}
		if (setting instanceof Check check) {
			label(c, check.name(), check.desc(), x, y);
			toggle(c, check.name(), check.get().getAsBoolean(), x + w - 20, y + 7, accent);
			hit(x, y, w, 26, check.flip());
			return y + 30;
		}
		if (setting instanceof Colour colour) {
			label(c, colour.name(), colour.desc(), x, y);
			Ui.rect(c, x + w - 32, y + 5, 32, 15, 5, 0xFF000000 | colour.col().get());
			Ui.outline(c, x + w - 32, y + 5, 32, 15, 5, 0x80FFFFFF);
			hit(x, y, w, 26, () -> {
				picking = picking == colour.col() ? null : colour.col();
				if (picking != null) {
					hue = Color.RGBtoHSB(picking.rgb >> 16 & 255, picking.rgb >> 8 & 255, picking.rgb & 255, null)[0];
					hex = String.format("%06X", picking.rgb);
				}
			});
			y += 30;
			return picking == colour.col() ? picker(c, colour.col(), x, y, w, accent) : y;
		}
		Pixels pixels = (Pixels) setting;
		label(c, pixels.name(), pixels.desc(), x, y);
		String[] rows = pixels.rows();
		int cell = 10, gx = x + (w - rows[0].length() * cell) / 2, gy = y + 26;
		for (int r = 0; r < rows.length; r++) {
			for (int i = 0; i < rows[r].length(); i++) {
				char p = rows[r].charAt(i);
				int color = p == '.' ? 0x28FFFFFF : p == 'B' ? 0xFF000000 | VisualPlus.config.ears.inner.get() : accent;
				c.fill(gx + i * cell, gy + r * cell, gx + i * cell + cell - 1, gy + r * cell + cell - 1, color);
				int row = r, column = i;
				hit(gx + i * cell, gy + r * cell, cell, cell, () -> {
					char[] line = rows[row].toCharArray();
					line[column] = pixels.cycle().charAt((pixels.cycle().indexOf(line[column]) + 1) % pixels.cycle().length());
					rows[row] = new String(line);
				});
			}
		}
		return gy + rows.length * cell + 8;
	}

	private void label(DrawContext c, String name, String desc, int x, int y) {
		Ui.text(c, name, x, y + 3, WHITE, Ui.BOLD);
		Ui.text(c, Ui.fit(desc, 132, Ui.REGULAR), x, y + 15, GREY, Ui.REGULAR);
		c.fill(x, y + 28, x + (themeTab && !settingsOpen ? W - 142 : 240), y + 29, 0x14FFFFFF);
	}

	/** Saturation/brightness square, hue bar, hex field, presets and rainbow switch. */
	private int picker(DrawContext c, Col col, int x, int y, int w, int accent) {
		float[] hsb = Color.RGBtoHSB(col.rgb >> 16 & 255, col.rgb >> 8 & 255, col.rgb & 255, null);
		int sw = 120, sh = 66;
		for (int i = 0; i < sw; i++) {
			c.fillGradient(x + i, y, x + i + 1, y + sh, 0xFF000000 | Col.hsb(hue, i / (float) (sw - 1), 1), 0xFF000000);
			c.fill(x + i, y + sh + 5, x + i + 1, y + sh + 13, 0xFF000000 | Col.hsb(i / (float) sw, 1, 1));
		}
		int px = x + (int) (hsb[1] * (sw - 1)), py = y + (int) ((1 - hsb[2]) * (sh - 1));
		Ui.outline(c, px - 3, py - 3, 7, 7, 4, WHITE);
		c.fill(x + (int) (hue * (sw - 1)), y + sh + 3, x + (int) (hue * (sw - 1)) + 2, y + sh + 15, WHITE);
		drag(x, y, sw, sh, (mouseX, mouseY) -> pick(col, hue,
				Math.clamp((mouseX - x) / (float) (sw - 1), 0f, 1f), 1 - Math.clamp((mouseY - y) / (float) (sh - 1), 0f, 1f)));
		drag(x, y + sh + 3, sw, 12, (mouseX, mouseY) -> {
			hue = Math.clamp((mouseX - x) / (float) sw, 0f, 0.999f);
			pick(col, hue, Math.max(0.6f, hsb[1]), Math.max(0.6f, hsb[2]));
		});

		int rx = x + sw + 10;
		Ui.rect(c, rx, y, w - sw - 10, 16, 5, 0x22FFFFFF);
		if (focus.equals("hex")) Ui.outline(c, rx, y, w - sw - 10, 16, 5, accent);
		Ui.text(c, "# " + hex, rx + 8, y + 4, WHITE, Ui.BOLD);
		hit(rx, y, w - sw - 10, 16, () -> {
			focus = "hex";
			hex = "";
		});

		int[] presets = {0xFFFFFF, 0x9AA0A8, 0x141418, 0xFF3040, 0xFF8A20, 0xFFE040, 0x40E060, 0x30E8E8, 0x2F5BFF, 0xA050FF, 0xFF70C0, 0x8B5A2B};
		for (int i = 0; i < presets.length; i++) {
			int cx = rx + (i % 6) * 18, cy = y + 22 + (i / 6) * 17, preset = presets[i];
			Ui.rect(c, cx, cy, 14, 13, 4, 0xFF000000 | preset);
			hit(cx, cy, 14, 13, () -> {
				col.rgb = preset;
				col.rainbow = false;
				hue = Color.RGBtoHSB(preset >> 16 & 255, preset >> 8 & 255, preset & 255, null)[0];
				hex = String.format("%06X", preset);
			});
		}
		Ui.text(c, "Rainbow", rx, y + 61, GREY, Ui.REGULAR);
		toggle(c, "rainbow", col.rainbow, x + w - 20, y + 60, accent);
		hit(rx, y + 57, w - sw - 10, 17, () -> col.rainbow = !col.rainbow);
		return y + sh + 22;
	}

	private void pick(Col col, float h, float s, float b) {
		col.rgb = Col.hsb(h, s, b);
		col.rainbow = false;
		hex = String.format("%06X", col.rgb);
	}

	// ---------------------------------------------------------------- input

	private boolean hover(int x, int y, int w, int h) {
		return !settingsOpen && mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private void hit(int x, int y, int w, int h, Runnable click) {
		add(x, y, w, h, click, null);
	}

	private void drag(int x, int y, int w, int h, BiConsumer<Integer, Integer> drag) {
		add(x, y, w, h, () -> {}, drag);
	}

	/** Registers a clickable area, cut off at the edges of the scroll view. */
	private void add(int x, int y, int w, int h, Runnable click, BiConsumer<Integer, Integer> drag) {
		int top = Math.max(y, clipTop), bottom = Math.min(y + h, clipBottom);
		if (bottom > top) hits.add(new Hit(x, top, w, bottom - top, click, drag));
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() != 0) return false;
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (mx >= h.x() && mx < h.x() + h.w() && my >= h.y() && my < h.y() + h.h()) {
				focus = "";
				h.click().run();
				if (h.drag() != null) {
					dragging = h;
					h.drag().accept(mx, my);
				}
				break;
			}
		}
		return true;
	}

	@Override
	public boolean mouseReleased(Click click) {
		dragging = null;
		VisualPlus.config.save();
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
		if (settingsOpen) settingsScroll -= (float) vertical * 20;
		else scroll -= (float) vertical * 20;
		return true;
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		if (input.isEscape()) {
			if (!focus.isEmpty()) focus = "";
			else if (settingsOpen) settingsOpen = false;
			else close();
			return true;
		}
		if (input.getKeycode() == 259) { // backspace
			if (focus.equals("search") && !search.isEmpty()) search = search.substring(0, search.length() - 1);
			if (focus.equals("hex") && !hex.isEmpty()) hex = hex.substring(0, hex.length() - 1);
			return true;
		}
		return super.keyPressed(input);
	}

	@Override
	public boolean charTyped(CharInput input) {
		if (!input.isValidChar()) return false;
		String typed = input.asString();
		if (focus.isEmpty() && typed.equals("/")) {
			focus = "search";
		} else if (focus.equals("search") && search.length() < 20) {
			search += typed;
			scroll = 0;
		} else if (focus.equals("hex") && hex.length() < 6 && typed.matches("[0-9a-fA-F]")) {
			hex += typed.toUpperCase(Locale.ROOT);
			if (hex.length() == 6 && picking != null) {
				picking.rgb = Integer.parseInt(hex, 16);
				picking.rainbow = false;
				hue = Color.RGBtoHSB(picking.rgb >> 16 & 255, picking.rgb >> 8 & 255, picking.rgb & 255, null)[0];
			}
		}
		return true;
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
