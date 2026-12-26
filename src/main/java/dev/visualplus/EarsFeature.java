package dev.visualplus;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Draws the ears as fine 3D voxels on your own head, with smoothing and shading. */
public class EarsFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
	private static final Identifier WHITE = Identifier.of("visualplus", "textures/white.png");

	public EarsFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
		super(context);
	}

	static String[] rows() {
		var cfg = VisualPlus.config.ears;
		return cfg.design == Designs.Ears.CUSTOM ? cfg.custom : cfg.design.rows;
	}

	/** Doubles the resolution and rounds off the stair steps (Scale2x). */
	static char[][] upscale(String[] rows) {
		int h = rows.length, w = rows[0].length();
		char[][] out = new char[h * 2][w * 2];
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				char p = at(rows, x, y), up = at(rows, x, y - 1), down = at(rows, x, y + 1);
				char left = at(rows, x - 1, y), right = at(rows, x + 1, y);
				out[y * 2][x * 2] = left == up && left != down && up != right ? up : p;
				out[y * 2][x * 2 + 1] = up == right && up != left && right != down ? right : p;
				out[y * 2 + 1][x * 2] = down == left && down != right && left != up ? left : p;
				out[y * 2 + 1][x * 2 + 1] = right == down && right != up && down != left ? down : p;
			}
		}
		return out;
	}

	private static char at(String[] rows, int x, int y) {
		return y < 0 || y >= rows.length || x < 0 || x >= rows[y].length() ? '.' : rows[y].charAt(x);
	}

	@Override
	public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
			PlayerEntityRenderState state, float limbAngle, float limbDistance) {
		var player = MinecraftClient.getInstance().player;
		var cfg = VisualPlus.config.ears;
		if (cfg.design == Designs.Ears.OFF || player == null || state.id != player.getId() || state.invisible) return;

		char[][] art = upscale(rows());
		int main = cfg.ownColors ? cfg.main.get() : cfg.design.main;
		int inner = cfg.ownColors ? cfg.inner.get() : cfg.design.inner;
		boolean custom = cfg.design == Designs.Ears.CUSTOM;
		if (custom) {
			main = cfg.main.get();
			inner = cfg.inner.get();
		}
		int mainColor = main, innerColor = inner;
		// a short flick every few seconds
		float phase = Col.time(3.5f);
		float wiggle = cfg.wiggle && phase < 0.12f ? (float) Math.sin(phase / 0.12f * Math.PI * 2) * 0.6f : 0;

		matrices.push();
		getContextModel().getRootPart().applyTransform(matrices);
		getContextModel().head.applyTransform(matrices);
		queue.submitCustom(matrices, RenderLayers.entityCutoutNoCull(WHITE), (entry, buffer) -> {
			int height = art.length;
			float s = 0.5f * cfg.size;
			for (int r = 0; r < height; r++) {
				for (int c = 0; c < art[r].length; c++) {
					char p = art[r][c];
					if (p == '.') continue;
					boolean edge = r == 0 || c == 0 || art[r - 1][c] == '.' || art[r][c - 1] == '.'
							|| c == art[r].length - 1 || art[r][c + 1] == '.';
					float shade = !cfg.shading ? 0 : edge ? 0.22f : (float) r / height * 0.12f;
					int back = 0xFF000000 | Col.mix(mainColor, 0x000000, shade);
					int front = p == 'B' ? 0xFF000000 | Col.mix(innerColor, 0x000000, cfg.shading ? r / (float) height * 0.18f : 0) : back;
					float x = cfg.design.x - cfg.spacing + c * s;
					float y = cfg.design.bottom - cfg.height - (height - r) * s;
					float z = wiggle * (height - r) / height;
					box(entry, buffer, x, y, z, s, front, back, light);
					box(entry, buffer, -x - s, y, -z, s, front, back, light);
				}
			}
		});
		matrices.pop();
	}

	/** A small cube in head pixels. Model space: y points down, the face looks towards -z. */
	private static void box(MatrixStack.Entry e, VertexConsumer b, float px, float py, float pz, float s,
			int front, int side, int light) {
		float x0 = px / 16, x1 = (px + s) / 16, y0 = py / 16, y1 = (py + s) / 16;
		float z0 = (pz - 0.5f) / 16, z1 = (pz + 0.5f) / 16;
		face(e, b, light, front, 0, 0, -1, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0);
		face(e, b, light, side, 0, 0, 1, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1);
		face(e, b, light, side, -1, 0, 0, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1);
		face(e, b, light, side, 1, 0, 0, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0);
		face(e, b, light, side, 0, -1, 0, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0);
		face(e, b, light, side, 0, 1, 0, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
	}

	private static void face(MatrixStack.Entry e, VertexConsumer b, int light, int color,
			float nx, float ny, float nz, float... p) {
		for (int i = 0; i < 12; i += 3) {
			b.vertex(e, p[i], p[i + 1], p[i + 2]).color(color).texture(0.5f, 0.5f)
					.overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, nx, ny, nz);
		}
	}
}
