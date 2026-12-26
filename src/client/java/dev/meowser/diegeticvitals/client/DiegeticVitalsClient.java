package dev.meowser.diegeticvitals.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

public final class DiegeticVitalsClient implements ClientModInitializer {
	private static final Identifier HEARTBEAT_ID = Identifier.withDefaultNamespace("entity.warden.heartbeat");
	private static final Identifier HUD_LAYER_ID = Identifier.fromNamespaceAndPath("diegetic_vitals", "edge_effects");

	static DiegeticConfig config;
	static final EffectState STATE = new EffectState();

	@Override
	public void onInitializeClient() {
		config = DiegeticConfig.load();
		ClientTickEvents.END_CLIENT_TICK.register(DiegeticVitalsClient::tick);

		HudElementRegistry.attachElementAfter(
				VanillaHudElements.MISC_OVERLAYS,
				HUD_LAYER_ID,
				new DiegeticHudRenderer()
		);

		// The HUD registry can replace bars conditionally, so no mixin is needed.
		HudElementRegistry.replaceElement(VanillaHudElements.HEALTH_BAR, original -> (graphics, deltaTracker) -> {
			if (!shouldHideHealthBar()) {
				original.extractRenderState(graphics, deltaTracker);
			}
		});
		HudElementRegistry.replaceElement(VanillaHudElements.FOOD_BAR, original -> (graphics, deltaTracker) -> {
			if (!shouldHideHungerBar()) {
				original.extractRenderState(graphics, deltaTracker);
			}
		});
	}

	private static void tick(Minecraft client) {
		Player player = client.player;
		STATE.tick(player);
		if (player == null || client.level == null || config == null || !config.heartbeatEnabled) {
			return;
		}

		float healthRatio = player.getMaxHealth() <= 0.0F ? 1.0F : player.getHealth() / player.getMaxHealth();
		if (healthRatio > 0.20F) {
			STATE.heartbeatCooldown = 0;
			return;
		}

		if (STATE.heartbeatCooldown > 0) {
			STATE.heartbeatCooldown--;
			return;
		}

		float urgency = clamp((0.20F - healthRatio) / 0.20F, 0.0F, 1.0F);
		SoundEvent heartbeat = BuiltInRegistries.SOUND_EVENT.getValue(HEARTBEAT_ID);
		if (heartbeat != null && config.heartbeatVolume > 0.0F) {
			client.level.playLocalSound(
					player.getX(),
					player.getY() + player.getEyeHeight() * 0.6,
					player.getZ(),
					heartbeat,
					SoundSource.AMBIENT,
					config.heartbeatVolume * (0.45F + urgency * 0.55F) * config.effectIntensity,
					0.72F + urgency * 0.28F,
					false
			);
		}
		STATE.heartbeatCooldown = Math.round(20.0F - urgency * 9.0F);
	}

	private static boolean shouldHideHealthBar() {
		return config != null && config.hideVanillaHealth && config.lowHealthEnabled && STATE.health > 0.01F;
	}

	private static boolean shouldHideHungerBar() {
		return config != null && config.hideVanillaHunger && config.hungerEnabled && STATE.hunger > 0.01F;
	}

	private static float clamp(float value, float min, float max) {
		return Math.max(min, Math.min(max, value));
	}

	static final class EffectState {
		float previousHealth;
		float health;
		float previousFrost;
		float frost;
		float previousFire;
		float fire;
		float previousHunger;
		float hunger;
		float frameHealth;
		float frameFrost;
		float frameFire;
		float frameHunger;
		float elapsedTicks;
		int heartbeatCooldown;

		void tick(Player player) {
			previousHealth = health;
			previousFrost = frost;
			previousFire = fire;
			previousHunger = hunger;
			elapsedTicks++;

			float healthTarget = 0.0F;
			float frostTarget = 0.0F;
			float fireTarget = 0.0F;
			float hungerTarget = 0.0F;
			if (player != null && config != null) {
				if (config.lowHealthEnabled && player.getMaxHealth() > 0.0F) {
					float ratio = player.getHealth() / player.getMaxHealth();
					healthTarget = clamp((0.40F - ratio) / 0.20F, 0.0F, 1.0F);
				}
				if (config.freezingEnabled) {
					int freezeThreshold = player.getTicksRequiredToFreeze();
					if (freezeThreshold > 0) {
						frostTarget = clamp(player.getTicksFrozen() / (float) freezeThreshold, 0.0F, 1.0F);
					}
				}
				fireTarget = config.fireEnabled && player.isOnFire() ? 1.0F : 0.0F;
				if (config.hungerEnabled && player.getFoodData().getFoodLevel() <= 6) {
					hungerTarget = 0.35F + (6 - player.getFoodData().getFoodLevel()) * 0.10F;
				}
			}

			health = approach(health, healthTarget, 0.10F, 0.07F);
			frost = approach(frost, frostTarget, 0.12F, 0.08F);
			fire = approach(fire, fireTarget, 0.14F, 0.10F);
			hunger = approach(hunger, hungerTarget, 0.07F, 0.04F);
			if (player == null) {
				heartbeatCooldown = 0;
			}
		}

		void updateFrame(float tickDelta) {
			float delta = clamp(tickDelta, 0.0F, 1.0F);
			frameHealth = lerp(previousHealth, health, delta);
			frameFrost = lerp(previousFrost, frost, delta);
			frameFire = lerp(previousFire, fire, delta);
			frameHunger = lerp(previousHunger, hunger, delta);
		}

		private static float approach(float current, float target, float rise, float fall) {
			float step = target > current ? rise : fall;
			return target > current ? Math.min(target, current + step) : Math.max(target, current - step);
		}

		private static float lerp(float from, float to, float delta) {
			return from + (to - from) * delta;
		}
	}
}
