package dev.skysurveyor.addon.mining;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.fabricmc.loader.api.FabricLoader;
import dev.skysurveyor.addon.ui.PristinePopupSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MiningXp {
	private static final Logger LOGGER = LoggerFactory.getLogger("surveyor-addon");
	private static final String FILE_NAME = "surveyor-addon-mining.properties";
	private static final String NUMBER = "[0-9][0-9,]*(?:\\.[0-9]+)?[kKmMbB]?";
	private static final Pattern ACTION_BAR = Pattern
			.compile("\\+[0-9][0-9,]*(?:\\.[0-9]+)?\\s+Mining\\s+\\((" + NUMBER + ")/(" + NUMBER + ")\\)");

	public record Reading(long current, long needed) {
	}

	private static long totalXp;
	private static long sessionXp;
	private static boolean synced;
	private static boolean dirty;
	private static int levelUpTo = -1;
	private static long levelUpAt;

	private MiningXp() {
	}

	public static long totalXp() {
		return totalXp;
	}

	public static long sessionXp() {
		return sessionXp;
	}

	public static MiningLevels.Progress progress() {
		return MiningLevels.progress(totalXp);
	}

	/** Level reached by the most recent level-up, or -1. */
	public static int levelUpLevel() {
		return levelUpTo;
	}

	public static long millisSinceLevelUp() {
		return levelUpTo < 0 ? Long.MAX_VALUE : now() - levelUpAt;
	}

	static long now() {
		return System.nanoTime() / 1_000_000L;
	}

	static Reading parseActionBar(String text) {
		Matcher matcher = ACTION_BAR.matcher(text);
		if (!matcher.find()) return null;
		try {
			long current = Math.round(parseAmount(matcher.group(1)));
			long needed = Math.round(parseAmount(matcher.group(2)));
			return needed >= 0 ? new Reading(current, needed) : null;
		} catch (NumberFormatException exception) {
			return null;
		}
	}

	static double parseAmount(String text) {
		String clean = text.replace(",", "");
		double multiplier = 1;
		char last = Character.toLowerCase(clean.charAt(clean.length() - 1));
		if (last == 'k') multiplier = 1_000;
		else if (last == 'm') multiplier = 1_000_000;
		else if (last == 'b') multiplier = 1_000_000_000;
		if (multiplier != 1) clean = clean.substring(0, clean.length() - 1);
		return Double.parseDouble(clean) * multiplier;
	}

    /** Total XP implied by a reading, or -1 if the requirement matches no level. */
    static long totalFor(Reading reading) {
        // "(232,386,645/0)": past level 60 the game shows XP earned beyond level 60, with no requirement.
        if (reading.needed() == 0) return MiningLevels.totalExp(60) + reading.current();
        int next = MiningLevels.levelForRequirement(reading.needed());
        if (next < 0) return -1;
        return MiningLevels.totalExp(next - 1) + reading.current();
    }

	/** Feed every action bar message here. Returns true if it was a Mining XP line. */
	public static boolean onActionBar(String text) {
		Reading reading = parseActionBar(text);
		if (reading == null) return false;
		long newTotal = totalFor(reading);
		if (newTotal < 0) return false;

		if (!synced) {
			synced = true;
			if (newTotal != totalXp) {
				totalXp = newTotal;
				dirty = true;
			}
			return true;
		}
		if (newTotal == totalXp) return true;
		if (newTotal < totalXp) {
			totalXp = newTotal;
			dirty = true;
			return true;
		}

		int before = MiningLevels.levelFor(totalXp);
		sessionXp += newTotal - totalXp;
		totalXp = newTotal;
		dirty = true;
		int after = MiningLevels.levelFor(totalXp);
		if (after > before) {
			levelUpTo = after;
			levelUpAt = now();
			if (!PristinePopupSettings.zen()) {
				Minecraft.getInstance().getSoundManager()
						.play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.0f, 0.8f));
			}
			save();
		}
		return true;
	}

	public static void load() {
		Path file = file();
		if (!Files.exists(file)) return;
		Properties properties = new Properties();
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			properties.load(reader);
			totalXp = Math.max(0, Long.parseLong(properties.getProperty("totalXp", "0")));
		} catch (IOException | NumberFormatException exception) {
			LOGGER.error("Could not load mining XP from {}", file, exception);
		}
	}

	public static void saveIfDirty() {
		if (dirty) save();
	}

	public static boolean save() {
		Path file = file();
		Properties properties = new Properties();
		properties.setProperty("totalXp", Long.toString(totalXp));
		try {
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
				properties.store(writer, "Surveyor add-on mining XP");
			}
			dirty = false;
			return true;
		} catch (IOException exception) {
			LOGGER.error("Could not save mining XP to {}", file, exception);
			return false;
		}
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}
}