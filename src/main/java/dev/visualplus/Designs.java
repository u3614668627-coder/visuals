package dev.visualplus;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

/** All designs. Add a line to an enum and it shows up in the menu. */
public final class Designs {
	private Designs() {}

	public static String pretty(Enum<?> e) {
		String s = e.name().replace('_', ' ').toLowerCase(java.util.Locale.ROOT);
		return Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

	public interface Described { String desc(); }

	/** elevation: sun height (-1..1). NaN follows the in-game time. */
	public enum Sky implements Described {
		VANILLA("The normal Minecraft sky", 0, 0, 0),
		REALISTIC("Follows the in-game time: sun, clouds, stars", Float.NaN, 0.45f, 1),
		CLEAR_DAY("Deep blue with a few white clouds", 0.85f, 0.3f, 0),
		PINK_DAWN("Soft pink and lilac sunrise", 0.08f, 0.45f, 0.1f),
		GOLDEN_HOUR("Warm low sun", 0.2f, 0.45f, 0),
		SUNSET("Orange horizon fading into violet", 0.03f, 0.5f, 0.1f),
		BLUE_HOUR("Twilight just after sunset", -0.09f, 0.3f, 0.5f),
		STARRY_NIGHT("Clear night with the Milky Way", -0.7f, 0.08f, 1),
		NORTHERN_LIGHTS("Night with moving aurora", -0.6f, 0.15f, 0.9f),
		OVERCAST("Grey cloud cover", 0.6f, 0.95f, 0),
		STORM("Dark, heavy clouds", 0.15f, 1f, 0),
		CUSTOM("Pick your own colours in the settings", 0.7f, 0.35f, 0);

		private final String desc;
		public final float elevation, clouds, stars;
		Sky(String desc, float elevation, float clouds, float stars) {
			this.desc = desc; this.elevation = elevation; this.clouds = clouds; this.stars = stars;
		}
		public String desc() { return desc; }
	}

	public enum Crosshair implements Described {
		VANILLA("The normal crosshair"),
		DOT("A small dot", "###", "###", "###"),
		PLUS("Classic plus", "....#....", "....#....", "....#....", "....#....", "#########", "....#....", "....#....", "....#....", "....#...."),
		GAP("Plus with an open centre", ".....#.....", ".....#.....", ".....#.....", "...........", "...........", "###..#..###", "...........", "...........", ".....#.....", ".....#.....", ".....#....."),
		CROSS("Diagonal X", "#.......#", ".#.....#.", "..#...#..", "...#.#...", "....#....", "...#.#...", "..#...#..", ".#.....#.", "#.......#"),
		CIRCLE("Ring with a dot", "...#####...", "..#.....#..", ".#.......#.", "#.........#", "#.........#", "#....#....#", "#.........#", "#.........#", ".#.......#.", "..#.....#..", "...#####..."),
		SQUARE("Box with a dot", "#########", "#.......#", "#.......#", "#.......#", "#...#...#", "#.......#", "#.......#", "#.......#", "#########"),
		BRACKETS("Four corners", "###.....###", "#.........#", "#.........#", "...........", "...........", ".....#.....", "...........", "...........", "#.........#", "#.........#", "###.....###"),
		DIAMOND("Diamond outline", "....#....", "...#.#...", "..#...#..", ".#.....#.", "#...#...#", ".#.....#.", "..#...#..", "...#.#...", "....#...."),
		CHEVRON("Arrow pointing up", ".........", ".........", ".........", ".........", "....#....", "...#.#...", "..#...#..", ".#.....#.", "#.......#"),
		T_SHAPE("No top line", ".........", ".........", ".........", ".........", "###.#.###", "....#....", "....#....", "....#....", "....#...."),
		TRIANGLE("Small triangle", "....#....", "....#....", "...#.#...", "...#.#...", "..#.#.#..", "..#...#..", ".#.....#.", ".#.....#.", "#########"),
		HEART("A heart", ".##...##.", "####.####", "#########", "#########", ".#######.", "..#####..", "...###...", "....#...."),
		STAR("Five-pointed star", ".....#.....", "....###....", "....###....", "###########", ".#########.", "...#####...", "..###.###..", "..##...##..", ".#.......#."),
		SMILEY("Happy face", ".##...##.", ".##...##.", ".........", "#.......#", "##.....##", ".##...##.", "..#####.."),
		CUSTOM("Draw your own in the settings");

		private final String desc;
		public final String[] rows;
		Crosshair(String desc, String... rows) { this.desc = desc; this.rows = rows; }
		public String desc() { return desc; }
	}

	public enum Circle implements Described {
		OFF("No jump circle"), RING("Clean ring"), DOUBLE_RING("Two rings"), RIPPLE("Three waves like water"),
		DISC("Filled pulse"), GLOW("Soft glowing disc"), DASHED("Spinning dashes"), HEXAGON("Six sides"),
		SQUARE("Four sides"), STAR("Spinning star"), HEART("Heart shape"), SUN("Ring with rays"), SPIRAL("Three spiral arms");

		private final String desc;
		Circle(String desc) { this.desc = desc; }
		public String desc() { return desc; }
	}

	public enum Particle implements Described {
		OFF(null), HEARTS(ParticleTypes.HEART), FLAMES(ParticleTypes.FLAME), SOUL_FLAMES(ParticleTypes.SOUL_FIRE_FLAME),
		END_ROD(ParticleTypes.END_ROD), CHERRY(ParticleTypes.CHERRY_LEAVES), NOTES(ParticleTypes.NOTE),
		SNOW(ParticleTypes.SNOWFLAKE), ELECTRIC(ParticleTypes.ELECTRIC_SPARK), TOTEM(ParticleTypes.TOTEM_OF_UNDYING),
		GLOW(ParticleTypes.GLOW), CRIT(ParticleTypes.CRIT), MAGIC(ParticleTypes.ENCHANTED_HIT),
		EMERALD(ParticleTypes.HAPPY_VILLAGER), WITCH(ParticleTypes.WITCH), CLOUD(ParticleTypes.CLOUD),
		SMOKE(ParticleTypes.SMOKE), PORTAL(ParticleTypes.PORTAL), SCULK(ParticleTypes.SCULK_SOUL),
		COLOR_DUST(null), GRADIENT_DUST(null);

		public final ParticleEffect effect;
		Particle(ParticleEffect effect) { this.effect = effect; }
		public String desc() {
			if (this == OFF) return "No particles";
			if (this == COLOR_DUST) return "Dust in your own colour";
			if (this == GRADIENT_DUST) return "Dust fading between your two colours";
			return Designs.pretty(this) + " particles";
		}
	}

	/** Left ear as pixel art (A = main, B = inner). x = outer edge, bottom = lower edge, in head pixels. */
	public enum Ears implements Described {
		OFF(0, 0, 0, 0),
		CAT(0x3A3A3A, 0xF2A0B5, -4, -8, "A...", "AA..", "ABA.", "ABBA"),
		BUNNY(0xEEEEEE, 0xF2A0B5, -3.5f, -8, ".A.", "ABA", "ABA", "ABA", "ABA", "ABA", "AAA"),
		FOX(0xE07B28, 0xF5E6D3, -4.5f, -8, "A....", "AA...", "AAA..", "ABBA.", "ABBBA"),
		WOLF(0x9A9AA2, 0x4A4048, -4.5f, -8, ".A..", ".AA.", "ABA.", "ABBA", "ABBA"),
		BEAR(0x7A4A24, 0xC49A6C, -5, -7, ".AA.", "ABBA", "ABBA", ".AA."),
		PANDA(0x1C1C1C, 0x4A4A4A, -5, -7, ".AA.", "ABBA", "ABBA", ".AA."),
		MOUSE(0x8A8A8A, 0xF2A0B5, -7.5f, -6, ".AAAA.", "ABBBBA", "ABBBBA", "ABBBBA", "ABBBBA", ".AAAA."),
		DOG(0x8B5A2B, 0x5E3A1A, -6, -2, ".AA", "AAA", "AB.", "AB.", "AB.", "AA."),
		ELF(0xD9A579, 0xB97F5A, -8, -2, "AA....", ".AABB.", "..AAAA"),
		AXOLOTL(0xF5A6C8, 0xD9508A, -8, -2, "BB....", ".BAA..", "...AAA", "BBBAAA", "...AAA", ".BAA..", "BB...."),
		DEVIL_HORNS(0xC0141E, 0x70060C, -4, -8, "A..", "A..", "AA.", ".AA"),
		ANTLERS(0x8A6A45, 0x8A6A45, -6, -8, "A...A", "AA.A.", ".AA..", "..A..", "..A.."),
		CUSTOM(0xA050FF, 0xFFFFFF, -5, -8);

		public final int main, inner;
		public final float x, bottom;
		public final String[] rows;
		Ears(int main, int inner, float x, float bottom, String... rows) {
			this.main = main; this.inner = inner; this.x = x; this.bottom = bottom; this.rows = rows;
		}
		public String desc() {
			if (this == OFF) return "No ears";
			if (this == CUSTOM) return "Draw your own in the settings";
			return Designs.pretty(this) + " ears on your skin";
		}
	}
}
