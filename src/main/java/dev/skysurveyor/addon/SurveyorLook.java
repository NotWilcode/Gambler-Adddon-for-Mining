package dev.skysurveyor.addon;

import dev.skysurveyor.api.look.LookAddon;
import dev.skysurveyor.api.look.LookEntryContext;
import dev.skysurveyor.addon.look.SurveyorPaint;
import dev.skysurveyor.addon.ui.ShaftEntryOverlay;
import dev.skysurveyor.looks.Buf;
import dev.skysurveyor.looks.El;

public final class SurveyorLook implements LookAddon {
	@Override
	public String id() {
		return "surveyor_addon";
	}

	@Override
	public String label() {
		return "Surveyor";
	}

	@Override
	public String description() {
		return "A green-and-gold look with animated shaft-entry details.";
	}

	@Override
	public int[] room(boolean ground) {
		return SurveyorPaint.room(ground);
	}

	@Override
	public Buf paint(El element, int accent, double opacity, long time) {
		return SurveyorPaint.paint(element, new SurveyorPaint.Opts(accent, opacity, time));
	}

	@Override
	public long entryFadeInMillis() {
		return 60;
	}

	@Override
	public long entryFadeOutMillis() {
		return 120;
	}

	@Override
	public boolean drawEntryTitle(LookEntryContext context) {
		ShaftEntryOverlay.draw(context);
		return true;
	}
}
