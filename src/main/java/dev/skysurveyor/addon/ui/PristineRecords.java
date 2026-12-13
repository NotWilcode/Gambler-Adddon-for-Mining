package dev.skysurveyor.addon.ui;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

// Personal bests. The offer methods return true only when an EXISTING record is beaten,
// so the very first proc never shouts "NEW RECORD!".
final class PristineRecords {
	private int bestProc;
	private String bestProcGem = "";
	private int bestCombo;
	private double bestCoinsPerHour;
	private long totalPristines;

	int bestProc() {
		return bestProc;
	}

	String bestProcGem() {
		return bestProcGem;
	}

	int bestCombo() {
		return bestCombo;
	}

	double bestCoinsPerHour() {
		return bestCoinsPerHour;
	}

	long totalPristines() {
		return totalPristines;
	}

	boolean offerProc(String gemstone, int amount) {
		if (amount <= bestProc) return false;
		boolean beaten = bestProc > 0;
		bestProc = amount;
		bestProcGem = gemstone;
		return beaten;
	}

	boolean offerCombo(int combo) {
		if (combo < 2 || combo <= bestCombo) return false;
		boolean beaten = bestCombo > 0;
		bestCombo = combo;
		return beaten;
	}

	boolean offerCoinsPerHour(double value) {
		if (!Double.isFinite(value) || value <= 0 || value <= bestCoinsPerHour) return false;
		boolean beaten = bestCoinsPerHour > 0;
		bestCoinsPerHour = value;
		return beaten;
	}

	long recordPristine() {
		return ++totalPristines;
	}

	Properties toProperties() {
		Properties properties = new Properties();
		properties.setProperty("bestProc", Integer.toString(bestProc));
		properties.setProperty("bestProcGem", bestProcGem);
		properties.setProperty("bestCombo", Integer.toString(bestCombo));
		properties.setProperty("bestCoinsPerHour", Double.toString(bestCoinsPerHour));
		properties.setProperty("totalPristines", Long.toString(totalPristines));
		return properties;
	}

	static PristineRecords fromProperties(Properties properties) {
		PristineRecords records = new PristineRecords();
		records.bestProc = (int) Math.max(0, parseLong(properties.getProperty("bestProc")));
		records.bestProcGem = properties.getProperty("bestProcGem", "");
		records.bestCombo = (int) Math.max(0, parseLong(properties.getProperty("bestCombo")));
		records.bestCoinsPerHour = parseDouble(properties.getProperty("bestCoinsPerHour"));
		records.totalPristines = Math.max(0, parseLong(properties.getProperty("totalPristines")));
		return records;
	}

	static PristineRecords load(Path file) throws IOException {
		Properties properties = new Properties();
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			properties.load(reader);
		}
		return fromProperties(properties);
	}

	void save(Path file) throws IOException {
		Files.createDirectories(file.getParent());
		try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
			toProperties().store(writer, "Surveyor add-on records");
		}
	}

	private static long parseLong(String value) {
		if (value == null) return 0;
		try {
			return Long.parseLong(value.trim());
		} catch (NumberFormatException exception) {
			return 0;
		}
	}

	private static double parseDouble(String value) {
		if (value == null) return 0;
		try {
			double parsed = Double.parseDouble(value.trim());
			return Double.isFinite(parsed) && parsed > 0 ? parsed : 0;
		} catch (NumberFormatException exception) {
			return 0;
		}
	}
}
