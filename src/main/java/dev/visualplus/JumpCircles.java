package dev.visualplus;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

/** Flat animated shapes on the ground where you jumped or landed. */
final class JumpCircles {
	private static final int SEGMENTS = 72;
	private static final float TAU = (float) (Math.PI * 2);
	private static final List<Jump> JUMPS = new ArrayList<>();

	private record Jump(double x, double y, double z, long start) {}

	static void add(double x, double y, double z) {
		if (VisualPlus.config.circle.design != Designs.Circle.OFF) JUMPS.add(new Jump(x, y, z, System.currentTimeMillis()));
	}

	static void clear() {
		JUMPS.clear();
	}

	static void render(WorldRenderContext context) {
		var cfg = VisualPlus.config.circle;
		long now = System.currentTimeMillis(), life = (long) (cfg.seconds * 1000);
		JUMPS.removeIf(j -> now - j.start() >= life);
		if (JUMPS.isEmpty() || cfg.design == Designs.Circle.OFF) return;

		Vec3d camera = context.worldState().cameraRenderState.pos;
		MatrixStack matrices = context.matrices();
		VertexConsumer buffer = context.consumers().getBuffer(RenderLayers.debugQuads());

		for (Jump jump : JUMPS) {
			float t = (now - jump.start()) / (float) life;
			float ease = 1 - (1 - t) * (1 - t) * (1 - t);
			matrices.push();
			matrices.translate(jump.x() - camera.x, jump.y() - camera.y + 0.02, jump.z() - camera.z);
			draw(buffer, matrices.peek(), cfg, 0.2f + (cfg.size - 0.2f) * ease, t, 1 - t * t);
			matrices.pop();
		}
	}

	private static void draw(VertexConsumer buffer, MatrixStack.Entry entry, Config.Circle cfg,
			float r, float t, float alpha) {
		var design = cfg.design;
		float th = cfg.thickness, spin = t * 3 * cfg.spin;
		if (design == Designs.Circle.SPIRAL) {
			for (int arm = 0; arm < 3; arm++) {
				for (int i = 0; i < 32; i++) {
					float f0 = i / 32f, f1 = (i + 1) / 32f;
					float a0 = arm * TAU / 3 + f0 * 3.5f + spin * 2, a1 = arm * TAU / 3 + f1 * 3.5f + spin * 2;
					int c = color(cfg, f0, alpha);
					point(buffer, entry, design, a0, r * f0, c);
					point(buffer, entry, design, a1, r * f1, c);
					point(buffer, entry, design, a1, r * f1 + th * f1, c);
					point(buffer, entry, design, a0, r * f0 + th * f0, c);
				}
			}
			return;
		}
		if (design != Designs.Circle.DASHED && design != Designs.Circle.STAR && design != Designs.Circle.SUN) spin = 0;

		for (int i = 0; i < SEGMENTS; i++) {
			if (design == Designs.Circle.DASHED && i % 8 >= 5) continue;
			float a0 = i * TAU / SEGMENTS + spin, a1 = (i + 1) * TAU / SEGMENTS + spin;
			float pos = i / (float) SEGMENTS;
			int c = color(cfg, pos, alpha), clear = c & 0x00FFFFFF;
			switch (design) {
				case DISC -> band(buffer, entry, design, a0, a1, 0, r, color(cfg, pos, alpha * 0.45f), color(cfg, pos, alpha * 0.45f));
				case GLOW -> band(buffer, entry, design, a0, a1, 0, r, clear, c);
				case DOUBLE_RING -> {
					band(buffer, entry, design, a0, a1, r - th, r, c, c);
					band(buffer, entry, design, a0, a1, r * 0.6f - th * 0.6f, r * 0.6f, c, c);
				}
				case RIPPLE -> {
					for (int k = 0; k < 3; k++) {
						float rr = r * (1 - k * 0.27f);
						int cc = color(cfg, pos, alpha * (1 - k * 0.3f));
						band(buffer, entry, design, a0, a1, rr - th * 0.6f, rr, cc, cc);
					}
				}
				case SUN -> {
					band(buffer, entry, design, a0, a1, r * 0.7f - th, r * 0.7f, c, c);
					if (i % 6 == 0) band(buffer, entry, design, a0, a1, r * 0.78f, r * 1.1f, c, clear);
				}
				default -> band(buffer, entry, design, a0, a1, r - th, r, c, c);
			}
			// Soft edge on both sides for a glow effect.
			if (cfg.glow && design != Designs.Circle.GLOW && design != Designs.Circle.DISC) {
				int soft = color(cfg, pos, alpha * 0.5f);
				band(buffer, entry, design, a0, a1, r, r + th * 2.2f, soft, clear);
				band(buffer, entry, design, a0, a1, r - th * 3, r - th, clear, soft);
			}
		}
	}

	private static int color(Config.Circle cfg, float position, float alpha) {
		float blend = (float) (0.5 - 0.5 * Math.cos((position + Col.time(3)) * TAU));
		int rgb = cfg.color.rainbow ? Col.hsb(position + Col.time(3), 0.8f, 1f) : Col.mix(cfg.color.get(), cfg.color2.get(), blend);
		return (int) (235 * Math.clamp(alpha, 0f, 1f)) << 24 | rgb;
	}

	private static void band(VertexConsumer buffer, MatrixStack.Entry entry, Designs.Circle design,
			float a0, float a1, float in, float out, int inner, int outer) {
		in = Math.max(0, in);
		point(buffer, entry, design, a0, in, inner);
		point(buffer, entry, design, a1, in, inner);
		point(buffer, entry, design, a1, out, outer);
		point(buffer, entry, design, a0, out, outer);
	}

	/** Places a vertex, bending the circle into the chosen shape. */
	private static void point(VertexConsumer buffer, MatrixStack.Entry entry, Designs.Circle design,
			float angle, float radius, int argb) {
		float x = (float) Math.cos(angle), z = (float) Math.sin(angle), factor = 1;
		if (design == Designs.Circle.HEART) {
			double h = angle - Math.PI / 2;
			x = (float) Math.pow(Math.sin(h), 3);
			z = (float) -(13 * Math.cos(h) - 5 * Math.cos(2 * h) - 2 * Math.cos(3 * h) - Math.cos(4 * h)) / 16;
		} else if (design == Designs.Circle.STAR) {
			float f = ((angle * 5 / TAU) % 1f + 1) % 1f;
			factor = 0.55f + 0.9f * Math.abs(f - 0.5f);
		} else if (design == Designs.Circle.HEXAGON || design == Designs.Circle.SQUARE) {
			float part = TAU / (design == Designs.Circle.HEXAGON ? 6 : 4);
			factor = (float) (Math.cos(part / 2) / Math.cos(((angle % part) + part) % part - part / 2));
		}
		buffer.vertex(entry, x * radius * factor, 0, z * radius * factor).color(argb);
	}
}
