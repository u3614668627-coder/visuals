package dev.visualplus;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.world.World;
import java.util.Random;

/**
 * A sky dome drawn behind the world: a gradient that depends on the height of the sun,
 * sun glow, soft noise clouds, stars, the Milky Way and aurora.
 */
public final class SkyRenderer {
	private static final int AZ = 144, EL = 44, STARS = 900;
	private static final float TAU = (float) (Math.PI * 2);
	private static final int[][] colors = new int[EL + 1][AZ + 1];
	private static final float[][] stars = new float[STARS][5]; // x, y, z, size, brightness
	private static long lastUpdate;
	/** Horizon colour, also used for the fog so distant terrain blends in. */
	public static int fog = 0xBFDCF5;

	// Keyframes by sun height: height, zenith, middle, horizon, cloud.
	private static final float[] HEIGHTS = {-0.25f, -0.09f, 0.04f, 0.22f, 0.6f};
	private static final int[][] KEYS = {
			{0x02040D, 0x060C20, 0x111C38, 0x1B2236},
			{0x0E1A48, 0x2A3572, 0x8A5273, 0x46405F},
			{0x2E4A8A, 0x8874A6, 0xF58E55, 0xF6A37C},
			{0x3D6FB8, 0x80A8D6, 0xF5CF9C, 0xFFE6C6},
			{0x2C62C2, 0x6BA2E6, 0xC3DEF6, 0xFFFFFF}};

	static {
		Random random = new Random(42);
		for (float[] s : stars) {
			float y = random.nextFloat() * 0.98f + 0.02f, a = random.nextFloat() * TAU;
			float r = (float) Math.sqrt(1 - y * y);
			s[0] = r * (float) Math.cos(a);
			s[1] = y;
			s[2] = r * (float) Math.sin(a);
			float big = random.nextFloat();
			s[3] = 0.0008f + big * big * big * 0.0022f;
			s[4] = 0.35f + random.nextFloat() * 0.65f;
		}
	}

	static void render(WorldRenderContext context) {
		var cfg = VisualPlus.config.sky;
		var client = MinecraftClient.getInstance();
		var world = client.world;
		if (cfg.design == Designs.Sky.VANILLA || world == null || world.getRegistryKey() != World.OVERWORLD
				|| client.gameRenderer.getCamera().getSubmersionType() != CameraSubmersionType.NONE) return;

		float elevation = cfg.design.elevation;
		float angle;
		if (Float.isNaN(elevation)) {
			// 0 = sunrise in the east, 6000 = noon, 12000 = sunset in the west
			angle = (world.getTimeOfDay() % 24000L) / 24000f * TAU;
			elevation = (float) Math.sin(angle);
		} else {
			angle = (float) (Math.PI - Math.asin(elevation));
		}
		float sx = (float) Math.cos(angle), sy = (float) Math.sin(angle);
		float rain = cfg.design == Designs.Sky.REALISTIC ? world.getRainGradient(1f) : 0;

		long now = System.currentTimeMillis();
		if (now - lastUpdate > 60) {
			lastUpdate = now;
			update(cfg, sx, sy, elevation, rain);
		}

		float radius = client.options.getClampedViewDistance() * 16 * 3f;
		MatrixStack.Entry entry = context.matrices().peek();
		VertexConsumer buffer = context.consumers().getBuffer(RenderLayers.debugQuads());

		for (int e = 0; e < EL; e++) {
			for (int a = 0; a < AZ; a++) {
				dome(buffer, entry, a, e, radius);
				dome(buffer, entry, a + 1, e, radius);
				dome(buffer, entry, a + 1, e + 1, radius);
				dome(buffer, entry, a, e + 1, radius);
			}
		}

		float night = Math.clamp((-elevation + 0.05f) * 4, 0f, 1f);
		float starLight = Math.max(night, cfg.design.stars * 0.6f) * cfg.design.stars * cfg.stars * (1 - rain);
		if (starLight > 0.01f) {
			for (int i = 0; i < STARS; i++) {
				float[] s = stars[i];
				float twinkle = 0.8f + 0.2f * (float) Math.sin(now / 300.0 + i);
				int alpha = (int) (255 * Math.clamp(starLight * s[4] * twinkle * Math.min(1, s[1] * 5), 0f, 1f));
				quad(buffer, entry, s[0], s[1], s[2], radius * 0.97f, s[3], alpha << 24 | 0xEAF0FF);
			}
		}

		if (cfg.sun && rain < 0.5f && cfg.design.clouds < 0.9f) {
			if (elevation > -0.05f) {
				int core = Col.mix(0xFF9A50, 0xFFF9E6, elevation * 3);
				disc(buffer, entry, sx, sy, 0, radius * 0.95f, 0.085f, 0x30000000 | core);
				disc(buffer, entry, sx, sy, 0, radius * 0.94f, 0.05f, 0x70000000 | core);
				disc(buffer, entry, sx, sy, 0, radius * 0.93f, 0.032f, 0xFF000000 | core);
			} else {
				float mx = -sx, my = -sy;
				disc(buffer, entry, mx, my, 0, radius * 0.95f, 0.05f, 0x25BFD0FF);
				disc(buffer, entry, mx, my, 0, radius * 0.94f, 0.026f, 0xFFE8ECF5);
				disc(buffer, entry, mx - 0.008f, my, 0.008f, radius * 0.93f, 0.007f, 0xFFC2C8D8);
				disc(buffer, entry, mx + 0.006f, my, -0.01f, radius * 0.93f, 0.005f, 0xFFC8CEDC);
			}
		}
	}

	private static float elevationAt(int e) {
		// Rows are packed closer together near the horizon.
		float t = e / (float) EL * 2 - 0.55f;
		float max = 2 - 0.55f, v = t < 0 ? t : (float) Math.pow(t / max, 1.4) * max;
		return (float) (v < 0 ? v / 0.55 * 0.6 : v / max * Math.PI / 2);
	}

	private static void dome(VertexConsumer buffer, MatrixStack.Entry entry, int a, int e, float radius) {
		float el = elevationAt(e), az = a * TAU / AZ;
		float flat = (float) Math.cos(el) * radius;
		buffer.vertex(entry, flat * (float) Math.cos(az), (float) Math.sin(el) * radius, flat * (float) Math.sin(az))
				.color(colors[e][a]);
	}

	private static void update(Config.Sky cfg, float sx, float sy, float elevation, float rain) {
		var design = cfg.design;
		int[] key = new int[4];
		int i = 0;
		while (i < HEIGHTS.length - 2 && elevation > HEIGHTS[i + 1]) i++;
		float t = (elevation - HEIGHTS[i]) / (HEIGHTS[i + 1] - HEIGHTS[i]);
		for (int k = 0; k < 4; k++) key[k] = Col.mix(KEYS[i][k], KEYS[i + 1][k], t);

		if (design == Designs.Sky.PINK_DAWN) key = new int[] {0x6F7FC4, 0xC9A0D4, 0xFFB7B0, 0xFFD0DC};
		if (design == Designs.Sky.OVERCAST) key = new int[] {0x8793A3, 0x9DA8B5, 0xBAC2CB, 0xD5DAE0};
		if (design == Designs.Sky.STORM) key = new int[] {0x1E232E, 0x333A48, 0x596070, 0x434A58};
		if (design == Designs.Sky.CUSTOM) {
			int top = cfg.top.get(), low = cfg.horizon.get();
			key = new int[] {top, Col.mix(low, top, 0.55f), low, Col.mix(low, 0xFFFFFF, 0.55f)};
		}
		if (rain > 0) {
			int grey = elevation > 0 ? 0x6E7787 : 0x0D1016;
			for (int k = 0; k < 4; k++) key[k] = Col.mix(key[k], grey, rain * 0.85f);
		}

		float low = Math.clamp(1 - Math.abs(elevation) * 3.2f, 0f, 1f) * (1 - rain);
		int glowColor = Col.mix(0xFF7A38, 0xFFF0C8, elevation * 2.5f);
		float cover = Math.clamp(design.clouds * cfg.clouds + rain * 0.6f, 0f, 1f);
		boolean sunny = elevation > -0.1f && design.clouds < 0.9f;
		float time = (System.currentTimeMillis() % 3_600_000L) / 1000f;
		float drift = time * 0.012f * cfg.cloudSpeed;
		fog = shade(Col.mix(key[2], glowColor, low * 0.15f), cfg.brightness);

		for (int e = 0; e <= EL; e++) {
			float el = elevationAt(e);
			float y = (float) Math.sin(el), flat = (float) Math.cos(el);
			for (int a = 0; a <= AZ; a++) {
				float az = (a % AZ) * TAU / AZ;
				float x = flat * (float) Math.cos(az), z = flat * (float) Math.sin(az);
				int c;
				if (y < 0) c = Col.mix(key[2], Col.mix(key[2], 0x000000, 0.45f), -y * 2);
				else if (y < 0.25f) c = Col.mix(key[2], key[1], smooth(y / 0.25f));
				else c = Col.mix(key[1], key[0], (y - 0.25f) / 0.75f);

				float facing = Math.max(0, x * sx + y * sy);
				if (sunny) {
					// wide warm band near the horizon at sunrise/sunset, plus a halo around the sun
					float band = (float) (Math.pow(Math.max(0, x * Math.signum(sx)), 3) * Math.pow(1 - Math.abs(y), 5));
					c = Col.mix(c, 0xFF6A35, band * low * 0.7f);
					float halo = (float) (Math.pow(facing, 12) * 0.35 + Math.pow(facing, 120) * 0.5);
					if (elevation > -0.05f) c = Col.mix(c, glowColor, halo);
				}

				if (design.stars > 0.8f && elevation < -0.3f) {
					float dist = x * 0.55f + y * 0.35f - z * 0.76f;
					float milky = (float) Math.exp(-dist * dist * 28) * fbm(x * 6 + z * 3, y * 6 - z * 4);
					c = Col.mix(c, 0x9AA6D8, milky * 0.75f * cfg.stars * Math.clamp(y * 4, 0f, 1f));
				}

				if (design == Designs.Sky.NORTHERN_LIGHTS && y > 0.05f && z < 0.4f) {
					float centre = 0.33f + 0.1f * (float) Math.sin(az * 3 + time * 0.25f) + 0.05f * (float) Math.sin(az * 7 - time * 0.4f);
					float d = y - centre;
					float glow = (float) Math.exp(-d * d / (d > 0 ? 0.035f : 0.003f));
					float rays = 0.45f + 0.8f * noise(az * 26 + time * 0.5f, time * 0.15f);
					int aurora = Col.mix(0x2CFF9A, 0x8A4CFF, d * 4);
					c = Col.mix(c, aurora, glow * rays * Math.clamp((0.4f - z) * 1.5f, 0f, 1f) * 0.85f);
				}

				if (cover > 0.01f && y > 0.01f) {
					float u = x / (y + 0.18f), v = z / (y + 0.18f);
					float n = fbm(u * 1.3f + drift, v * 1.3f + drift * 0.3f);
					float density = smooth(Math.clamp((n - (0.82f - cover * 0.62f)) * 3.2f, 0f, 1f)) * Math.min(1, y * 7);
					float thick = fbm(u * 2.6f - drift, v * 2.6f);
					int cloud = Col.mix(Col.mix(key[3], key[1], thick * 0.45f), glowColor, (float) Math.pow(facing, 6) * low);
					c = Col.mix(c, cloud, density * 0.9f);
				}
				colors[e][a] = 0xFF000000 | shade(c, cfg.brightness);
			}
		}
	}

	private static int shade(int rgb, float brightness) {
		return brightness < 1 ? Col.mix(0, rgb, brightness) : Col.mix(rgb, 0xFFFFFF, (brightness - 1) * 0.5f);
	}

	private static float smooth(float t) {
		return t * t * (3 - 2 * t);
	}

	private static float hash(int x, int y) {
		int h = x * 374761393 + y * 668265263;
		h = (h ^ (h >>> 13)) * 1274126177;
		return ((h ^ (h >>> 16)) & 0xFFFF) / 65535f;
	}

	private static float noise(float x, float y) {
		int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
		float fx = smooth(x - ix), fy = smooth(y - iy);
		float a = hash(ix, iy), b = hash(ix + 1, iy), c = hash(ix, iy + 1), d = hash(ix + 1, iy + 1);
		return a + (b - a) * fx + (c - a) * fy + (a - b - c + d) * fx * fy;
	}

	private static float fbm(float x, float y) {
		return noise(x, y) * 0.53f + noise(x * 2.1f, y * 2.1f) * 0.27f
				+ noise(x * 4.3f, y * 4.3f) * 0.13f + noise(x * 8.7f, y * 8.7f) * 0.07f;
	}

	/** Small square facing the camera. */
	private static void quad(VertexConsumer buffer, MatrixStack.Entry entry, float x, float y, float z,
			float radius, float size, int argb) {
		float flat = (float) Math.max(0.001, Math.sqrt(x * x + z * z));
		float rx = -z / flat * size, rz = x / flat * size;
		float ux = -x * y / flat * size, uy = flat * size, uz = -z * y / flat * size;
		buffer.vertex(entry, (x - rx - ux) * radius, (y - uy) * radius, (z - rz - uz) * radius).color(argb);
		buffer.vertex(entry, (x + rx - ux) * radius, (y - uy) * radius, (z + rz - uz) * radius).color(argb);
		buffer.vertex(entry, (x + rx + ux) * radius, (y + uy) * radius, (z + rz + uz) * radius).color(argb);
		buffer.vertex(entry, (x - rx + ux) * radius, (y + uy) * radius, (z - rz + uz) * radius).color(argb);
	}

	/** Round disc for sun and moon. */
	private static void disc(VertexConsumer buffer, MatrixStack.Entry entry, float x, float y, float z,
			float radius, float size, int argb) {
		float flat = (float) Math.max(0.001, Math.sqrt(x * x + z * z));
		float rx = -z / flat, rz = x / flat;
		float ux = -x * y / flat, uy = flat, uz = -z * y / flat;
		for (int i = 0; i < 24; i++) {
			buffer.vertex(entry, x * radius, y * radius, z * radius).color(argb);
			for (int k = 0; k < 3; k++) {
				float a = (i + Math.min(k, 1) * 0.5f + Math.max(k - 1, 0) * 0.5f) * TAU / 24;
				float c = (float) Math.cos(a) * size, s = (float) Math.sin(a) * size;
				buffer.vertex(entry, (x + rx * c + ux * s) * radius, (y + uy * s) * radius,
						(z + rz * c + uz * s) * radius).color(argb);
			}
		}
	}
}
