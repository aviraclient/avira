package avira.modules.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import avira.modules.ServerMessages;
import avira.modules.TextModule;
import net.minecraft.world.World;

public class TeamUpgradesModule extends TextModule {

    private static final String[][] UPGRADES = {
        { "Sharpened Swords", "Sharpness" }, { "Reinforced Armor", "Protection" }, { "Maniac Miner", "Haste" },
        { "Iron Forge", "Forge" }, { "Golden Forge", "Forge" }, { "Emerald Forge", "Forge" }, { "Molten Forge", "Forge" },
        { "Heal Pool", "Heal Pool" }, { "Dragon Buff", "Dragons" }, { "Cushioned Boots", "Feather Falling" },
    };
    private static final String[] TRAPS = { "It's a Trap", "Counter-Offensive Trap", "Alarm Trap", "Miner Fatigue Trap" };

    private final Map<String, String> owned = new LinkedHashMap<String, String>();
    private int traps;
    private World world;

    public TeamUpgradesModule() {
        super("Team Upgrades", "Tracks your Bed Wars team upgrades and traps.", false, 0.84f, 0.42f);
    }

    @Override
    public void onTick() {
        if (mc.theWorld != world) {
            world = mc.theWorld;
            reset();
        }
    }

    private void reset() {
        owned.clear();
        traps = 0;
    }

    @Override
    public void onChat(String text) {
        String t = text.trim();
        if (ServerMessages.isGameStart(t)) {
            reset();
            return;
        }
        String lower = t.toLowerCase(Locale.ROOT);
        if (lower.contains("trap") && (lower.contains("set off") || lower.contains("triggered"))) {
            traps = Math.max(0, traps - 1);
            return;
        }
        int at = t.indexOf(" purchased ");
        if (at <= 0 || t.startsWith("You purchased") || ServerMessages.isChat(t)) {
            return;
        }
        String item = t.substring(at + " purchased ".length()).trim();
        for (String trap : TRAPS) {
            if (item.startsWith(trap)) {
                traps++;
                return;
            }
        }
        for (String[] upgrade : UPGRADES) {
            if (item.startsWith(upgrade[0])) {
                String rest = item.substring(upgrade[0].length()).trim();
                String value = upgrade[1].equals("Forge") ? upgrade[0].replace(" Forge", "") : rest.isEmpty() ? "On" : rest;
                owned.put(upgrade[1], value);
                return;
            }
        }
    }

    @Override
    public boolean hasLiveData() {
        return !owned.isEmpty() || traps > 0;
    }

    @Override
    protected List<String[]> entries(boolean preview) {
        List<String[]> rows = new ArrayList<String[]>();
        if (preview) {
            rows.add(new String[] { "Sharpness", "On" });
            rows.add(new String[] { "Protection", "II" });
            rows.add(new String[] { "Forge", "Golden" });
            rows.add(new String[] { "Traps", "1" });
            return rows;
        }
        for (Map.Entry<String, String> entry : owned.entrySet()) {
            rows.add(new String[] { entry.getKey(), entry.getValue() });
        }
        if (traps > 0) {
            rows.add(new String[] { "Traps", String.valueOf(traps) });
        }
        return rows;
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }
}
