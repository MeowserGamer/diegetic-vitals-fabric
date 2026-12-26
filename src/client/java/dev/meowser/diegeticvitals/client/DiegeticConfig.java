package dev.meowser.diegeticvitals.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DiegeticConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("Diegetic Vitals");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("diegetic_vitals.json");

	public boolean lowHealthEnabled = true;
	public boolean heartbeatEnabled = true;
	public boolean freezingEnabled = true;
	public boolean fireEnabled = true;
	public boolean hungerEnabled = true;
	public boolean hideVanillaHealth = false;
	public boolean hideVanillaHunger = false;
	public float effectIntensity = 1.0F;
	public float heartbeatVolume = 0.18F;

	public static DiegeticConfig load() {
		DiegeticConfig config = new DiegeticConfig();
		if (!Files.exists(CONFIG_PATH)) {
			config.save();
			return config;
		}

		try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
			DiegeticConfig loaded = GSON.fromJson(reader, DiegeticConfig.class);
			if (loaded == null) {
				LOGGER.error("Config at {} contains no JSON object; using defaults without overwriting it.", CONFIG_PATH);
				return config;
			}
			loaded.sanitize();
			return loaded;
		} catch (IOException | JsonParseException | IllegalStateException exception) {
			LOGGER.error("Could not read config at {}; using defaults without overwriting it.", CONFIG_PATH, exception);
			return config;
		}
	}

	public void save() {
		sanitize();
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException exception) {
			LOGGER.error("Could not save config to {}.", CONFIG_PATH, exception);
		}
	}

	private void sanitize() {
		effectIntensity = clampFinite(effectIntensity, 1.0F, 0.0F, 1.5F);
		heartbeatVolume = clampFinite(heartbeatVolume, 0.18F, 0.0F, 1.0F);
	}

	private static float clampFinite(float value, float fallback, float min, float max) {
		if (!Float.isFinite(value)) {
			return fallback;
		}
		return Math.max(min, Math.min(max, value));
	}
}
