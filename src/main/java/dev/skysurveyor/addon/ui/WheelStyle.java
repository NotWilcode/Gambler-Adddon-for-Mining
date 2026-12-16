package dev.skysurveyor.addon.ui;

import dev.skysurveyor.addon.ui.PristinePopupSettings.LookChoice;
import dev.skysurveyor.addon.ui.PristinePopupSettings.WheelChoice;

/** Decides whether the shaft-entry slot machine is drawn in the Dopamine Rush or the Gambler style. */
public final class WheelStyle {
	private WheelStyle() {
	}

	/** Slot machine drawn over Surveyor's HUD. AUTO follows the look Gambler paints over Surveyor. */
	static boolean dopamine() {
		return dopamine(PristinePopupSettings.wheelChoice(), lookIsDopamine(PristinePopupSettings.lookChoice()));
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

	/** Only the Gambler look is the casino style. Surveyor's own look keeps the rainbow wheel, as it always did. */
	static boolean lookIsDopamine(LookChoice look) {
		return look != LookChoice.GAMBLER;
	}
}
