package dev.visualplus;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("visualplus2.json");

	public static class Sky {
		public Designs.Sky design = Designs.Sky.REALISTIC;
		public Col top = new Col(0x2B1B6B), horizon = new Col(0xFF7AC0);
		public float clouds = 1f, stars = 1f, cloudSpeed = 1f, brightness = 1f;
		public boolean sun = true, matchFog = true;
	}

	public static class Crosshair {
		public Designs.Crosshair design = Designs.Crosshair.VANILLA;
		public Col color = new Col(0xFFFFFF), outlineColor = new Col(0x000000), targetColor = new Col(0xFF3040);
		public float size = 1, opacity = 1;
		public boolean outline = true, cooldown = true, highlight = true;
		public String[] custom = {"...........", "...........", ".....#.....", "....#.#....", "...#...#...",
				"..#..#..#..", "...#...#...", "....#.#....", ".....#.....", "...........", "..........."};
	}

	public static class Circle {
		public Designs.Circle design = Designs.Circle.RING;
		public Col color = new Col(0x4C8DFF), color2 = new Col(0xC45CFF);
		public float size = 1.6f, seconds = 0.9f, thickness = 0.12f, spin = 1f;
		public boolean glow = true, landing = false;
	}

	public static class Particles {
		public Designs.Particle design = Designs.Particle.OFF;
		public Col color = new Col(0xFF70C0), color2 = new Col(0x30E8E8);
		public float amount = 2, spread = 0.25f, speed = 1f, dust = 1f;
		public boolean only = false; // walk: only while sprinting, hit: only critical hits
	}

	public static class Ears {
		public Designs.Ears design = Designs.Ears.CAT;
		public Col main = new Col(0x3A3A3A), inner = new Col(0xF2A0B5);
		public float size = 1f, height = 0, spacing = 0;
		public boolean ownColors = false, shading = true, wiggle = true;
		public String[] custom = {"A.....", "AA....", "ABA...", "ABBA..", "ABBBA.", "AAAAAA"};
	}

	public static class Theme {
		public Col accent = new Col(0x2F5BFF), panel = new Col(0x0E1640);
		public float opacity = 0.9f;
	}

	public Sky sky = new Sky();
	public Crosshair crosshair = new Crosshair();
	public Circle circle = new Circle();
	public Particles walk = new Particles();
	public Particles hit = new Particles();
	public Ears ears = new Ears();
	public Theme theme = new Theme();

	public Config() {
		hit.design = Designs.Particle.CRIT;
		hit.amount = 12;
	}

	static Config load() {
		if (!Files.exists(FILE)) return new Config();
		try {
			Config c = GSON.fromJson(Files.readString(FILE), Config.class);
			// Unknown design names become null: fall back to "off".
			if (c.sky.design == null) c.sky.design = Designs.Sky.VANILLA;
			if (c.crosshair.design == null) c.crosshair.design = Designs.Crosshair.VANILLA;
			if (c.circle.design == null) c.circle.design = Designs.Circle.OFF;
			if (c.walk.design == null) c.walk.design = Designs.Particle.OFF;
			if (c.hit.design == null) c.hit.design = Designs.Particle.OFF;
			if (c.ears.design == null) c.ears.design = Designs.Ears.OFF;
			return c;
		} catch (IOException | RuntimeException e) {
			return new Config();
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
