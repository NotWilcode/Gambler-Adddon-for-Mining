package dev.skysurveyor.addon;

import dev.skysurveyor.addon.look.RainbowPaint;
import dev.skysurveyor.addon.ui.WheelStyle;
import dev.skysurveyor.api.look.LookAddon;
import dev.skysurveyor.api.look.LookEntryContext;
import dev.skysurveyor.looks.Buf;
import dev.skysurveyor.looks.El;

/** The rainbow candy look that matches this add-on's combo, popup and settings screens. */
public final class RainbowLook implements LookAddon {
	@Override
	public String id() {
		return "surveyor_addon_rainbow";
	}

	@Override
	public String label() {
		return "Dopamine Rush";
	}

	@Override
	public String description() {
		return "Rainbow trim, chasing lights, sparkles and a bouncy slot machine. Pure dopamine.";
	}

	@Override
	public int[] room(boolean ground) {
		return RainbowPaint.room(ground);
	}

	@Override
	public Buf paint(El element, int accent, double opacity, long time) {
		WheelStyle.noteLook(true);
		return RainbowPaint.paint(element, new RainbowPaint.Opts(accent, opacity, time));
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
		WheelStyle.noteLook(true);
		return true;
	}
}
