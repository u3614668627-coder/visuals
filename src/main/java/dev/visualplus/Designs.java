package dev.visualplus;

import java.awt.Color;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

/** Every design of the mod. Add a line to an enum to get a new design in the menu. */
public final class Designs {
	private Designs() {}

	static float time(float seconds) {
		return (System.currentTimeMillis() % (long) (seconds * 1000)) / (seconds * 1000);
	}

	static int hsb(float hue, float sat, float bright) {
		return Color.HSBtoRGB(hue, sat, bright) & 0xFFFFFF;
	}

	public static String pretty(Enum<?> e) {
		String s = e.name().replace('_', ' ').toLowerCase(java.util.Locale.ROOT);
		return Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

	public enum Tint {
		AUTO(-1), WHITE(0xFFFFFF), BLACK(0x1A1A1A), RED(0xFF3040), ORANGE(0xFF8A20), YELLOW(0xFFE040),
		GREEN(0x40E060), AQUA(0x30E8E8), BLUE(0x3878FF), PURPLE(0xA050FF), PINK(0xFF70C0), BROWN(0x8B5A2B), RAINBOW(-2);

		private final int value;
		Tint(int value) { this.value = value; }

		/** RGB for this colour; AUTO gives the fallback. */
		public int rgb(int fallback) {
			if (this == RAINBOW) return hsb(time(4), 0.8f, 1f);
			return this == AUTO ? fallback : value;
		}
	}

	public enum Sky {
		VANILLA(0, 0, -1), SUNSET(0x5B3A8C, 0xFF8A4C, 0.15f), COTTON_CANDY(0x8FD0FF, 0xFFB8DE, 0),
		BLOOD_MOON(0x2A0004, 0x8A1010, 0.6f), OCEAN(0x0A4D8C, 0x5FD7E8, 0), GALAXY(0x0B0420, 0x3B1466, 1),
		MIDNIGHT(0x000005, 0x0A0F2A, 1), VAPORWAVE(0x2B1055, 0xFF4FD8, 0.5f), TOXIC(0x0D2B0D, 0x6CD94A, 0.2f),
		AURORA(0, 0, 0.8f), RAINBOW(0, 0, 0);

		private final int top, horizon;
		public final float stars;
		Sky(int top, int horizon, float stars) { this.top = top; this.horizon = horizon; this.stars = stars; }

		public int top() {
			if (this == AURORA) return hsb(0.38f + 0.3f * wave(14), 0.85f, 0.35f);
			if (this == RAINBOW) return hsb(time(20), 0.65f, 0.9f);
			return top;
		}

		public int horizon() {
			if (this == AURORA) return hsb(0.72f - 0.3f * wave(19), 0.7f, 0.45f);
			if (this == RAINBOW) return hsb(time(20) + 0.15f, 0.45f, 1f);
			return horizon;
		}

		private static float wave(float seconds) {
			return (float) Math.sin(time(seconds) * Math.PI * 2) * 0.5f + 0.5f;
		}
	}

	public enum Crosshair {
		VANILLA,
		DOT("###", "###", "###"),
		PLUS("...#...", "...#...", "...#...", "#######", "...#...", "...#...", "...#..."),
		GAP("....#....", "....#....", "....#....", ".........", "###.#.###", ".........", "....#....", "....#....", "....#...."),
		X("#.....#", ".#...#.", "..#.#..", "...#...", "..#.#..", ".#...#.", "#.....#"),
		CIRCLE("..#####..", ".#.....#.", "#.......#", "#.......#", "#...#...#", "#.......#", "#.......#", ".#.....#.", "..#####.."),
		SQUARE("#######", "#.....#", "#.....#", "#..#..#", "#.....#", "#.....#", "#######"),
		BRACKETS("###...###", "#.......#", "#.......#", ".........", "....#....", ".........", "#.......#", "#.......#", "###...###"),
		DIAMOND("....#....", "...#.#...", "..#...#..", ".#.....#.", "#...#...#", ".#.....#.", "..#...#..", "...#.#...", "....#...."),
		CHEVRON(".........", ".........", ".........", ".........", "....#....", "...#.#...", "..#...#..", ".#.....#.", "........."),
		T_SHAPE(".......", ".......", ".......", "###.###", "...#...", "...#...", "...#..."),
		HEART(".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."),
		STAR("....#....", "....#....", "...###...", "#########", "..#####..", "...###...", "..##.##..", ".#.....#."),
		SMILEY(".##...##.", ".##...##.", ".........", "#.......#", ".#.....#.", "..#####..");

		public final String[] rows;
		Crosshair(String... rows) { this.rows = rows; }
	}

	public enum Circle { OFF, RING, DOUBLE_RING, DISC, GLOW, DASHED, HEXAGON, SQUARE, STAR, SPIRAL }

	public enum Particle {
		OFF(null), HEARTS(ParticleTypes.HEART), FLAMES(ParticleTypes.FLAME), SOUL_FLAMES(ParticleTypes.SOUL_FIRE_FLAME),
		END_ROD(ParticleTypes.END_ROD), CHERRY(ParticleTypes.CHERRY_LEAVES), NOTES(ParticleTypes.NOTE),
		SNOW(ParticleTypes.SNOWFLAKE), ELECTRIC(ParticleTypes.ELECTRIC_SPARK), TOTEM(ParticleTypes.TOTEM_OF_UNDYING),
		GLOW(ParticleTypes.GLOW), CRIT(ParticleTypes.CRIT), MAGIC(ParticleTypes.ENCHANTED_HIT),
		EMERALD(ParticleTypes.HAPPY_VILLAGER), WITCH(ParticleTypes.WITCH), CLOUD(ParticleTypes.CLOUD), COLOR_DUST(null);

		public final ParticleEffect effect;
		Particle(ParticleEffect effect) { this.effect = effect; }
	}

	/** Left ear as pixel art (A = main colour, B = inner colour); the right ear is mirrored. */
	public enum Ears {
		OFF(0, 0, 0, 0),
		CAT(0x3A3A3A, 0xF2A0B5, -4, -8, "A...", "AA..", "ABA.", "ABBA"),
		BUNNY(0xEEEEEE, 0xF2A0B5, -3.5f, -8, ".A.", "ABA", "ABA", "ABA", "ABA", "ABA", "AAA"),
		FOX(0xE07B28, 0xF5E6D3, -4.5f, -8, "A....", "AA...", "AAA..", "ABBA.", "ABBBA"),
		BEAR(0x7A4A24, 0xC49A6C, -5, -7, ".AA.", "ABBA", "ABBA", ".AA."),
		PANDA(0x1C1C1C, 0x4A4A4A, -5, -7, ".AA.", "ABBA", "ABBA", ".AA."),
		MOUSE(0x8A8A8A, 0xF2A0B5, -7.5f, -6, ".AAAA.", "ABBBBA", "ABBBBA", "ABBBBA", "ABBBBA", ".AAAA."),
		DOG(0x8B5A2B, 0x5E3A1A, -6, -2, ".AA", "AAA", "AB.", "AB.", "AB.", "AA."),
		ELF(0xD9A579, 0xB97F5A, -8, -2, "AA....", ".AABB.", "..AAAA"),
		DEVIL_HORNS(0xC0141E, 0x70060C, -4, -8, "A..", "A..", "AA.", ".AA"),
		ANTLERS(0x8A6A45, 0x8A6A45, -6, -8, "A...A", "AA.A.", ".AA..", "..A..", "..A..");

		public final int main, inner;
		public final float x, bottom;
		public final String[] rows;
		Ears(int main, int inner, float x, float bottom, String... rows) {
			this.main = main; this.inner = inner; this.x = x; this.bottom = bottom; this.rows = rows;
		}
	}
}
