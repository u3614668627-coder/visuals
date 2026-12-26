package dev.visualplus;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("visualplus.json");

	public Designs.Sky sky = Designs.Sky.VANILLA;
	public Designs.Crosshair crosshair = Designs.Crosshair.VANILLA;
	public Designs.Tint crosshairTint = Designs.Tint.WHITE;
	public int crosshairSize = 1;
	public Designs.Circle circle = Designs.Circle.RING;
	public Designs.Tint circleTint = Designs.Tint.RAINBOW;
	public Designs.Particle walk = Designs.Particle.OFF;
	public Designs.Tint walkTint = Designs.Tint.PINK;
	public Designs.Particle hit = Designs.Particle.CRIT;
	public Designs.Tint hitTint = Designs.Tint.RED;
	public int hitAmount = 12;
	public Designs.Ears ears = Designs.Ears.CAT;
	public Designs.Tint earTint = Designs.Tint.AUTO;

	static Config load() {
		Config fallback = new Config();
		if (!Files.exists(FILE)) return fallback;
		try {
			Config c = GSON.fromJson(Files.readString(FILE), Config.class);
			if (c == null) return fallback;
			// Unknown names in the file become null: fall back to the default.
			if (c.sky == null) c.sky = fallback.sky;
			if (c.crosshair == null) c.crosshair = fallback.crosshair;
			if (c.crosshairTint == null) c.crosshairTint = fallback.crosshairTint;
			if (c.circle == null) c.circle = fallback.circle;
			if (c.circleTint == null) c.circleTint = fallback.circleTint;
			if (c.walk == null) c.walk = fallback.walk;
			if (c.walkTint == null) c.walkTint = fallback.walkTint;
			if (c.hit == null) c.hit = fallback.hit;
			if (c.hitTint == null) c.hitTint = fallback.hitTint;
			if (c.ears == null) c.ears = fallback.ears;
			if (c.earTint == null) c.earTint = fallback.earTint;
			c.crosshairSize = Math.clamp(c.crosshairSize, 1, 3);
			c.hitAmount = Math.clamp(c.hitAmount, 4, 40);
			return c;
		} catch (IOException | RuntimeException e) {
			return fallback;
		}
	}

	void save() {
		try {
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			System.err.println("[VisualPlus] Could not save settings: " + e.getMessage());
		}
	}
}
