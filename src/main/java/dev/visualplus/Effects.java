package dev.visualplus;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.world.World;

/** Walk particles, hit particles and jump detection. */
final class Effects {
	private static double lastX, lastY, lastZ;
	private static boolean wasOnGround;
	private static int ticks;

	static void tick(MinecraftClient client) {
		var player = client.player;
		if (player == null || client.world == null) {
			JumpCircles.clear();
			wasOnGround = false;
			return;
		}
		if (client.isPaused()) return;

		boolean onGround = player.isOnGround();
		double dx = player.getX() - lastX, dz = player.getZ() - lastZ;
		double moved = dx * dx + dz * dz;

		if (wasOnGround && !onGround && player.getVelocity().y > 0.1) {
			JumpCircles.add(player.getX(), lastY, player.getZ());
		}

		var design = VisualPlus.config.walk;
		// moved < 4 skips teleports
		if (design != Designs.Particle.OFF && onGround && moved > 0.003 && moved < 4
				&& !player.isInvisible() && ++ticks % 2 == 0) {
			var random = ThreadLocalRandom.current();
			spawn(client.world, design, VisualPlus.config.walkTint,
					player.getX() + random.nextDouble(-0.25, 0.25), player.getY() + 0.1,
					player.getZ() + random.nextDouble(-0.25, 0.25), 0, 0.01, 0);
		}

		wasOnGround = onGround;
		lastX = player.getX();
		lastY = player.getY();
		lastZ = player.getZ();
	}

	static void hit(World world, Entity target) {
		var design = VisualPlus.config.hit;
		if (design == Designs.Particle.OFF) return;
		var random = ThreadLocalRandom.current();
		double width = target.getWidth() / 2.0 + 0.1;
		for (int i = 0; i < VisualPlus.config.hitAmount; i++) {
			spawn(world, design, VisualPlus.config.hitTint,
					target.getX() + random.nextDouble(-width, width),
					target.getY() + random.nextDouble(0.2, target.getHeight() + 0.2),
					target.getZ() + random.nextDouble(-width, width),
					random.nextDouble(-0.2, 0.2), random.nextDouble(0.0, 0.25), random.nextDouble(-0.2, 0.2));
		}
	}

	private static void spawn(World world, Designs.Particle design, Designs.Tint tint,
			double x, double y, double z, double vx, double vy, double vz) {
		ParticleEffect effect = design.effect;
		if (design == Designs.Particle.COLOR_DUST) effect = new DustParticleEffect(tint.rgb(0xFFFFFF), 1.0f);
		// Note particles read their colour from the x velocity.
		if (design == Designs.Particle.NOTES) vx = ThreadLocalRandom.current().nextDouble();
		world.addParticleClient(effect, x, y, z, vx, vy, vz);
	}
}
