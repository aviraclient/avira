package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

public class ClearGlassModule extends Module {

    private final BooleanSetting stained = bool("Stained glass too", false);
    private final BooleanSetting panes = bool("Glass panes too", true);

    private String applied = "";

    public ClearGlassModule() {
        super("Clear Glass", "Makes glass invisible so you can see through windows clearly.", false);
    }

    public boolean hides(Block block) {
        if (block == Blocks.glass) {
            return true;
        }
        if (stained.get() && block == Blocks.stained_glass) {
            return true;
        }
        if (!panes.get()) {
            return false;
        }
        return block == Blocks.glass_pane || (stained.get() && block == Blocks.stained_glass_pane);
    }

    private void reload() {
        if (mc.renderGlobal != null && mc.theWorld != null) {
            mc.renderGlobal.loadRenderers();
        }
    }

    @Override
    protected void onEnable() {
        applied = state();
        reload();
    }

    @Override
    protected void onDisable() {
        applied = "";
        reload();
    }

    private String state() {
        return stained.get() + "," + panes.get();
    }

    @Override
    public void onTick() {
        String now = state();
        if (!now.equals(applied)) {
            applied = now;
            reload();
        }
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.named("visibility_off"), centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
