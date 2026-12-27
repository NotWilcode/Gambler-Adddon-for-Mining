package dev.skysurveyor.addon.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import dev.skysurveyor.addon.SurveyorBridge;

public final class StandaloneShaftWheel {
	private static final Pattern SHAFT_ID = Pattern.compile("^\\d+/\\d+/\\d+ \\S+ (?<id>(?<type>[A-Z]{4})_(?<variant>\\w))$");
	// Loose fallback: the id token anywhere in a line (tab list lines don't carry the date/server prefix).
	private static final Pattern SHAFT_ID_LOOSE = Pattern
			.compile("(?<![A-Za-z0-9_])(?<id>(?<type>[A-Z]{4})_(?<variant>[A-Za-z0-9]))(?![A-Za-z0-9_])");
	private static final Pattern CORPSE = Pattern.compile("^(?<type>[A-Za-z]+): (?:NOT )?LOOTED$");
	private static final Pattern SERVER = Pattern.compile("^Server: (?<server>\\S+)$");
	private static final Pattern FORMATTING = Pattern.compile("§(?:#[0-9A-Fa-f]{6}|.)");
	private static final String[] SHAFTS = { "JADE 1", "ONYX 2", "FAIR 1", "TUNGSTEN 2", "LAPIS 1", "UMBER 1" };
	private static final String[] CORPSE_TYPES = { "LAPIS", "UMBER", "TUNGSTEN", "VANGUARD", "NONE" };
	private static final String UNKNOWN_PREFIX = "UNKNOWN_";
	private static final long SPIN_MILLIS = 1_000;
	private static final long DISPLAY_MILLIS = 3_000;
	static final int PANEL_WIDTH = 236;
	static final int PANEL_HEIGHT = 174;
	private static final int GOLD = 0xFFFFC84A;
	private static final int PANEL = 0xFF21120C;
	private static final int REEL = 0xFF07120F;

	private static net.minecraft.client.multiplayer.ClientLevel lastLevel;
	private static String shaftId;
	private static String shaftType;
	private static String shaftVariant;
	private static long startedAt;
	private static long lastSeenAt;
	private static long nextSoundAt;
	private static int ticks;
	private static boolean corpsesKnown;
	private static boolean stopSoundPlayed;
	private static List<String> corpseResults = List.of();

	private StandaloneShaftWheel() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(StandaloneShaftWheel::tick);
		HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath("surveyor_addon", "standalone_shaft_wheel"),
				(graphics, delta) -> draw(graphics, Minecraft.getInstance().font));
	}

	static String shaftId(List<String> lines) {
		for (String line : lines) {
			Matcher matcher = SHAFT_ID.matcher(clean(line));
			if (matcher.matches()) return matcher.group("id");
		}
		for (String line : lines) {
			Matcher matcher = SHAFT_ID_LOOSE.matcher(clean(line));
			if (matcher.find()) return matcher.group("id");
		}
		return null;
	}

	/** True when the tab list's Info widget says we're in the Mineshaft. */
	static boolean inMineshaft(List<String> lines) {
		return lines.stream().map(StandaloneShaftWheel::clean).anyMatch(line -> line.equals("Area: Mineshaft"));
	}

	/** Id to use when the shaft type can't be read anywhere: one per mineshaft server, so each visit still rolls. */
	static String fallbackId(List<String> lines) {
		for (String line : lines) {
			Matcher matcher = SERVER.matcher(clean(line));
			if (matcher.matches()) return UNKNOWN_PREFIX + matcher.group("server");
		}
		return UNKNOWN_PREFIX + "1";
	}

	static List<String> corpses(List<String> lines) {
		if (!hasCorpseWidget(lines)) return List.of();
		// The client's tab list is an unordered collection, so the widget's lines are not guaranteed to follow the
		// header. Collect every corpse line wherever it is, then put them in a stable order.
		List<String> found = new ArrayList<>();
		for (String line : lines) {
			Matcher matcher = CORPSE.matcher(clean(line));
			if (matcher.matches()) found.add(matcher.group("type"));
		}
		found.sort(Comparator.comparingInt(StandaloneShaftWheel::corpseRank));
		return List.copyOf(found);
	}

	private static int corpseRank(String type) {
		for (int i = 0; i < CORPSE_TYPES.length; i++) {
			if (CORPSE_TYPES[i].equalsIgnoreCase(type)) return i;
		}
		return CORPSE_TYPES.length;
	}

	static boolean hasCorpseWidget(List<String> lines) {
		return lines.stream().map(StandaloneShaftWheel::clean).anyMatch("Frozen Corpses:"::equals);
	}

	static boolean visible(long elapsed) {
		return elapsed >= 0 && elapsed < DISPLAY_MILLIS;
	}

	private static String clean(String line) {
		return FORMATTING.matcher(line).replaceAll("").replace('\u00A0', ' ').strip();
	}

	private static void tick(Minecraft client) {
		if (SurveyorBridge.installed()) return;
		if (client.level != lastLevel) {
			lastLevel = client.level;
			resetShaft();
		}
		if (client.level == null) return;

		ticks++;
		long now = System.currentTimeMillis();
		if (ticks % 10 == 0) {
			List<String> tabLines = tabListLines(client);
			String observedId = shaftId(scoreboardLines(client.level.getScoreboard()));
			if (observedId == null) observedId = shaftId(tabLines);
			if (observedId == null && inMineshaft(tabLines) && hasCorpseWidget(tabLines)) {
				observedId = fallbackId(tabLines);
			}
			if (observedId != null) {
				lastSeenAt = now;
				if (!observedId.equals(shaftId)) startShaft(observedId, now);
			} else if (shaftId != null && now - lastSeenAt > DISPLAY_MILLIS) {
				resetShaft();
			}

			if (hasCorpseWidget(tabLines)) {
				corpseResults = corpses(tabLines);
				corpsesKnown = true;
			}
		}
		updateSound(client, now);
	}

	private static void startShaft(String id, long now) {
		shaftId = id;
		int separator = id.indexOf('_');
		shaftType = separator < 0 ? id : id.substring(0, separator);
		shaftVariant = separator < 0 || id.startsWith(UNKNOWN_PREFIX) ? "" : id.substring(separator + 1);
		startedAt = now;
		lastSeenAt = now;
		nextSoundAt = now;
		stopSoundPlayed = false;
		corpsesKnown = false;
		corpseResults = List.of();
	}

	private static void resetShaft() {
		shaftId = null;
		shaftType = null;
		shaftVariant = null;
		startedAt = 0;
		lastSeenAt = 0;
		corpsesKnown = false;
		corpseResults = List.of();
		stopSoundPlayed = false;
	}

	private static void updateSound(Minecraft client, long now) {
		if (startedAt == 0 || !PristinePopupSettings.isGuiVisible(PristinePopupSettings.GuiPosition.SHAFT_ENTRY)) return;
		long elapsed = now - startedAt;
		if (elapsed < SPIN_MILLIS && now >= nextSoundAt) {
			client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT.value(),
					0.8f + (elapsed % 5) * 0.1f, 0.55f));
			nextSoundAt = now + 110;
		} else if (elapsed >= SPIN_MILLIS && !stopSoundPlayed) {
			client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.75f, 0.7f));
			stopSoundPlayed = true;
		}
	}

	private static List<String> scoreboardLines(Scoreboard scoreboard) {
		Objective objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
		if (objective == null) return List.of();

		List<String> lines = new ArrayList<>();
		lines.add(objective.getDisplayName().getString());
		scoreboard.listPlayerScores(objective).stream()
				.filter(entry -> !entry.isHidden())
				.sorted(Comparator.comparingInt(PlayerScoreEntry::value).reversed()
						.thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER))
				.forEach(entry -> {
					PlayerTeam team = scoreboard.getPlayersTeam(entry.owner());
					lines.add(PlayerTeam.formatNameForTeam(team, entry.ownerName()).getString());
				});
		return lines;
	}

	private static List<String> tabListLines(Minecraft client) {
		ClientPacketListener connection = client.getConnection();
		if (connection == null) return List.of();
		return connection.getListedOnlinePlayers().stream()
				.map(info -> tabListLine(client, info))
				.toList();
	}

	private static String tabListLine(Minecraft client, PlayerInfo info) {
		return client.gui.hud.getTabList().getNameForDisplay(info).getString();
	}

	private static void draw(GuiGraphicsExtractor graphics, Font font) {
		if (SurveyorBridge.installed()) return;
		if (startedAt == 0 || !PristinePopupSettings.isGuiVisible(PristinePopupSettings.GuiPosition.SHAFT_ENTRY)) return;
		long elapsed = System.currentTimeMillis() - startedAt;
		if (!visible(elapsed) || Minecraft.getInstance().gui.hud.isHidden()) return;

		int left = 12 + PristinePopupSettings.guiOffsetX(PristinePopupSettings.GuiPosition.SHAFT_ENTRY);
		int top = graphics.guiHeight() - PANEL_HEIGHT - 12
				+ PristinePopupSettings.guiOffsetY(PristinePopupSettings.GuiPosition.SHAFT_ENTRY);
		GuiLayout.push(graphics, PristinePopupSettings.GuiPosition.SHAFT_ENTRY, font, graphics.guiWidth(), graphics.guiHeight());
		if (WheelStyle.standaloneDopamine()) {
			drawDopamine(graphics, font, left, top, elapsed);
			GuiLayout.pop(graphics);
			return;
		}
		graphics.fill(left - 3, top - 3, left + PANEL_WIDTH + 3, top + PANEL_HEIGHT + 3, 0xA0000000);
		graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, PANEL);
		graphics.outline(left, top, PANEL_WIDTH, PANEL_HEIGHT, GOLD);
		centered(graphics, font, "SHAFT ENTRY", left + PANEL_WIDTH / 2, top + 8, 0xFFFFE7A0);

		String result = elapsed < SPIN_MILLIS ? SHAFTS[(int) (elapsed / 70 % SHAFTS.length)]
				: shaftType + (shaftVariant.isEmpty() ? "" : " " + shaftVariant);
		graphics.fill(left + 12, top + 29, left + PANEL_WIDTH - 12, top + 61, REEL);
		graphics.outline(left + 12, top + 29, PANEL_WIDTH - 24, 32, GOLD);
		centered(graphics, font, elapsed < SPIN_MILLIS ? result : "SHAFT: " + result,
				left + PANEL_WIDTH / 2, top + 39, 0xFFFFFFFF);

		int cellWidth = 48;
		int gap = 5;
		int cellsWidth = cellWidth * 4 + gap * 3;
		int firstX = left + (PANEL_WIDTH - cellsWidth) / 2;
		for (int i = 0; i < 4; i++) {
			int x = firstX + i * (cellWidth + gap);
			graphics.fill(x, top + 76, x + cellWidth, top + 137, REEL);
			graphics.outline(x, top + 76, cellWidth, 61, GOLD);
			centered(graphics, font, String.format(java.util.Locale.ROOT, "%02d", i + 1), x + cellWidth / 2,
					top + 80, 0xFF9AA79F);
			String corpse = corpseDisplay(elapsed, i);
			centered(graphics, font, corpse, x + cellWidth / 2, top + 105, 0xFFFFE7A0);
		}
		centered(graphics, font, corpsesKnown ? "CORPSE REELS" : "ROLLING...", left + PANEL_WIDTH / 2,
				top + 146, 0xFF9FE0A7);
		GuiLayout.pop(graphics);
	}

	/** Same layout as the classic panel, in the rainbow candy style. */
	private static void drawDopamine(GuiGraphicsExtractor graphics, Font font, int left, int top, long elapsed) {
		long now = DopamineStyle.now();
		DopamineStyle.panel(graphics, left, top, PANEL_WIDTH, PANEL_HEIGHT, now);
		DopamineStyle.sparkles(graphics, left, top, PANEL_WIDTH, PANEL_HEIGHT, now, 8, 5);
		DopamineStyle.text(graphics, font, "SHAFT ENTRY", left + PANEL_WIDTH / 2f, top + 8, 1.4f, DopamineStyle.GOLD,
				true, true, now);

		boolean spinning = elapsed < SPIN_MILLIS;
		String result = spinning ? SHAFTS[(int) (elapsed / 70 % SHAFTS.length)]
				: shaftType + (shaftVariant.isEmpty() ? "" : " " + shaftVariant);
		DopamineStyle.fill(graphics, left + 10, top + 29, PANEL_WIDTH - 20, 34, DopamineStyle.INK);
		DopamineStyle.fill(graphics, left + 12, top + 31, PANEL_WIDTH - 24, 30, 0xFF1B4A37);
		DopamineStyle.fill(graphics, left + 12, top + 31, PANEL_WIDTH - 24, 2,
				DopamineStyle.rainbow(now, 0f));
		DopamineStyle.text(graphics, font, spinning ? result : "SHAFT: " + result, left + PANEL_WIDTH / 2f, top + 41,
				1f, 0xFFFFFFFF, !spinning, !spinning, now);

		int cellWidth = 48;
		int gap = 5;
		int firstX = left + (PANEL_WIDTH - (cellWidth * 4 + gap * 3)) / 2;
		for (int i = 0; i < 4; i++) {
			int x = firstX + i * (cellWidth + gap);
			String corpse = corpseDisplay(elapsed, i);
			boolean lapis = corpsesKnown && elapsed >= SPIN_MILLIS && corpse.equals("LAPIS");
			DopamineStyle.fill(graphics, x - 2, top + 74, cellWidth + 4, 65, DopamineStyle.INK);
			DopamineStyle.fill(graphics, x, top + 76, cellWidth, 61, lapis ? 0xFF1F5A9E : DopamineStyle.BODY_LIGHT);
			DopamineStyle.fill(graphics, x, top + 76, cellWidth, 2, DopamineStyle.rainbow(now, i * 0.12f));
			graphics.text(font, String.format(java.util.Locale.ROOT, "%02d", i + 1),
					x + (cellWidth - font.width("00")) / 2, top + 81, 0xFF9AA79F, true);
			DopamineStyle.text(graphics, font, corpse, x + cellWidth / 2f, top + 105, 1f, corpseColor(corpse), lapis,
					lapis, now);
		}
		DopamineStyle.text(graphics, font, corpsesKnown ? "CORPSE REELS" : "ROLLING...", left + PANEL_WIDTH / 2f,
				top + 148, 1f, DopamineStyle.GREEN, false, !corpsesKnown, now);
	}

	private static int corpseColor(String corpse) {
		return switch (corpse) {
			case "LAPIS" -> 0xFF63A9FF;
			case "UMBER" -> 0xFFE0903F;
			case "TUNGSTEN" -> 0xFFC9D2DA;
			case "VANGUARD" -> 0xFFFF7BD0;
			default -> DopamineStyle.PALE_GOLD;
		};
	}

	private static String corpseDisplay(long elapsed, int reel) {
		if (corpsesKnown && elapsed >= SPIN_MILLIS) {
			return reel < corpseResults.size() ? corpseResults.get(reel).toUpperCase(java.util.Locale.ROOT) : "NONE";
		}
		return CORPSE_TYPES[(int) (Math.max(0, elapsed) / 75 + reel) % CORPSE_TYPES.length];
	}

	private static void centered(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int color) {
		graphics.text(font, text, x - font.width(text) / 2, y, color, true);
	}
}
