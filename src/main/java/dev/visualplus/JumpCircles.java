package dev.visualplus;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

/** Flat animated shapes on the ground where you jumped. */
final class JumpCircles {
	private static final long LIFETIME_MS = 900;
	private static final int SEGMENTS = 60;
	private static final float TAU = (float) (Math.PI * 2);
	private static final List<Jump> JUMPS = new ArrayList<>();

	private record Jump(double x, double y, double z, long start) {}

	static void add(double x, double y, double z) {
		if (VisualPlus.config.circle != Designs.Circle.OFF) JUMPS.add(new Jump(x, y, z, System.currentTimeMillis()));
	}

	static void clear() {
		JUMPS.clear();
	}

	static void render(WorldRenderContext context) {
		long now = System.currentTimeMillis();
		JUMPS.removeIf(j -> now - j.start() >= LIFETIME_MS);
		var design = VisualPlus.config.circle;
		if (JUMPS.isEmpty() || design == Designs.Circle.OFF) return;

		Vec3d camera = context.worldState().cameraRenderState.pos;
		MatrixStack matrices = context.matrices();
		VertexConsumer buffer = context.consumers().getBuffer(RenderLayers.debugQuads());

		for (Jump jump : JUMPS) {
			float t = (now - jump.start()) / (float) LIFETIME_MS;
			float radius = 0.3f + 1.3f * (1 - (1 - t) * (1 - t));
			int alpha = (int) (230 * (1 - t));
			matrices.push();
			matrices.translate(jump.x() - camera.x, jump.y() - camera.y + 0.02, jump.z() - camera.z);
			draw(buffer, matrices.peek(), design, radius, t, alpha);
			matrices.pop();
		}
	}

	private static void draw(VertexConsumer buffer, MatrixStack.Entry entry, Designs.Circle design,
			float r, float t, int alpha) {
		if (design == Designs.Circle.SPIRAL) {
			for (int arm = 0; arm < 3; arm++) {
				for (int i = 0; i < 24; i++) {
					float f0 = i / 24f, f1 = (i + 1) / 24f;
					float a0 = arm * TAU / 3 + f0 * 3 + t * 6, a1 = arm * TAU / 3 + f1 * 3 + t * 6;
					int c = color(f0, alpha);
					point(buffer, entry, a0, r * f0, c);
					point(buffer, entry, a1, r * f1, c);
					point(buffer, entry, a1, r * f1 + 0.12f, c);
					point(buffer, entry, a0, r * f0 + 0.12f, c);
				}
			}
			return;
		}
		float spin = design == Designs.Circle.DASHED || design == Designs.Circle.STAR ? t * 2 : 0;
		for (int i = 0; i < SEGMENTS; i++) {
			if (design == Designs.Circle.DASHED && i % 6 >= 3) continue;
			float a0 = i * TAU / SEGMENTS, a1 = (i + 1) * TAU / SEGMENTS;
			float s0 = shape(design, a0), s1 = shape(design, a1);
			int c = color(i / (float) SEGMENTS, alpha);
			switch (design) {
				case DISC -> band(buffer, entry, a0, a1, 0, 0, r, r, color(i / (float) SEGMENTS, alpha / 2), color(i / (float) SEGMENTS, alpha / 2));
				case GLOW -> band(buffer, entry, a0, a1, r * 0.35f, r * 0.35f, r, r, c & 0x00FFFFFF, c);
				case DOUBLE_RING -> {
					band(buffer, entry, a0, a1, r - 0.08f, r - 0.08f, r, r, c, c);
					band(buffer, entry, a0, a1, r * 0.6f, r * 0.6f, r * 0.6f + 0.08f, r * 0.6f + 0.08f, c, c);
				}
				default -> band(buffer, entry, a0 + spin, a1 + spin,
						r * s0 - 0.12f, r * s1 - 0.12f, r * s0, r * s1, c, c);
			}
		}
	}

	/** Radius factor that turns a circle into a polygon or star. */
	private static float shape(Designs.Circle design, float angle) {
		if (design == Designs.Circle.STAR) {
			float f = (angle * 5 / TAU) % 1f;
			return 0.55f + 0.9f * Math.abs(f - 0.5f);
		}
		int sides = design == Designs.Circle.HEXAGON ? 6 : design == Designs.Circle.SQUARE ? 4 : 0;
		if (sides == 0) return 1;
		float part = TAU / sides;
		return (float) (Math.cos(part / 2) / Math.cos(angle % part - part / 2));
	}

	private static int color(float position, int alpha) {
		var tint = VisualPlus.config.circleTint;
		int rgb = tint == Designs.Tint.RAINBOW ? Designs.hsb(position + Designs.time(3), 0.8f, 1f) : tint.rgb(0xFFFFFF);
		return alpha << 24 | rgb;
	}

	private static void band(VertexConsumer buffer, MatrixStack.Entry entry, float a0, float a1,
			float in0, float in1, float out0, float out1, int inner, int outer) {
		point(buffer, entry, a0, in0, inner);
		point(buffer, entry, a1, in1, inner);
		point(buffer, entry, a1, out1, outer);
		point(buffer, entry, a0, out0, outer);
	}

	private static void point(VertexConsumer buffer, MatrixStack.Entry entry, float angle, float radius, int argb) {
		buffer.vertex(entry, (float) Math.cos(angle) * radius, 0, (float) Math.sin(angle) * radius).color(argb);
	}
}
