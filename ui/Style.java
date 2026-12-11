package avira.ui;

import avira.ClientSettings;

public final class Style {

    private Style() {
    }

    public static boolean modern() {
        return ClientSettings.get().interfaceStyle.getIndex() == 0;
    }

    public static boolean legacy() {
        return !modern();
    }
}
