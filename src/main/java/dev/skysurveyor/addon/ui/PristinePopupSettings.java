package dev.skysurveyor.addon.ui;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PristinePopupSettings {
	public enum GuiPosition {
		MINING_XP("Mining XP bar"),
		SHAFT_ENTRY("Shaft entry"),
		COMBO("Combo"),
		TOASTS("Toast feed"),
		BANNER("Record/milestone banner");

		private final String label;

		GuiPosition(String label) {
			this.label = label;
		}

		String label() {
			return label;
		}
	}

	/** Every juice effect can be switched off on its own. All default to on. */
	public enum Effect {
		COMBO("combo", "Combo counter"),
		SOUNDS("sounds", "Combo sounds"),
		POP("pop", "Pop-in animation"),
		RARITY("rarity", "Rarity styles"),
		FLASH("flash", "Screen flash"),
		SHAKE("shake", "Screen shake"),
		PARTICLES("particles", "Particles"),
		TOASTS("toasts", "Toast feed"),
		RECORDS("records", "Record banners"),
		MILESTONES("milestones", "Milestone banners"),
		MINING("mining", "Mining block effects"),
		GOALS("goals", "Session goals"),
		CROSSHAIR_DUST("crosshairDust", "Hide dust at crosshair");

		private final String key;
		private final String label;

		Effect(String key, String label) {
			this.key = key;
			this.label = label;
		}

		public String key() {
			return key;
		}

		public String label() {
			return label;
		}
	}

	private static final Logger LOGGER = LoggerFactory.getLogger("surveyor-addon");
	private static final String FILE_NAME = "surveyor-addon.properties";
	private static final float DEFAULT_NUMBER_SCALE = 4.0f;
	private static final float DEFAULT_NAME_SCALE = 1.0f;
	private static final int DEFAULT_DURATION_MILLIS = 1_800;
	private static final float MIN_NUMBER_SCALE = 1.0f;
	private static final float MAX_NUMBER_SCALE = 8.0f;
	private static final float MIN_NAME_SCALE = 0.5f;
	private static final float MAX_NAME_SCALE = 3.0f;
	private static final int MIN_DURATION_MILLIS = 500;
	private static final int MAX_DURATION_MILLIS = 5_000;
	private static final int MIN_POSITION_OFFSET = -4_096;
	private static final int MAX_POSITION_OFFSET = 4_096;
	private static final String[] COLOR_NAMES = { "Gold", "White", "Green", "Red", "Blue", "Purple" };
	private static final int[] COLORS = { 0xFFFFC84A, 0xFFFFFFFF, 0xFF55D795, 0xFFFF5C65, 0xFF63A9FF, 0xFFC084FC };
	private static final boolean[] EFFECTS = new boolean[Effect.values().length];
	private static float numberScale = DEFAULT_NUMBER_SCALE;
	private static float nameScale = DEFAULT_NAME_SCALE;
	private static int durationMillis = DEFAULT_DURATION_MILLIS;
	private static boolean showGemstoneName = true;
	private static boolean showBackground = true;
	private static boolean matchGemstoneColor;
	private static boolean showGemstoneIcon;
	private static int colorIndex;
	private static boolean zen;
	private static WheelChoice wheelChoice = WheelChoice.AUTO;
	private static LookChoice lookChoice = LookChoice.OFF;
	private static int comboOffsetX;
	private static int comboOffsetY;
	private static int toastOffsetX;
	private static int toastOffsetY;
	private static int bannerOffsetX;
	private static int bannerOffsetY;
	private static int miningXpOffsetX;
	private static int miningXpOffsetY;
	private static int shaftEntryOffsetX;
	private static int shaftEntryOffsetY;

	private static final float[] GUI_SCALES = new float[GuiPosition.values().length];
	private static final boolean[] GUI_HIDDEN = new boolean[GuiPosition.values().length];

	static {
		Arrays.fill(EFFECTS, true);
		Arrays.fill(GUI_SCALES, 1f);
	}

	private PristinePopupSettings() {
	}

	/** Zen mode: everything loud is off. Your own effect choices are kept and come back when it is switched off. */
	public static boolean zen() {
		return zen;
	}

	public static void toggleZen() {
		zen = !zen;
	}

	public static boolean isOn(Effect effect) {
		if (zen && effect != Effect.GOALS && effect != Effect.CROSSHAIR_DUST) return false;
		return isEnabled(effect);
	}

	/** The saved choice, ignoring Zen mode. For the settings screen. */
	static boolean isEnabled(Effect effect) {
		return EFFECTS[effect.ordinal()];
	}

	static void toggle(Effect effect) {
		EFFECTS[effect.ordinal()] = !EFFECTS[effect.ordinal()];
	}

	public static float numberScale() {
		return numberScale;
	}

	public static int durationMillis() {
		return durationMillis;
	}

	public static float nameScale() {
		return nameScale;
	}

	public static boolean showGemstoneName() {
		return showGemstoneName;
	}

	public static boolean showBackground() {
		return showBackground;
	}

	public static boolean matchGemstoneColor() {
		return matchGemstoneColor;
	}

	public static boolean showGemstoneIcon() {
		return showGemstoneIcon;
	}

	public static String colorName() {
		return COLOR_NAMES[colorIndex];
	}

	static int comboOffsetX() {
		return comboOffsetX;
	}

	static int comboOffsetY() {
		return comboOffsetY;
	}

	static int toastOffsetX() {
		return toastOffsetX;
	}

	static int toastOffsetY() {
		return toastOffsetY;
	}

	static int bannerOffsetX() {
		return bannerOffsetX;
	}

	static int bannerOffsetY() {
		return bannerOffsetY;
	}

	public static int guiOffsetX(GuiPosition position) {
		return switch (position) {
			case MINING_XP -> miningXpOffsetX;
			case SHAFT_ENTRY -> shaftEntryOffsetX;
			case COMBO -> comboOffsetX;
			case TOASTS -> toastOffsetX;
			case BANNER -> bannerOffsetX;
		};
	}

	public static int guiOffsetY(GuiPosition position) {
		return switch (position) {
			case MINING_XP -> miningXpOffsetY;
			case SHAFT_ENTRY -> shaftEntryOffsetY;
			case COMBO -> comboOffsetY;
			case TOASTS -> toastOffsetY;
			case BANNER -> bannerOffsetY;
		};
	}

	static void adjustGuiPosition(GuiPosition position, int deltaX, int deltaY) {
		setGuiOffset(position, guiOffsetX(position) + deltaX, guiOffsetY(position) + deltaY);
	}

	/** Sets an absolute offset (relative to the overlay's default spot). Used by the drag-and-drop editor. */
	public static void setGuiOffset(GuiPosition position, int x, int y) {
		int cx = clampPositionOffset(x);
		int cy = clampPositionOffset(y);
		switch (position) {
			case MINING_XP -> {
				miningXpOffsetX = cx;
				miningXpOffsetY = cy;
			}
			case SHAFT_ENTRY -> {
				shaftEntryOffsetX = cx;
				shaftEntryOffsetY = cy;
			}
			case COMBO -> {
				comboOffsetX = cx;
				comboOffsetY = cy;
			}
			case TOASTS -> {
				toastOffsetX = cx;
				toastOffsetY = cy;
			}
			case BANNER -> {
				bannerOffsetX = cx;
				bannerOffsetY = cy;
			}
		}
	}

	public static float guiScale(GuiPosition position) {
		return GUI_SCALES[position.ordinal()];
	}

	static void setGuiScale(GuiPosition position, float scale) {
		GUI_SCALES[position.ordinal()] = GuiDragMath.scale(scale);
	}

	public static boolean isGuiShown(GuiPosition position) {
		return !GUI_HIDDEN[position.ordinal()];
	}

	/** Whether to draw it right now: shown by the player, and not quieted by Zen mode. */
	public static boolean isGuiVisible(GuiPosition position) {
		return !zen && isGuiShown(position);
	}

	static void toggleGuiShown(GuiPosition position) {
		GUI_HIDDEN[position.ordinal()] = !GUI_HIDDEN[position.ordinal()];
	}

	public static void resetGuiPosition(GuiPosition position) {
		setGuiOffset(position, 0, 0);
	}

	public static void resetAllGuiPositions() {
		for (GuiPosition position : GuiPosition.values()) {
			resetGuiPosition(position);
			setGuiScale(position, 1f);
			GUI_HIDDEN[position.ordinal()] = false;
		}
	}

	static int selectedColor() {
		return COLORS[colorIndex];
	}

	public static int color(String gemstone) {
		return matchGemstoneColor ? PristineRewardPopups.gemstoneColor(gemstone) : COLORS[colorIndex];
	}

	static void adjustNumberScale(float amount) {
		numberScale = clampNumberScale(numberScale + amount);
	}

	static void adjustNameScale(float amount) {
		nameScale = clampNameScale(nameScale + amount);
	}

	static void adjustDuration(int amount) {
		durationMillis = clampDurationMillis(durationMillis + amount);
	}

	static void cycleColor() {
		colorIndex = (colorIndex + 1) % COLORS.length;
	}

	static void toggleGemstoneName() {
		showGemstoneName = !showGemstoneName;
	}

	/** Which look the shaft-entry slot machine uses. AUTO follows the Surveyor look that is selected. */
	public enum WheelChoice {
		AUTO("AUTO"), GAMBLER("GAMBLER"), DOPAMINE("DOPAMINE");

		private final String label;

		WheelChoice(String label) {
			this.label = label;
		}

		String label() {
			return label;
		}
	}

	public static WheelChoice wheelChoice() {
		return wheelChoice;
	}

	static void cycleWheelChoice() {
		WheelChoice[] all = WheelChoice.values();
		wheelChoice = all[(wheelChoice.ordinal() + 1) % all.length];
	}

	private static WheelChoice readWheelChoice(String value) {
		if (value == null) return WheelChoice.AUTO;
		try {
			return WheelChoice.valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			return WheelChoice.AUTO;
		}
	}

	/** Which look Gambler paints over Surveyor's HUD boxes and sidebar. OFF leaves Surveyor's own look alone. */
	public enum LookChoice {
		OFF("SURVEYOR"), GAMBLER("GAMBLER"), DOPAMINE("DOPAMINE");

		private final String label;

		LookChoice(String label) {
			this.label = label;
		}

		public String label() {
			return label;
		}
	}

	public static LookChoice lookChoice() {
		return lookChoice;
	}

	static void cycleLookChoice() {
		LookChoice[] all = LookChoice.values();
		lookChoice = all[(lookChoice.ordinal() + 1) % all.length];
	}

	static LookChoice readLookChoice(String value) {
		if (value == null) return LookChoice.OFF;
		try {
			return LookChoice.valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			return LookChoice.OFF;
		}
	}

	static void toggleBackground() {
		showBackground = !showBackground;
	}

	static void toggleMatchGemstoneColor() {
		matchGemstoneColor = !matchGemstoneColor;
	}

	static void toggleGemstoneIcon() {
		showGemstoneIcon = !showGemstoneIcon;
	}

	static float clampNumberScale(float value) {
		if (!Float.isFinite(value)) return DEFAULT_NUMBER_SCALE;
		return Math.max(MIN_NUMBER_SCALE, Math.min(MAX_NUMBER_SCALE, value));
	}

	static float clampNameScale(float value) {
		if (!Float.isFinite(value)) return DEFAULT_NAME_SCALE;
		return Math.max(MIN_NAME_SCALE, Math.min(MAX_NAME_SCALE, value));
	}

	static int clampDurationMillis(int value) {
		return Math.max(MIN_DURATION_MILLIS, Math.min(MAX_DURATION_MILLIS, value));
	}

	static int clampPositionOffset(int value) {
		return Math.max(MIN_POSITION_OFFSET, Math.min(MAX_POSITION_OFFSET, value));
	}

	public static void load() {
		Path file = configFile();
		if (!Files.exists(file)) return;

		Properties properties = new Properties();
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			properties.load(reader);
		} catch (IOException exception) {
			LOGGER.error("Could not load Pristine popup settings from {}", file, exception);
			return;
		}

		numberScale = readNumberScale(properties.getProperty("numberScale"), file);
		nameScale = readNameScale(properties.getProperty("nameScale"), file);
		durationMillis = readDuration(properties.getProperty("durationMillis"), file);
		showGemstoneName = readBoolean(properties.getProperty("showGemstoneName"), "showGemstoneName", file, true);
		showBackground = readBoolean(properties.getProperty("showBackground"), "showBackground", file, true);
		wheelChoice = readWheelChoice(properties.getProperty("wheelStyle"));
		lookChoice = readLookChoice(properties.getProperty("surveyorLook"));
		matchGemstoneColor = readBoolean(properties.getProperty("matchGemstoneColor"), "matchGemstoneColor", file, false);
		showGemstoneIcon = readBoolean(properties.getProperty("showGemstoneIcon"), "showGemstoneIcon", file, false);
		zen = readBoolean(properties.getProperty("zen"), "zen", file, false);
		colorIndex = readColorIndex(properties.getProperty("colorIndex"), file);
		comboOffsetX = readPositionOffset(properties.getProperty("comboOffsetX"), "comboOffsetX", file);
		comboOffsetY = readPositionOffset(properties.getProperty("comboOffsetY"), "comboOffsetY", file);
		toastOffsetX = readPositionOffset(properties.getProperty("toastOffsetX"), "toastOffsetX", file);
		toastOffsetY = readPositionOffset(properties.getProperty("toastOffsetY"), "toastOffsetY", file);
		bannerOffsetX = readPositionOffset(properties.getProperty("bannerOffsetX"), "bannerOffsetX", file);
		bannerOffsetY = readPositionOffset(properties.getProperty("bannerOffsetY"), "bannerOffsetY", file);
		miningXpOffsetX = readPositionOffset(properties.getProperty("miningXpOffsetX"), "miningXpOffsetX", file);
		miningXpOffsetY = readPositionOffset(properties.getProperty("miningXpOffsetY"), "miningXpOffsetY", file);
		shaftEntryOffsetX = readPositionOffset(properties.getProperty("shaftEntryOffsetX"), "shaftEntryOffsetX", file);
		shaftEntryOffsetY = readPositionOffset(properties.getProperty("shaftEntryOffsetY"), "shaftEntryOffsetY", file);
		for (GuiPosition position : GuiPosition.values()) {
			String key = "gui." + position.name() + ".";
			setGuiScale(position, readGuiScale(properties.getProperty(key + "scale"), key + "scale", file));
			GUI_HIDDEN[position.ordinal()] = readBoolean(properties.getProperty(key + "hidden"), key + "hidden", file,
					false);
		}
		for (Effect effect : Effect.values()) {
			String property = "effect." + effect.key();
			EFFECTS[effect.ordinal()] = readBoolean(properties.getProperty(property), property, file, true);
		}
	}

	public static boolean save() {
		Path file = configFile();
		Properties properties = new Properties();
		properties.setProperty("numberScale", Float.toString(numberScale));
		properties.setProperty("nameScale", Float.toString(nameScale));
		properties.setProperty("durationMillis", Integer.toString(durationMillis));
		properties.setProperty("showGemstoneName", Boolean.toString(showGemstoneName));
		properties.setProperty("showBackground", Boolean.toString(showBackground));
		properties.setProperty("wheelStyle", wheelChoice.name());
		properties.setProperty("surveyorLook", lookChoice.name());
		properties.setProperty("matchGemstoneColor", Boolean.toString(matchGemstoneColor));
		properties.setProperty("showGemstoneIcon", Boolean.toString(showGemstoneIcon));
		properties.setProperty("zen", Boolean.toString(zen));
		properties.setProperty("colorIndex", Integer.toString(colorIndex));
		properties.setProperty("comboOffsetX", Integer.toString(comboOffsetX));
		properties.setProperty("comboOffsetY", Integer.toString(comboOffsetY));
		properties.setProperty("toastOffsetX", Integer.toString(toastOffsetX));
		properties.setProperty("toastOffsetY", Integer.toString(toastOffsetY));
		properties.setProperty("bannerOffsetX", Integer.toString(bannerOffsetX));
		properties.setProperty("bannerOffsetY", Integer.toString(bannerOffsetY));
		properties.setProperty("miningXpOffsetX", Integer.toString(miningXpOffsetX));
		properties.setProperty("miningXpOffsetY", Integer.toString(miningXpOffsetY));
		properties.setProperty("shaftEntryOffsetX", Integer.toString(shaftEntryOffsetX));
		properties.setProperty("shaftEntryOffsetY", Integer.toString(shaftEntryOffsetY));
		for (GuiPosition position : GuiPosition.values()) {
			String key = "gui." + position.name() + ".";
			properties.setProperty(key + "scale", Float.toString(guiScale(position)));
			properties.setProperty(key + "hidden", Boolean.toString(!isGuiShown(position)));
		}
		for (Effect effect : Effect.values()) {
			properties.setProperty("effect." + effect.key(), Boolean.toString(EFFECTS[effect.ordinal()]));
		}

		try {
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
				properties.store(writer, "Surveyor add-on Pristine popup settings");
			}
			return true;
		} catch (IOException exception) {
			LOGGER.error("Could not save Pristine popup settings to {}", file, exception);
			return false;
		}
	}

	private static Path configFile() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	private static float readNumberScale(String value, Path file) {
		if (value == null) return DEFAULT_NUMBER_SCALE;
		try {
			float parsed = Float.parseFloat(value);
			if (!Float.isFinite(parsed)) throw new NumberFormatException("not finite");
			return clampNumberScale(parsed);
		} catch (NumberFormatException exception) {
			LOGGER.warn("Invalid numberScale in {}; using default", file, exception);
			return DEFAULT_NUMBER_SCALE;
		}
	}

	private static int readDuration(String value, Path file) {
		if (value == null) return DEFAULT_DURATION_MILLIS;
		try {
			return clampDurationMillis(Integer.parseInt(value));
		} catch (NumberFormatException exception) {
			LOGGER.warn("Invalid durationMillis in {}; using default", file, exception);
			return DEFAULT_DURATION_MILLIS;
		}
	}

	private static int readPositionOffset(String value, String property, Path file) {
		if (value == null) return 0;
		try {
			return clampPositionOffset(Integer.parseInt(value));
		} catch (NumberFormatException exception) {
			LOGGER.warn("Invalid {} in {}; using default", property, file, exception);
			return 0;
		}
	}

	private static float readGuiScale(String value, String property, Path file) {
		if (value == null) return 1f;
		try {
			return GuiDragMath.scale(Float.parseFloat(value));
		} catch (NumberFormatException exception) {
			LOGGER.warn("Invalid {} in {}; using default", property, file, exception);
			return 1f;
		}
	}

	private static float readNameScale(String value, Path file) {
		if (value == null) return DEFAULT_NAME_SCALE;
		try {
			float parsed = Float.parseFloat(value);
			if (!Float.isFinite(parsed)) throw new NumberFormatException("not finite");
			return clampNameScale(parsed);
		} catch (NumberFormatException exception) {
			LOGGER.warn("Invalid nameScale in {}; using default", file, exception);
			return DEFAULT_NAME_SCALE;
		}
	}

	private static int readColorIndex(String value, Path file) {
		if (value == null) return 0;
		try {
			int parsed = Integer.parseInt(value);
			if (parsed >= 0 && parsed < COLORS.length) return parsed;
			LOGGER.warn("Invalid colorIndex in {}; using default", file);
			return 0;
		} catch (NumberFormatException exception) {
			LOGGER.warn("Invalid colorIndex in {}; using default", file, exception);
			return 0;
		}
	}

	private static boolean readBoolean(String value, String property, Path file, boolean defaultValue) {
		if (value == null) return defaultValue;
		if (value.equalsIgnoreCase("true")) return true;
		if (value.equalsIgnoreCase("false")) return false;
		LOGGER.warn("Invalid {} in {}; using default", property, file);
		return defaultValue;
	}
}
