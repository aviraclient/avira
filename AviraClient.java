package avira;

import avira.update.ClientUpdater;
import avira.profiles.ProfileManager;
import avira.cosmetics.CosmeticsManager;
import avira.event.EventManager;
import avira.event.EventTarget;
import avira.emotes.EmoteManager;
import avira.event.impl.EventClientTick;
import avira.modules.ModuleManager;
import avira.screens.emotes.EmoteWheelScreen;
import avira.screens.hud.HudEditorScreen;
import avira.screens.modern.ModernMenu;
import avira.ui.Style;
import avira.screens.quickplay.QuickplayScreen;
import net.minecraft.client.Minecraft;

public class AviraClient {

	public String getName = "Avira Client", getVersion = "v4.00";
	public static AviraClient getInstance = new AviraClient();
	public static Minecraft mc = Minecraft.getMinecraft();

	public String[] getClientVersion = {"1.8.9", "1.12.11", "1.21", "26.1"};

	public EventManager getEventManager;
	public ModuleManager getModuleManager;
	public CosmeticsManager getCosmeticsManager;

	public void onClientStartup() {
		getEventManager = new EventManager();
		ClientSettings.get().load();
		System.out.println("Booting " + getName + " " + getVersion);

		getModuleManager = new ModuleManager();
		getCosmeticsManager = new CosmeticsManager();
		getEventManager.register(this);
		getEventManager.register(getModuleManager);
		getEventManager.register(getCosmeticsManager);
		getEventManager.register(new WindowTweaks());
		getEventManager.register(ProfileManager.get());
		ClientUpdater.start(getVersion);
	}

	public void onClientExit() {
		System.out.println("Shutting down " + getName + " " + getVersion);

		getModuleManager.save();
		ProfileManager.get().saveActive();
		getEventManager.unregister(getModuleManager);
		getEventManager.unregister(this);
	}

	@EventTarget
	public void onTick(EventClientTick event) {
		if(mc.gameSettings.keyBindHudEditor.isPressed() && mc.currentScreen == null) {
			mc.displayGuiScreen(Style.modern() ? new ModernMenu(null, ModernMenu.Tab.MODS) : new HudEditorScreen());
		}
		if(mc.gameSettings.keyBindQuickplay.isPressed() && mc.currentScreen == null && mc.theWorld != null) {
			mc.displayGuiScreen(new QuickplayScreen());
		}
		if(mc.gameSettings.keyBindEmotes.isPressed() && mc.currentScreen == null && mc.theWorld != null) {
			mc.displayGuiScreen(new EmoteWheelScreen());
		}
		EmoteManager.tick();
	}

}
