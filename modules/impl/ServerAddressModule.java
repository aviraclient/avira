package avira.modules.impl;

import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;

public class ServerAddressModule extends TextModule {

    private final BooleanSetting showInSingleplayer = bool("Show in singleplayer", true);

    public ServerAddressModule() {
        super("Server Address", "Shows the address of the server you are on.", false, 0.86f, 0.3f);
        showLabel.set(false);
    }

    @Override
    public boolean hasLiveData() {
        if (mc.theWorld == null) {
            return false;
        }
        return mc.getCurrentServerData() != null || showInSingleplayer.get();
    }

    @Override
    protected String label() {
        return "Server";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    @Override
    protected String value(boolean preview) {
        if (preview) {
            return "play.aviraclient.net";
        }
        return mc.getCurrentServerData() != null ? mc.getCurrentServerData().serverIP : "Singleplayer";
    }
}
