package dev.skysurveyor.addon;

import java.lang.reflect.InvocationTargetException;

import com.mojang.blaze3d.platform.InputConstants;

import dev.skysurveyor.addon.mining.MiningChallenges;
import dev.skysurveyor.addon.mining.MiningXp;
import dev.skysurveyor.addon.mining.MiningXpBar;
import dev.skysurveyor.addon.ui.PristineEffects;
import dev.skysurveyor.addon.ui.PristinePopupSettings;
import dev.skysurveyor.addon.ui.PristinePopupSettingsScreen;
import dev.skysurveyor.addon.ui.PristineRewardPopups;
import dev.skysurveyor.addon.ui.StandaloneShaftWheel;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class SurveyorAddon implements ClientModInitializer {
	private static final KeyMapping POPUP_SETTINGS_KEY = new KeyMapping("key.surveyor_addon.popup_settings",
			InputConstants.Type.KEYSYM, InputConstants.KEY_O,
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath("surveyor_addon", "main")));

	private static boolean miningFiestaStarted = false;

	@Override
	public void onInitializeClient() {
		PristinePopupSettings.load();
		PristineEffects.init();
		// Initialize mining challenges system
		MiningChallenges.class.getName(); // Initialize static block
		initializeSurveyorIntegration();
		StandaloneShaftWheel.register();
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
			String text = message.getString();
			if (overlay) {
				MiningXp.onActionBar(text);
				// Start fiesta meter on first mining XP
				if (!miningFiestaStarted && MiningXp.totalXp() > 0) {
					MiningXpBar.startFiestaMeter();
					miningFiestaStarted = true;
				}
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
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (POPUP_SETTINGS_KEY.consumeClick()) {
				if (client.gui.screen() == null) client.gui.setScreen(new PristinePopupSettingsScreen(null));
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
		} catch (LinkageError error) {
			System.err.println("[Gambler] Incompatible Surveyor version, running standalone: " + error);
		} catch (ClassNotFoundException | NoSuchMethodException | IllegalAccessException exception) {
			throw new IllegalStateException("Could not initialize the optional Surveyor integration", exception);
		} catch (InvocationTargetException exception) {
			throw new IllegalStateException("The optional Surveyor integration failed to initialize", exception.getCause());
		}
	}
}