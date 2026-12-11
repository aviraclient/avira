package avira.modules;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import avira.event.EventTarget;
import avira.event.impl.EventAttackEntity;
import avira.event.impl.EventChat;
import avira.event.impl.EventClientTick;
import avira.event.impl.EventRender2D;
import avira.event.impl.EventRender3D;
import avira.modules.settings.KeySetting;
import avira.ui.Theme;
import avira.ui.render.HudCache;
import avira.modules.impl.AnimationsModule;
import avira.modules.impl.AntiCheatModule;
import avira.modules.impl.ArmorStatusModule;
import avira.modules.impl.ArrowCounterModule;
import avira.modules.impl.AutoGGModule;
import avira.modules.impl.AutoRequeueModule;
import avira.modules.impl.BedAlertsModule;
import avira.modules.impl.BedwarsResourcesModule;
import avira.modules.impl.BedwarsStatsModule;
import avira.modules.impl.BetterChatModule;
import avira.modules.impl.BlockCounterModule;
import avira.modules.impl.BlockOverlayModule;
import avira.modules.impl.BossBarModule;
import avira.modules.impl.BowChargeModule;
import avira.modules.impl.ChatCleanerModule;
import avira.modules.impl.ClockModule;
import avira.modules.impl.ComboCounterModule;
import avira.modules.impl.CoordinatesModule;
import avira.modules.impl.CpsDisplayModule;
import avira.modules.impl.CritIndicatorModule;
import avira.modules.impl.ComboSoundsModule;
import avira.modules.impl.CrosshairModule;
import avira.modules.impl.DamageIndicatorsModule;
import avira.modules.impl.DamageTintModule;
import avira.modules.impl.DirectionHudModule;
import avira.modules.impl.DuelsStatsModule;
import avira.modules.impl.DurabilityWarningModule;
import avira.modules.impl.EffectWarningsModule;
import avira.modules.impl.FightStatsModule;
import avira.modules.impl.FpsBoostModule;
import avira.modules.impl.FpsDisplayModule;
import avira.modules.impl.FreelookModule;
import avira.modules.impl.FullbrightModule;
import avira.modules.impl.GlintColorModule;
import avira.modules.impl.GameStartAlertModule;
import avira.modules.impl.GameTimerModule;
import avira.modules.impl.HealthModule;
import avira.modules.impl.HeldItemModule;
import avira.modules.impl.HidePlayersModule;
import avira.modules.impl.HitColorModule;
import avira.modules.impl.HitParticlesModule;
import avira.modules.impl.HitSoundsModule;
import avira.modules.impl.HitFixModule;
import avira.modules.impl.HitMarkerModule;
import avira.modules.impl.HitboxesModule;
import avira.modules.impl.ItemPhysicsModule;
import avira.modules.impl.ItemPositionModule;
import avira.modules.impl.ItemTagsModule;
import avira.modules.impl.JumpCirclesModule;
import avira.modules.impl.InventoryHudModule;
import avira.modules.impl.ItemPickupsModule;
import avira.modules.impl.KeystrokesModule;
import avira.modules.impl.KillEffectsModule;
import avira.modules.impl.LowHealthWarningModule;
import avira.modules.impl.LobbyProtectionModule;
import avira.modules.impl.LyricsModule;
import avira.modules.impl.MenuBlurModule;
import avira.modules.impl.MotionBlurModule;
import avira.modules.impl.MovementTrailModule;
import avira.modules.impl.MemoryUsageModule;
import avira.modules.impl.MentionsModule;
import avira.modules.impl.NametagsModule;
import avira.modules.impl.NoHurtCamModule;
import avira.modules.impl.OverlayTweaksModule;
import avira.modules.impl.PackDisplayModule;
import avira.modules.impl.PartyAlertsModule;
import avira.modules.impl.PearlCooldownModule;
import avira.modules.impl.PingDisplayModule;
import avira.modules.impl.PlaytimeModule;
import avira.modules.impl.PotCounterModule;
import avira.modules.impl.PotionEffectsModule;
import avira.modules.impl.ProjectileTrailsModule;
import avira.modules.impl.SmoothChatModule;
import avira.modules.impl.SmoothHotbarModule;
import avira.modules.impl.PvpItemsModule;
import avira.modules.impl.ReachDisplayModule;
import avira.modules.impl.RefillReminderModule;
import avira.modules.impl.SprintHitsModule;
import avira.modules.impl.SwingSpeedModule;
import avira.modules.impl.TeamUpgradesModule;
import avira.modules.impl.SaturationModule;
import avira.modules.impl.ScoreboardModule;
import avira.modules.impl.ScreenshotCopierModule;
import avira.modules.impl.ServerAddressModule;
import avira.modules.impl.SnaplookModule;
import avira.modules.impl.SpeedModule;
import avira.modules.impl.TabPingModule;
import avira.modules.impl.TargetHudModule;
import avira.modules.impl.TimeChangerModule;
import avira.modules.impl.ToggleSprintModule;
import avira.modules.impl.TpsModule;
import avira.modules.impl.ZoomModule;
import avira.modules.impl.DiscordPresenceModule;
import avira.modules.impl.DamageTakenModule;
import avira.modules.impl.HotbarLockModule;
import avira.modules.impl.KillDeathModule;
import avira.modules.impl.TntCountdownModule;
import avira.modules.impl.UhcOverlayModule;
import avira.modules.impl.ChunkBordersModule;
import avira.modules.impl.ClearGlassModule;
import avira.modules.impl.AutoTextModule;
import avira.modules.impl.NickHiderModule;
import avira.modules.impl.WaypointsModule;
import avira.modules.impl.BreakProgressModule;
import avira.modules.impl.FrameGraphModule;
import avira.modules.impl.HitAccuracyModule;
import avira.modules.impl.LightLevelModule;
import avira.modules.impl.StopwatchModule;
import avira.modules.impl.WorldTimeModule;
import avira.modules.impl.FallWarningModule;
import avira.modules.impl.HitTimingModule;
import avira.modules.impl.KnockbackDisplayModule;
import avira.modules.impl.TargetDistanceModule;
import avira.modules.impl.VoidWarningModule;
import avira.modules.impl.AmbientParticlesModule;
import avira.modules.impl.FovChangerModule;
import avira.modules.impl.SpeedLinesModule;
import avira.modules.impl.TargetIndicatorModule;
import avira.modules.settings.Setting;
import avira.screens.hud.HudEditorScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.EnumChatFormatting;

public class ModuleManager {

    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<Module> modules = new ArrayList<Module>();
    private final Map<Class<?>, Module> byClass = new HashMap<Class<?>, Module>();
    private List<HudModule> hudModules;
    private final File file;

    public ModuleManager() {
        add(Category.HUD, new ArmorStatusModule());
        add(Category.HUD, new ClockModule());
        add(Category.HUD, new CoordinatesModule());
        add(Category.HUD, new CpsDisplayModule());
        add(Category.HUD, new DirectionHudModule());
        add(Category.HUD, new FpsDisplayModule());
        add(Category.HUD, new HealthModule());
        add(Category.HUD, new HeldItemModule());
        add(Category.HUD, new InventoryHudModule());
        add(Category.HUD, new ItemPickupsModule());
        add(Category.HUD, new KeystrokesModule());
        add(Category.HUD, new MemoryUsageModule());
        add(Category.HUD, new PackDisplayModule());
        add(Category.HUD, new PingDisplayModule());
        add(Category.HUD, new PlaytimeModule());
        add(Category.HUD, new PotionEffectsModule());
        add(Category.HUD, new SaturationModule());
        add(Category.HUD, new ScoreboardModule());
        add(Category.HUD, new ServerAddressModule());
        add(Category.HUD, new SpeedModule());
        add(Category.HUD, new TpsModule());
        add(Category.HUD, new BreakProgressModule());
        add(Category.HUD, new FrameGraphModule());
        add(Category.HUD, new HitAccuracyModule());
        add(Category.HUD, new LightLevelModule());
        add(Category.HUD, new StopwatchModule());
        add(Category.HUD, new WorldTimeModule());

        add(Category.PVP, new AntiCheatModule());
        add(Category.PVP, new ArrowCounterModule());
        add(Category.PVP, new BowChargeModule());
        add(Category.PVP, new ComboCounterModule());
        add(Category.PVP, new CritIndicatorModule());
        add(Category.PVP, new ComboSoundsModule());
        add(Category.PVP, new CrosshairModule());
        add(Category.PVP, new DamageIndicatorsModule());
        add(Category.PVP, new DamageTintModule());
        add(Category.PVP, new DurabilityWarningModule());
        add(Category.PVP, new EffectWarningsModule());
        add(Category.PVP, new FightStatsModule());
        add(Category.PVP, new HitboxesModule());
        add(Category.PVP, new HitFixModule());
        add(Category.PVP, new HitMarkerModule());
        add(Category.PVP, new HitColorModule());
        add(Category.PVP, new HitParticlesModule());
        add(Category.PVP, new HitSoundsModule());
        add(Category.PVP, new KillEffectsModule());
        add(Category.PVP, new LowHealthWarningModule());
        add(Category.PVP, new NoHurtCamModule());
        add(Category.PVP, new PearlCooldownModule());
        add(Category.PVP, new PotCounterModule());
        add(Category.PVP, new PvpItemsModule());
        add(Category.PVP, new ReachDisplayModule());
        add(Category.PVP, new RefillReminderModule());
        add(Category.PVP, new SprintHitsModule());
        add(Category.PVP, new TargetHudModule());
        add(Category.PVP, new FallWarningModule());
        add(Category.PVP, new HitTimingModule());
        add(Category.PVP, new KnockbackDisplayModule());
        add(Category.PVP, new TargetDistanceModule());
        add(Category.PVP, new VoidWarningModule());
        add(Category.PVP, new DamageTakenModule());
        add(Category.PVP, new HotbarLockModule());
        add(Category.PVP, new KillDeathModule());
        add(Category.PVP, new TntCountdownModule());
        add(Category.PVP, new UhcOverlayModule());

        add(Category.BEDWARS, new BedAlertsModule());
        add(Category.BEDWARS, new BedwarsResourcesModule());
        add(Category.BEDWARS, new BedwarsStatsModule());
        add(Category.BEDWARS, new BlockCounterModule());
        add(Category.BEDWARS, new TeamUpgradesModule());

        add(Category.SERVERS, new AutoGGModule());
        add(Category.SERVERS, new AutoRequeueModule());
        add(Category.SERVERS, new BossBarModule());
        add(Category.SERVERS, new ChatCleanerModule());
        add(Category.SERVERS, new DuelsStatsModule());
        add(Category.SERVERS, new GameStartAlertModule());
        add(Category.SERVERS, new GameTimerModule());
        add(Category.SERVERS, new HidePlayersModule());
        add(Category.SERVERS, new LobbyProtectionModule());
        add(Category.SERVERS, new PartyAlertsModule());

        add(Category.VISUAL, new AnimationsModule());
        add(Category.VISUAL, new BlockOverlayModule());
        add(Category.VISUAL, new FullbrightModule());
        add(Category.VISUAL, new GlintColorModule());
        add(Category.VISUAL, new ItemPhysicsModule());
        add(Category.VISUAL, new ItemPositionModule());
        add(Category.VISUAL, new ItemTagsModule());
        add(Category.VISUAL, new JumpCirclesModule());
        add(Category.VISUAL, new LyricsModule());
        add(Category.VISUAL, new MenuBlurModule());
        add(Category.VISUAL, new MotionBlurModule());
        add(Category.VISUAL, new MovementTrailModule());
        add(Category.VISUAL, new NametagsModule());
        add(Category.VISUAL, new OverlayTweaksModule());
        add(Category.VISUAL, new ProjectileTrailsModule());
        add(Category.VISUAL, new SmoothChatModule());
        add(Category.VISUAL, new SmoothHotbarModule());
        add(Category.VISUAL, new SwingSpeedModule());
        add(Category.VISUAL, new TimeChangerModule());
        add(Category.VISUAL, new AmbientParticlesModule());
        add(Category.VISUAL, new FovChangerModule());
        add(Category.VISUAL, new SpeedLinesModule());
        add(Category.VISUAL, new TargetIndicatorModule());
        add(Category.VISUAL, new ChunkBordersModule());
        add(Category.VISUAL, new ClearGlassModule());

        add(Category.UTILITY, new BetterChatModule());
        add(Category.UTILITY, new FpsBoostModule());
        add(Category.UTILITY, new FreelookModule());
        add(Category.UTILITY, new MentionsModule());
        add(Category.UTILITY, new ScreenshotCopierModule());
        add(Category.UTILITY, new SnaplookModule());
        add(Category.UTILITY, new TabPingModule());
        add(Category.UTILITY, new ToggleSprintModule());
        add(Category.UTILITY, new ZoomModule());
        add(Category.UTILITY, new DiscordPresenceModule());
        add(Category.UTILITY, new AutoTextModule());
        add(Category.UTILITY, new NickHiderModule());
        add(Category.UTILITY, new WaypointsModule());
        file = new File(new File(mc.mcDataDir, "avira"), "modules.json");
        load();
    }

    private void add(Category category, Module module) {
        module.setCategory(category);
        module.addToggleKey();
        modules.add(module);
        byClass.put(module.getClass(), module);
    }

    public <T extends Module> T get(Class<T> type) {
        return type.cast(byClass.get(type));
    }

    public List<Module> getModules() {
        return Collections.unmodifiableList(modules);
    }

    public List<HudModule> getHudModules() {
        if (hudModules == null) {
            List<HudModule> list = new ArrayList<HudModule>();
            for (Module module : modules) {
                if (module instanceof HudModule) {
                    list.add((HudModule) module);
                }
            }
            hudModules = Collections.unmodifiableList(list);
        }
        return hudModules;
    }

    @EventTarget
    public void onTick(EventClientTick event) {
        boolean inGame = mc.currentScreen == null;
        for (Module module : modules) {
            KeySetting key = module.getToggleKey();
            if (key != null && key.pressed() && inGame) {
                module.toggle();
                Toasts.show(module.getName().toUpperCase(Locale.ROOT), module.isEnabled() ? "Turned on" : "Turned off",
                        module.isEnabled() ? Theme.ACCENT : 0xFF9A9AA5, 1400L);
            }
            if (module.isEnabled()) {
                module.onTick();
            }
        }
    }

    @EventTarget
    public void onAttack(EventAttackEntity event) {
        Combat.attacked(event.getTarget());
        for (Module module : modules) {
            if (module.isEnabled()) {
                module.onAttack(event.getTarget());
            }
        }
    }

    @EventTarget
    public void onChat(EventChat event) {
        String text = EnumChatFormatting.getTextWithoutFormattingCodes(event.getMessage().getUnformattedText());
        for (Module module : modules) {
            if (module.isEnabled()) {
                module.onChat(text);
            }
        }
    }

    @EventTarget
    public void onRender3D(EventRender3D event) {
        for (Module module : modules) {
            if (module.isEnabled()) {
                module.onRender3D(event.getPartialTicks());
            }
        }
    }

    @EventTarget
    public void onRender(EventRender2D event) {
        Cps.update();
        ScaledResolution resolution = new ScaledResolution(mc);
        for (Module module : modules) {
            if (module.isEnabled()) {
                module.onRender2D(resolution.getScaledWidth(), resolution.getScaledHeight(), event.getPartialTicks());
            }
        }
        Toasts.render(resolution.getScaledWidth(), resolution.getScaledHeight());
        if (mc.currentScreen instanceof HudEditorScreen) {
            HudCache.invalidate();
            return;
        }
        HudModule.nextFrame();
        if (HudCache.begin()) {
            List<HudModule> hud = getHudModules();
            for (int i = 0; i < hud.size(); i++) {
                HudModule module = hud.get(i);
                if (module.isEnabled()) {
                    module.draw(resolution.getScaledWidth(), resolution.getScaledHeight(), false);
                }
            }
        }
        HudCache.end(resolution.getScaledWidth(), resolution.getScaledHeight());
    }

    public JsonObject snapshot() {
        JsonObject root = new JsonObject();
        for (Module module : modules) {
            JsonObject entry = new JsonObject();
            entry.addProperty("enabled", module.isEnabled());
            entry.addProperty("favorite", module.isFavorite());
            if (module instanceof HudModule) {
                HudModule hud = (HudModule) module;
                entry.addProperty("x", hud.getX());
                entry.addProperty("y", hud.getY());
                entry.addProperty("scale", hud.getScale());
            }
            JsonObject settings = new JsonObject();
            for (Setting setting : module.getSettings()) {
                settings.add(setting.getName(), setting.save());
            }
            entry.add("settings", settings);
            root.add(module.getName(), entry);
        }
        return root;
    }

    public void apply(JsonObject root) {
        for (Module module : modules) {
            JsonElement element = root.get(module.getName());
            if (element == null || !element.isJsonObject()) {
                continue;
            }
            JsonObject entry = element.getAsJsonObject();
            if (entry.has("enabled")) {
                module.setEnabled(entry.get("enabled").getAsBoolean());
            }
            if (entry.has("favorite")) {
                module.setFavorite(entry.get("favorite").getAsBoolean());
            }
            if (module instanceof HudModule && entry.has("x") && entry.has("y")) {
                HudModule hud = (HudModule) module;
                hud.setPosition(entry.get("x").getAsFloat(), entry.get("y").getAsFloat());
                if (entry.has("scale")) {
                    hud.setScale(entry.get("scale").getAsFloat());
                }
            }
            JsonObject settings = entry.has("settings") ? entry.getAsJsonObject("settings") : new JsonObject();
            for (Setting setting : module.getSettings()) {
                if (settings.has(setting.getName())) {
                    setting.load(settings.get(setting.getName()));
                }
            }
        }
    }

    public void save() {
        file.getParentFile().mkdirs();
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            new GsonBuilder().setPrettyPrinting().create().toJson(snapshot(), writer);
        } catch (Exception e) {
            System.err.println("Avira: couldn't save " + file + ": " + e);
        }
    }

    private void load() {
        if (!file.isFile()) {
            return;
        }
        try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            apply(new JsonParser().parse(reader).getAsJsonObject());
        } catch (Exception e) {
            System.err.println("Avira: couldn't read " + file + ", using defaults: " + e);
        }
    }
}
