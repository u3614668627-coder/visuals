package dev.visualplus;

import java.awt.Color;

/** A colour the player can edit: any RGB value, or an animated rainbow. */
public class Col {
	public int rgb = 0xFFFFFF;
	public boolean rainbow;

	public Col() {}
	public Col(int rgb) { this.rgb = rgb; }

	public int get() {
		return rainbow ? hsb(time(4), 0.8f, 1f) : rgb;
	}

	public int argb(float alpha) {
		return (int) (Math.clamp(alpha, 0f, 1f) * 255) << 24 | get();
	}

	static float time(float seconds) {
		return (System.currentTimeMillis() % (long) (seconds * 1000)) / (seconds * 1000);
	}

	static int hsb(float h, float s, float b) {
		return Color.HSBtoRGB(h, s, b) & 0xFFFFFF;
	}

	static int mix(int a, int b, float t) {
		t = Math.clamp(t, 0f, 1f);
		int r = (int) ((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
		int g = (int) ((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
		int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
		return r << 16 | g << 8 | bl;
	}
}
