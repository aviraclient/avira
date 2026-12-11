package avira.modules.impl;

import avira.ui.Theme;
import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import net.minecraft.client.network.NetworkPlayerInfo;

public class PingDisplayModule extends TextModule {

    private final BooleanSetting colorByPing = bool("Color by ping", true);

    public PingDisplayModule() {
        super("Ping Display", "Shows your connection latency to the server.", true, 0.01f, 0.07f);
    }

    private int ping(boolean preview) {
        if (preview) {
            return 36;
        }
        if (mc.thePlayer == null || mc.getNetHandler() == null) {
            return -1;
        }
        NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
        return info == null ? -1 : info.getResponseTime();
    }

    @Override
    public boolean hasLiveData() {
        return ping(false) >= 0;
    }

    @Override
    protected String label() {
        return "Ping";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    @Override
    protected String value(boolean preview) {
        return ping(preview) + " ms";
    }

    @Override
    protected int valueColor(boolean preview) {
        if (!colorByPing.get()) {
            return accentColor.get();
        }
        int ping = ping(preview);
        return ping < 80 ? Theme.GOOD : ping < 160 ? Theme.WARN : Theme.BAD;
    }
}
