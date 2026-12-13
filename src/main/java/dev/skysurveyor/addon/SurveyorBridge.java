package dev.skysurveyor.addon;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

public final class SurveyorBridge {
	private static boolean installed;
	private static Supplier<Double> sessionProfit = () -> null;
	private static Function<String, String> gemstoneIcon = gemstone -> "";

	private SurveyorBridge() {
	}

	public static void install(Supplier<Double> profitSource, Function<String, String> iconSource) {
		installed = true;
		sessionProfit = Objects.requireNonNull(profitSource);
		gemstoneIcon = Objects.requireNonNull(iconSource);
	}

	public static boolean installed() {
		return installed;
	}

	public static Double sessionProfit() {
		return sessionProfit.get();
	}

	public static String gemstoneIcon(String gemstone) {
		return gemstoneIcon.apply(gemstone);
	}
}
