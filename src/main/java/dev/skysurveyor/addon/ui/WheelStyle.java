package dev.skysurveyor.addon.ui;

import dev.skysurveyor.addon.ui.PristinePopupSettings.WheelChoice;

/** Decides whether the shaft-entry slot machine is drawn in the Dopamine Rush or the Gambler style. */
public final class WheelStyle {
	// The look that most recently painted or drew an entry title is the one Surveyor has selected.
	private static volatile boolean activeLookIsDopamine = true;

	private WheelStyle() {
	}

	/** Called by each look whenever Surveyor asks it to paint, so AUTO can follow the selected look. */
	public static void noteLook(boolean dopamine) {
		activeLookIsDopamine = dopamine;
	}

	/** Slot machine drawn through Surveyor's look system. */
	static boolean dopamine() {
		return dopamine(PristinePopupSettings.wheelChoice(), activeLookIsDopamine);
	}

	/** The standalone wheel has no look to follow, so AUTO uses the mod's own rainbow style. */
	static boolean standaloneDopamine() {
		return PristinePopupSettings.wheelChoice() != WheelChoice.GAMBLER;
	}

	static boolean dopamine(WheelChoice choice, boolean activeLookDopamine) {
		return switch (choice) {
			case GAMBLER -> false;
			case DOPAMINE -> true;
			case AUTO -> activeLookDopamine;
		};
	}
}
