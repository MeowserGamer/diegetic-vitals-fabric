package dev.meowser.diegeticvitals.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class DiegeticHudRenderer implements HudElement {
	private static final int HEALTH_COLOR = 0x9E1020;
	private static final int FROST_COLOR = 0xA5E8FF;
	private static final int FROST_GLINT_COLOR = 0xD9F7FF;
	private static final int HUNGER_COLOR = 0x87908D;
	private static final int FIRE_COLOR = 0xF05A24;
	private static final int EMBER_COLOR = 0xFFB347;
	private static final int EMBER_COUNT = 16;
	private static final float[] EMBER_X = new float[EMBER_COUNT];
	private static final float[] EMBER_PHASE = new float[EMBER_COUNT];
	private static final float[] EMBER_SPEED = new float[EMBER_COUNT];

	// Procedural gradients work without art. Optional replacements go in
	// assets/diegetic_vitals/textures/gui/vignette.png and frost_border.png.
	private float health;
	private float frost;
	private float fire;
	private float hunger;
	private float animationTime;

	static {
		for (int i = 0; i < EMBER_COUNT; i++) {
			EMBER_X[i] = ((i * 37) % 100) / 100.0F;
			EMBER_PHASE[i] = (i * 0.173F) % 1.0F;
			EMBER_SPEED[i] = 0.55F + (i % 5) * 0.12F;
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		DiegeticVitalsClient.STATE.updateFrame(deltaTracker.getGameTimeDeltaPartialTick(false));
		health = DiegeticVitalsClient.STATE.frameHealth;
		frost = DiegeticVitalsClient.STATE.frameFrost;
		fire = DiegeticVitalsClient.STATE.frameFire;
		hunger = DiegeticVitalsClient.STATE.frameHunger;
		animationTime = DiegeticVitalsClient.STATE.elapsedTicks
				+ deltaTracker.getGameTimeDeltaPartialTick(false);

		DiegeticConfig config = DiegeticVitalsClient.config;
		if (config == null || config.effectIntensity <= 0.0F) {
			return;
		}

		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		float intensity = config.effectIntensity;
		float healthStrength = clamp(health * intensity, 0.0F, 1.5F);
		float frostStrength = clamp(frost * intensity, 0.0F, 1.5F);
		float fireStrength = clamp(fire * intensity, 0.0F, 1.5F);
		float hungerStrength = clamp(hunger * intensity, 0.0F, 1.5F);

		if (healthStrength > 0.001F) {
			float pulse = 0.0F;
			if (health > 0.5F) {
				pulse = (float) (0.5 + 0.5 * Math.sin(animationTime * 0.64F));
			}
			float alpha = healthStrength * (0.21F + pulse * 0.17F);
			drawEdgeGradient(graphics, width, height, Math.max(1, height / 7), 12, HEALTH_COLOR, alpha);
		}

		if (hungerStrength > 0.001F) {
			float breathing = (float) (0.5 + 0.5 * Math.sin(animationTime * 0.045F));
			float alpha = hungerStrength * (0.035F + breathing * 0.045F);
			drawEdgeGradient(graphics, width, height, Math.max(1, height / 10), 10, HUNGER_COLOR, alpha);
		}

		if (frostStrength > 0.001F) {
			int depth = Math.max(1, Math.round(Math.min(width, height) * 0.15F * frostStrength));
			drawEdgeGradient(graphics, width, height, depth, 12, FROST_COLOR, frostStrength * 0.20F);
			drawFrostGlints(graphics, width, height, depth, frostStrength);
		}

		if (fireStrength > 0.001F) {
			int depth = Math.max(1, Math.round(height * 0.16F * fireStrength));
			drawBottomGradient(graphics, width, height, depth, 10, FIRE_COLOR, fireStrength * 0.34F);
			drawEmbers(graphics, width, height, fireStrength);
		}
	}

	private static void drawEdgeGradient(
			GuiGraphicsExtractor graphics, int width, int height, int depth, int layers, int rgb, float maxAlpha
	) {
		int band = Math.max(1, depth / layers);
		for (int i = 0; i < layers; i++) {
			int inset = i * band;
			int nextInset = Math.min(depth, inset + band);
			float falloff = 1.0F - (i / (float) layers);
			int color = withAlpha(rgb, maxAlpha * falloff * falloff);
			graphics.fill(0, inset, width, nextInset, color);
			graphics.fill(0, height - nextInset, width, height - inset, color);
			graphics.fill(inset, 0, nextInset, height, color);
			graphics.fill(width - nextInset, 0, width - inset, height, color);
		}
	}

	private static void drawBottomGradient(
			GuiGraphicsExtractor graphics, int width, int height, int depth, int layers, int rgb, float maxAlpha
	) {
		int band = Math.max(1, depth / layers);
		for (int i = 0; i < layers; i++) {
			int inset = i * band;
			int color = withAlpha(rgb, maxAlpha * (1.0F - i / (float) layers));
			graphics.fill(0, height - inset - band, width, height - inset, color);
		}
	}

	private void drawEmbers(GuiGraphicsExtractor graphics, int width, int height, float strength) {
		for (int i = 0; i < EMBER_COUNT; i++) {
			float progress = (animationTime * EMBER_SPEED[i] * 0.018F + EMBER_PHASE[i]) % 1.0F;
			float sideX = EMBER_X[i] < 0.5F ? EMBER_X[i] * 0.72F : 0.28F + EMBER_X[i] * 0.72F;
			float x = sideX * width;
			float y = height - progress * height * 0.32F;
			float fade = Math.min(1.0F, progress * 5.0F) * (1.0F - progress) * strength;
			int size = i % 4 == 0 ? 2 : 1;
			int color = withAlpha((i & 1) == 0 ? EMBER_COLOR : FIRE_COLOR, fade * 0.8F);
			graphics.fill((int) x, (int) y, (int) x + size, (int) y + size, color);
		}
	}

	private static void drawFrostGlints(
			GuiGraphicsExtractor graphics, int width, int height, int depth, float strength
	) {
		int glintSize = Math.max(1, depth / 14);
		for (int i = 0; i < 8; i++) {
			float glint = 0.35F + 0.65F * (float) (0.5 + 0.5 * Math.sin(i * 1.7F + strength * 5.0F));
			int color = withAlpha(FROST_GLINT_COLOR, strength * glint * 0.42F);
			int x = (i * 53 + 17) % Math.max(1, width);
			int y = (i * 71 + 29) % Math.max(1, height);
			graphics.fill(x, 0, x + glintSize, glintSize, color);
			graphics.fill(x, height - glintSize, x + glintSize, height, color);
			graphics.fill(0, y, glintSize, y + glintSize, color);
			graphics.fill(width - glintSize, y, width, y + glintSize, color);
		}
	}

	private static int withAlpha(int rgb, float alpha) {
		int a = Math.round(clamp(alpha, 0.0F, 0.85F) * 255.0F);
		return (a << 24) | rgb;
	}

	private static float clamp(float value, float min, float max) {
		return Math.max(min, Math.min(max, value));
	}
}
