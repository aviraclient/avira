package avira.hooks;

import org.lwjgl.opengl.GL11;

import avira.AviraClient;
import avira.ClientSettings;
import avira.WindowTweaks;
import avira.cosmetics.ClothCape;
import avira.cosmetics.CosmeticsManager;
import avira.emotes.EmoteManager;
import avira.emotes.LimbBender;
import avira.modules.Module;
import avira.modules.ModuleManager;
import avira.modules.impl.AnimationsModule;
import avira.modules.impl.AntiCheatModule;
import avira.modules.impl.BetterChatModule;
import avira.modules.impl.BlockOverlayModule;
import avira.modules.impl.BossBarModule;
import avira.modules.impl.ChatCleanerModule;
import avira.modules.impl.CrosshairModule;
import avira.modules.impl.FpsBoostModule;
import avira.modules.impl.FreelookModule;
import avira.modules.impl.GlintColorModule;
import avira.modules.impl.HidePlayersModule;
import avira.modules.impl.HitColorModule;
import avira.modules.impl.HitFixModule;
import avira.modules.impl.HitboxesModule;
import avira.modules.impl.ItemPhysicsModule;
import avira.modules.impl.LobbyProtectionModule;
import avira.modules.impl.ItemPositionModule;
import avira.modules.impl.NametagsModule;
import avira.modules.impl.NoHurtCamModule;
import avira.modules.impl.OverlayTweaksModule;
import avira.modules.impl.ScoreboardModule;
import avira.modules.impl.SmoothChatModule;
import avira.modules.impl.SmoothHotbarModule;
import avira.modules.impl.SwingSpeedModule;
import avira.modules.impl.TabPingModule;
import avira.modules.impl.TimeChangerModule;
import avira.modules.impl.TpsModule;
import avira.modules.impl.FovChangerModule;
import avira.modules.impl.ZoomModule;
import avira.modules.impl.ClearGlassModule;
import avira.modules.impl.HotbarLockModule;
import avira.modules.impl.NickHiderModule;
import avira.modules.impl.UhcOverlayModule;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.EnumAction;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public final class ClientHooks {

    private static final float[] VANILLA_HURT_COLOR = { 1f, 0f, 0f, 0.3f };

    private static boolean worldRendering;

    private ClientHooks() {
    }

    private static <T extends Module> T enabled(Class<T> type) {
        ModuleManager modules = AviraClient.getInstance.getModuleManager;
        T module = modules == null ? null : modules.get(type);
        return module != null && module.isEnabled() ? module : null;
    }

    public static boolean replacesOptifineZoom() {
        return enabled(ZoomModule.class) != null;
    }

    public static float modifyFov(float fov) {
        ZoomModule zoom = enabled(ZoomModule.class);
        return zoom == null ? fov : zoom.apply(fov);
    }

    public static float fovModifier(float vanilla, AbstractClientPlayer player) {
        FovChangerModule fov = enabled(FovChangerModule.class);
        return fov == null ? vanilla : fov.apply(vanilla, player);
    }

    public static void turn(EntityPlayerSP player, float yaw, float pitch) {
        ZoomModule zoom = enabled(ZoomModule.class);
        if (zoom != null) {
            float factor = zoom.sensitivityFactor();
            yaw *= factor;
            pitch *= factor;
        }
        FreelookModule freelook = enabled(FreelookModule.class);
        if (freelook == null || !freelook.turn(yaw, pitch)) {
            player.setAngles(yaw, pitch);
        }
    }

    public static void beginCamera(Entity viewer) {
        if (EmoteManager.beginCamera(viewer)) {
            return;
        }
        FreelookModule freelook = enabled(FreelookModule.class);
        if (freelook != null) {
            freelook.beginCamera(viewer);
        }
    }

    public static void endCamera(Entity viewer) {
        EmoteManager.endCamera(viewer);
        FreelookModule freelook = enabled(FreelookModule.class);
        if (freelook != null) {
            freelook.endCamera(viewer);
        }
    }

    public static float hurtCameraStrength() {
        NoHurtCamModule module = enabled(NoHurtCamModule.class);
        return module == null ? 1f : module.strength();
    }

    public static boolean onScroll(int wheel) {
        ZoomModule zoom = enabled(ZoomModule.class);
        if (zoom != null && zoom.onScroll(wheel)) {
            return true;
        }
        HotbarLockModule lock = enabled(HotbarLockModule.class);
        return lock != null && lock.blocksScroll();
    }

    public static boolean hideBlock(Block block) {
        ClearGlassModule glass = enabled(ClearGlassModule.class);
        return glass != null && glass.hides(block);
    }

    public static void scaleDroppedItem(ItemStack stack) {
        UhcOverlayModule uhc = enabled(UhcOverlayModule.class);
        if (uhc != null) {
            float scale = uhc.scale(stack);
            if (scale != 1f) {
                GlStateManager.scale(scale, scale, scale);
            }
        }
    }

    public static String nick(String text) {
        NickHiderModule nick = enabled(NickHiderModule.class);
        return nick == null || text == null ? text : nick.apply(text);
    }

    public static boolean hideOwnSkin(AbstractClientPlayer player) {
        NickHiderModule nick = enabled(NickHiderModule.class);
        return nick != null && nick.hidesSkin(player);
    }

    public static void usingItemTick() {
        AnimationsModule animations = enabled(AnimationsModule.class);
        if (animations != null) {
            animations.usingItemTick();
        }
    }

    public static float useSwing(EnumAction action, float swingProgress) {
        AnimationsModule animations = enabled(AnimationsModule.class);
        return animations != null && animations.swingsWhileUsing(action) ? swingProgress : 0f;
    }

    public static boolean armorHurtFlash() {
        AnimationsModule animations = enabled(AnimationsModule.class);
        return animations != null && animations.armorHurtFlash();
    }

    public static float[] hurtColor() {
        HitColorModule module = enabled(HitColorModule.class);
        return module == null ? VANILLA_HURT_COLOR : module.color();
    }

    public static void worldRendering(boolean rendering) {
        worldRendering = rendering;
    }

    public static boolean showOwnNametag() {
        NametagsModule module = enabled(NametagsModule.class);
        return module != null && module.showOwn() && worldRendering && Minecraft.getMinecraft().gameSettings.thirdPersonView > 0;
    }

    public static boolean renderClothCape(AbstractClientPlayer player, float partialTicks) {
        CosmeticsManager cosmetics = AviraClient.getInstance.getCosmeticsManager;
        if (cosmetics == null || !cosmetics.isClothCape() || cosmetics.getEquippedCape() == null || player != Minecraft.getMinecraft().thePlayer) {
            return false;
        }
        ClothCape.render(player, partialTicks);
        return true;
    }

    public static void onSwingPacket(Entity entity) {
        AntiCheatModule module = enabled(AntiCheatModule.class);
        if (module != null) {
            module.onSwingPacket(entity);
        }
    }

    public static void onHurtPacket(Entity entity) {
        AntiCheatModule module = enabled(AntiCheatModule.class);
        if (module != null) {
            module.onHurtPacket(entity);
        }
    }

    public static void poseModel(ModelBiped model, Entity entity) {
        EmoteManager.poseModel(model, entity);
    }

    public static double cameraDistance(double distance) {
        return distance * EmoteManager.cameraDistanceScale();
    }

    public static void finishModel(ModelBiped model, float scale) {
        LimbBender.finish(model, scale);
    }

    public static void bendHeldItem(float scale) {
        LimbBender.bendHeldItem(scale);
    }

    public static void emoteRoot(Entity entity) {
        EmoteManager.transformRoot(entity);
    }

    public static boolean customNametags() {
        NametagsModule module = enabled(NametagsModule.class);
        return module != null && module.custom();
    }

    public static boolean drawNametag(Entity entity, String text, double x, double y, double z, int maxDistance, RenderManager renderManager) {
        NametagsModule module = enabled(NametagsModule.class);
        return module != null && module.draw(entity, text, x, y, z, maxDistance, renderManager);
    }

    public static boolean forceHitbox(Entity entity) {
        HitboxesModule module = enabled(HitboxesModule.class);
        return module != null && module.shows(entity);
    }

    public static boolean drawHitbox(Entity entity, double x, double y, double z, float partialTicks) {
        HitboxesModule module = enabled(HitboxesModule.class);
        return module != null && module.draw(entity, x, y, z, partialTicks);
    }

    public static boolean hideFire() {
        OverlayTweaksModule module = enabled(OverlayTweaksModule.class);
        return module != null && module.hideFire();
    }

    public static float fireOffset() {
        OverlayTweaksModule module = enabled(OverlayTweaksModule.class);
        return module == null ? 0f : module.fireOffset();
    }

    public static boolean hidePumpkin() {
        OverlayTweaksModule module = enabled(OverlayTweaksModule.class);
        return module != null && module.hidePumpkin();
    }

    public static boolean hideWaterOverlay() {
        OverlayTweaksModule module = enabled(OverlayTweaksModule.class);
        return module != null && module.hideWater();
    }

    public static boolean hideVignette() {
        OverlayTweaksModule module = enabled(OverlayTweaksModule.class);
        return module != null && module.hideVignette();
    }

    public static String nametag(EntityLivingBase entity, String name) {
        NametagsModule module = enabled(NametagsModule.class);
        return module == null ? name : module.decorate(entity, name);
    }

    public static boolean drawCrosshair(int screenWidth, int screenHeight) {
        CrosshairModule module = enabled(CrosshairModule.class);
        if (module == null) {
            return false;
        }
        module.draw(screenWidth, screenHeight);
        return true;
    }

    public static boolean replaceScoreboard(ScoreObjective objective) {
        ModuleManager modules = AviraClient.getInstance.getModuleManager;
        ScoreboardModule module = modules == null ? null : modules.get(ScoreboardModule.class);
        if (module == null) {
            return false;
        }
        module.setObjective(objective);
        return module.isEnabled();
    }

    public static void selectionBoxStyle() {
        BlockOverlayModule module = enabled(BlockOverlayModule.class);
        if (module == null) {
            GlStateManager.color(0f, 0f, 0f, 0.4f);
            GL11.glLineWidth(2f);
        } else {
            module.applyOutlineStyle();
        }
    }

    public static void selectionBoxFill(AxisAlignedBB box) {
        BlockOverlayModule module = enabled(BlockOverlayModule.class);
        if (module != null) {
            module.fill(box);
        }
    }

    public static boolean hideChatMessage(IChatComponent message) {
        ChatCleanerModule module = enabled(ChatCleanerModule.class);
        return module != null && message != null && module.hides(EnumChatFormatting.getTextWithoutFormattingCodes(message.getUnformattedText()));
    }

    public static boolean printChat(IChatComponent message) {
        BetterChatModule module = enabled(BetterChatModule.class);
        return module != null && message != null && module.print(message);
    }

    public static boolean drawPing(int width, int x, int y, NetworkPlayerInfo info) {
        TabPingModule module = enabled(TabPingModule.class);
        return module != null && module.draw(width, x, y, info);
    }

    public static boolean hideEntity(Entity entity) {
        HidePlayersModule players = enabled(HidePlayersModule.class);
        if (players != null && players.hides(entity)) {
            return true;
        }
        FpsBoostModule boost = enabled(FpsBoostModule.class);
        return boost != null && boost.hides(entity);
    }

    public static int swingDuration(EntityLivingBase entity, int vanilla) {
        SwingSpeedModule module = enabled(SwingSpeedModule.class);
        return module == null ? vanilla : module.duration(entity, vanilla);
    }

    public static void chatLineAdded() {
        SmoothChatModule module = enabled(SmoothChatModule.class);
        if (module != null) {
            module.lineAdded();
        }
    }

    public static float chatSlide() {
        SmoothChatModule module = enabled(SmoothChatModule.class);
        return module == null ? 0f : module.offset();
    }

    public static boolean allowChatSend(String message) {
        LobbyProtectionModule module = enabled(LobbyProtectionModule.class);
        return module == null || module.allows(message);
    }

    public static int missDelay(int vanilla) {
        HitFixModule module = enabled(HitFixModule.class);
        return module == null ? vanilla : module.missDelay(vanilla);
    }

    public static boolean mouseDelayFix() {
        HitFixModule module = enabled(HitFixModule.class);
        return module != null && module.fixesMouseDelay();
    }

    public static int framerateLimit(int limit) {
        FpsBoostModule boost = enabled(FpsBoostModule.class);
        int value = boost == null ? limit : boost.framerateLimit(limit);
        return WindowTweaks.framerateLimit(value);
    }

    public static boolean borderlessFullscreen() {
        return ClientSettings.get().fullscreenMode.is("Borderless");
    }

    public static int hotbarOffset(int slot) {
        SmoothHotbarModule module = enabled(SmoothHotbarModule.class);
        return module == null ? slot * 20 : module.offset(slot);
    }

    public static boolean showLabel(double distanceSq) {
        FpsBoostModule boost = enabled(FpsBoostModule.class);
        return boost == null || boost.showsLabel(distanceSq);
    }

    public static boolean hideStuckArrows() {
        FpsBoostModule boost = enabled(FpsBoostModule.class);
        return boost != null && boost.hidesStuckArrows();
    }

    public static boolean hideShadows() {
        FpsBoostModule boost = enabled(FpsBoostModule.class);
        return boost != null && boost.hidesShadows();
    }

    public static boolean hideClouds() {
        FpsBoostModule boost = enabled(FpsBoostModule.class);
        return boost != null && boost.hidesClouds();
    }

    public static boolean renderTileEntity(double distanceSq) {
        FpsBoostModule boost = enabled(FpsBoostModule.class);
        return boost == null || boost.showsTileEntity(distanceSq);
    }

    public static int droppedItemCopies(int copies) {
        FpsBoostModule boost = enabled(FpsBoostModule.class);
        return boost == null ? copies : boost.droppedItemCopies(copies);
    }

    public static boolean hideGlint() {
        FpsBoostModule boost = enabled(FpsBoostModule.class);
        return boost != null && boost.hidesGlint();
    }

    public static int glintColor(int vanilla) {
        GlintColorModule module = enabled(GlintColorModule.class);
        return module == null ? vanilla : module.itemColor();
    }

    public static float[] armorGlint(float red, float green, float blue) {
        GlintColorModule module = enabled(GlintColorModule.class);
        return module == null ? new float[] { red, green, blue } : module.armorColor(red, green, blue);
    }

    public static boolean itemPhysics(EntityItem item, double x, double y, double z, float partialTicks, IBakedModel model, boolean block) {
        ItemPhysicsModule module = enabled(ItemPhysicsModule.class);
        if (module == null) {
            return false;
        }
        module.transform(item, x, y, z, partialTicks, model, block);
        return true;
    }

    public static void transformHeldItem() {
        ItemPositionModule module = enabled(ItemPositionModule.class);
        if (module != null) {
            module.transform();
        }
    }

    public static boolean dropParticle() {
        FpsBoostModule boost = enabled(FpsBoostModule.class);
        return boost != null && boost.dropParticle();
    }

    public static boolean hideBossBar() {
        BossBarModule module = enabled(BossBarModule.class);
        return module != null && module.hides();
    }

    public static void timeUpdate(long totalWorldTime) {
        ModuleManager modules = AviraClient.getInstance.getModuleManager;
        TpsModule module = modules == null ? null : modules.get(TpsModule.class);
        if (module != null) {
            module.onTimeUpdate(totalWorldTime);
        }
    }

    public static long worldTime(long serverTime) {
        TimeChangerModule module = enabled(TimeChangerModule.class);
        return module == null ? serverTime : module.time(serverTime);
    }
}
