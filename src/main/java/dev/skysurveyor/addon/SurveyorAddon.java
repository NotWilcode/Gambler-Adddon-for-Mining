package dev.skysurveyor.addon;

import com.mojang.blaze3d.platform.InputConstants;

import dev.skysurveyor.api.look.LookAddonRegistry;
import dev.skysurveyor.addon.ui.PristineEffects;
import dev.skysurveyor.addon.ui.PristineRewardPopups;
import dev.skysurveyor.addon.ui.PristinePopupSettings;
import dev.skysurveyor.addon.ui.PristinePopupSettingsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class SurveyorAddon implements ClientModInitializer {
	private static final KeyMapping POPUP_SETTINGS_KEY = new KeyMapping("key.surveyor_addon.popup_settings",
			InputConstants.Type.KEYSYM, InputConstants.KEY_O,
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath("surveyor_addon", "main")));

	@Override
	public void onInitializeClient() {
		PristinePopupSettings.load();
		PristineEffects.init();
		LookAddonRegistry.register(new SurveyorLook());
		ClientReceiveMessageEvents.ALLOW_GAME.register(
				(message, overlay) -> PristineRewardPopups.allowMessage(message.getString()));
		HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath("surveyor_addon", "pristine_reward_popups"),
				(graphics, delta) -> PristineRewardPopups.draw(graphics, Minecraft.getInstance().font));
		KeyMappingHelper.registerKeyMapping(POPUP_SETTINGS_KEY);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (POPUP_SETTINGS_KEY.consumeClick()) {
				if (client.gui.screen() == null) client.gui.setScreen(new PristinePopupSettingsScreen(null));
			}
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> PristineEffects.flush());
	}
}
