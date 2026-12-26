package dev.visualplus;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustColorTransitionParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.world.World;

/** Walk particles, hit particles and jump/landing detection. */
final class Effects {
	private static double lastX, lastY, lastZ;
	private static boolean wasOnGround;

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
		if (!wasOnGround && onGround && VisualPlus.config.circle.landing && lastY - player.getY() > 0.05) {
			JumpCircles.add(player.getX(), player.getY(), player.getZ());
		}

		var walk = VisualPlus.config.walk;
		// moved < 4 skips teleports
		if (walk.design != Designs.Particle.OFF && onGround && moved > 0.003 && moved < 4
				&& !player.isInvisible() && (!walk.only || player.isSprinting())) {
			var random = ThreadLocalRandom.current();
			for (int i = 0; i < Math.round(walk.amount); i++) {
				spawn(client.world, walk,
						player.getX() + random.nextDouble(-walk.spread, walk.spread + 0.001), player.getY() + 0.1,
						player.getZ() + random.nextDouble(-walk.spread, walk.spread + 0.001), 0, 0.02 * walk.speed, 0);
			}
		}

		wasOnGround = onGround;
		lastX = player.getX();
		lastY = player.getY();
		lastZ = player.getZ();
	}

	static void hit(World world, PlayerEntity player, Entity target) {
		var hit = VisualPlus.config.hit;
		if (hit.design == Designs.Particle.OFF) return;
		boolean critical = player.fallDistance > 0 && !player.isOnGround() && !player.isSprinting();
		if (hit.only && !critical) return;
		var random = ThreadLocalRandom.current();
		double width = target.getWidth() / 2.0 + hit.spread;
		double v = 0.2 * hit.speed + 0.001;
		for (int i = 0; i < Math.round(hit.amount); i++) {
			spawn(world, hit,
					target.getX() + random.nextDouble(-width, width),
					target.getY() + random.nextDouble(0.2, target.getHeight() + 0.2),
					target.getZ() + random.nextDouble(-width, width),
					random.nextDouble(-v, v), random.nextDouble(0.0, v), random.nextDouble(-v, v));
		}
	}

	private static void spawn(World world, Config.Particles cfg,
			double x, double y, double z, double vx, double vy, double vz) {
		ParticleEffect effect = cfg.design.effect;
		if (cfg.design == Designs.Particle.COLOR_DUST) effect = new DustParticleEffect(cfg.color.get(), cfg.dust);
		if (cfg.design == Designs.Particle.GRADIENT_DUST) {
			effect = new DustColorTransitionParticleEffect(cfg.color.get(), cfg.color2.get(), cfg.dust);
		}
		// Note particles read their colour from the x velocity.
		if (cfg.design == Designs.Particle.NOTES) vx = ThreadLocalRandom.current().nextDouble();
		world.addParticleClient(effect, x, y, z, vx, vy, vz);
	}
}
