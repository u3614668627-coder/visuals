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

/** Draws pixel-art ears as small 3D blocks on your own head. */
public class EarsFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
	private static final Identifier WHITE = Identifier.of("visualplus", "textures/white.png");

	public EarsFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
		super(context);
	}

	@Override
	public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
			PlayerEntityRenderState state, float limbAngle, float limbDistance) {
		var player = MinecraftClient.getInstance().player;
		var ears = VisualPlus.config.ears;
		if (ears == Designs.Ears.OFF || player == null || state.id != player.getId() || state.invisible) return;

		int main = 0xFF000000 | VisualPlus.config.earTint.rgb(ears.main);
		int inner = 0xFF000000 | ears.inner;

		matrices.push();
		getContextModel().getRootPart().applyTransform(matrices);
		getContextModel().head.applyTransform(matrices);
		queue.submitCustom(matrices, RenderLayers.entityCutoutNoCull(WHITE), (entry, buffer) -> {
			int height = ears.rows.length;
			for (int r = 0; r < height; r++) {
				for (int c = 0; c < ears.rows[r].length(); c++) {
					char pixel = ears.rows[r].charAt(c);
					if (pixel == '.') continue;
					float x = ears.x + c, y = ears.bottom - height + r;
					int front = pixel == 'B' ? inner : main;
					box(entry, buffer, x, y, front, main, light);
					box(entry, buffer, -x - 1, y, front, main, light);
				}
			}
		});
		matrices.pop();
	}

	/** A 1x1x1 pixel cube. Model space: y points down, the face looks towards -z. */
	private static void box(MatrixStack.Entry e, VertexConsumer b, float px, float py, int front, int side, int light) {
		float x0 = px / 16, x1 = (px + 1) / 16, y0 = py / 16, y1 = (py + 1) / 16, z0 = -0.5f / 16, z1 = 0.5f / 16;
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
