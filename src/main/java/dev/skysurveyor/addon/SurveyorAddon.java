package dev.skysurveyor.addon;

import java.lang.reflect.InvocationTargetException;

import com.mojang.blaze3d.platform.InputConstants;

import dev.skysurveyor.addon.mining.MiningXp;
import dev.skysurveyor.addon.mining.MiningXpBar;
import dev.skysurveyor.addon.ui.PristineEffects;
import dev.skysurveyor.addon.ui.PristineRewardPopups;
import dev.skysurveyor.addon.ui.PristinePopupSettings;
import dev.skysurveyor.addon.ui.PristinePopupSettingsScreen;
import dev.skysurveyor.addon.ui.StandaloneShaftWheel;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SurveyorAddon implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("surveyor-addon");
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category
			.register(Identifier.fromNamespaceAndPath("surveyor_addon", "main"));
	private static final KeyMapping POPUP_SETTINGS_KEY = new KeyMapping("key.surveyor_addon.popup_settings",
			InputConstants.Type.KEYSYM, InputConstants.KEY_O,
			CATEGORY);

	private static final KeyMapping ZEN_KEY = new KeyMapping("key.surveyor_addon.zen", InputConstants.Type.KEYSYM,
			InputConstants.KEY_K, CATEGORY);

	@Override
	public void onInitializeClient() {
		PristinePopupSettings.load();
		PristineEffects.init();
		initializeSurveyorIntegration();
		StandaloneShaftWheel.register();
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
			String text = message.getString();
			if (overlay) {
				MiningXp.onActionBar(text);
				return true;
			}
			return PristineRewardPopups.allowMessage(text);
		});
		MiningXp.load();
		HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath("surveyor_addon", "mining_xp_bar"),
				(graphics, delta) -> MiningXpBar.draw(graphics, Minecraft.getInstance().font));
		HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath("surveyor_addon", "pristine_reward_popups"),
				(graphics, delta) -> PristineRewardPopups.draw(graphics, Minecraft.getInstance().font));
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> MiningXp.saveIfDirty());
		KeyMappingHelper.registerKeyMapping(POPUP_SETTINGS_KEY);
		KeyMappingHelper.registerKeyMapping(ZEN_KEY);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (POPUP_SETTINGS_KEY.consumeClick()) {
				if (client.gui.screen() == null) client.gui.setScreen(new PristinePopupSettingsScreen(null));
			}
			while (ZEN_KEY.consumeClick()) {
				PristinePopupSettings.toggleZen();
				PristinePopupSettings.save();
			}
			if (client.level != null && client.level.getGameTime() % 600 == 0) MiningXp.saveIfDirty();
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> PristineEffects.flush());
	}

	private static void initializeSurveyorIntegration() {
		if (!FabricLoader.getInstance().isModLoaded("skysurveyor")) return;
		try {
			Class<?> integration = Class.forName("dev.skysurveyor.addon.SurveyorIntegration");
			integration.getMethod("initialize").invoke(null);
		} catch (ReflectiveOperationException | LinkageError exception) {
			Throwable cause = exception instanceof InvocationTargetException && exception.getCause() != null
					? exception.getCause()
					: exception;
			LOGGER.warn("Could not initialize the optional Surveyor integration; continuing without it", cause);
		}
	}
}