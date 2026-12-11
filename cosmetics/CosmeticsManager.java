package avira.cosmetics;

import java.io.BufferedReader;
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
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import avira.event.EventTarget;
import avira.event.impl.EventClientTick;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

public class CosmeticsManager {

    private static final ResourceLocation INDEX = new ResourceLocation("aviraclient/capes/capes.txt");

    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<Cape> capes = new ArrayList<Cape>();
    private final List<Cosmetic> cosmetics = new ArrayList<Cosmetic>();
    private final Map<Cosmetic.Type, Cosmetic> equipped = new EnumMap<Cosmetic.Type, Cosmetic>(Cosmetic.Type.class);
    private final File file;
    private Cape equippedCape;
    private boolean clothCape = true;

    public CosmeticsManager() {
        file = new File(new File(mc.mcDataDir, "avira"), "cosmetics.json");
        loadIndex();
        addCosmetics();
        load();
    }

    public List<Cape> getCapes() {
        return Collections.unmodifiableList(capes);
    }

    public Cape getEquippedCape() {
        return equippedCape;
    }

    public void equip(Cape cape) {
        equippedCape = cape;
        save();
    }

    public List<Cosmetic> getCosmetics(Cosmetic.Type type) {
        List<Cosmetic> list = new ArrayList<Cosmetic>();
        for (Cosmetic cosmetic : cosmetics) {
            if (cosmetic.getType() == type) {
                list.add(cosmetic);
            }
        }
        return list;
    }

    public boolean isClothCape() {
        return clothCape;
    }

    @EventTarget
    public void onTick(EventClientTick event) {
        Minecraft mc = Minecraft.getMinecraft();
        ClothCape.tick(clothCape && getEquippedCape() != null && mc.theWorld != null && !mc.isGamePaused() ? mc.thePlayer : null);
    }

    public void setClothCape(boolean cloth) {
        clothCape = cloth;
        save();
    }

    public Cosmetic getEquipped(Cosmetic.Type type) {
        return equipped.get(type);
    }

    public void toggle(Cosmetic cosmetic) {
        if (equipped.get(cosmetic.getType()) == cosmetic) {
            equipped.remove(cosmetic.getType());
        } else {
            equipped.put(cosmetic.getType(), cosmetic);
        }
        save();
    }

    public void unequip(Cosmetic.Type type) {
        equipped.remove(type);
        save();
    }

    private void addCosmetics() {
        cosmetics.add(new Hats.TopHat("top_hat", "Top Hat", 0xFF1C1B22, 0xFFC8283C));
        cosmetics.add(new Hats.TopHat("top_hat_white", "White Top Hat", 0xFFEDEAF2, 0xFF1C1B22));
        cosmetics.add(new Hats.Crown("crown", "Crown", 0xFFFFC94A, 0xFFE0303F));
        cosmetics.add(new Hats.Crown("crown_ice", "Ice Crown", 0xFFBFE9FF, 0xFF4D8DFF));
        cosmetics.add(new Hats.PartyHat("party_hat", "Party Hat", 0xFFFF6FB5, 0xFFFFE066));
        cosmetics.add(new Hats.PartyHat("party_hat_mint", "Mint Party Hat", 0xFF5EE3B0, 0xFFFFFFFF));
        cosmetics.add(new Wings("dragon_wings", "Dragon Wings",
                new WingTexture(WingTexture.Style.DRAGON, 0xFF3E8E3A, 0xFF6CC25A, 0xFF24541F, 0xFF1A1A1A), 1.1f));
        cosmetics.add(new Wings("ender_wings", "Ender Wings",
                new WingTexture(WingTexture.Style.DRAGON, 0xFF3A2466, 0xFF8A4FD8, 0xFF1A0E30, 0xFF0C0814), 1.1f));
        cosmetics.add(new Wings("demon_wings", "Demon Wings",
                new WingTexture(WingTexture.Style.DRAGON, 0xFF8E1022, 0xFFD0342E, 0xFF4A0610, 0xFF160406), 1.1f));
        cosmetics.add(new Wings("angel_wings", "Angel Wings",
                new WingTexture(WingTexture.Style.FEATHER, 0xFFF0F2F5, 0xFFFFFFFF, 0xFFC4CAD6, 0xFFFFFFFF), 1.15f));
        cosmetics.add(new Wings("phoenix_wings", "Phoenix Wings",
                new WingTexture(WingTexture.Style.FEATHER, 0xFFFF8A1F, 0xFFFFE08A, 0xFFB3260A, 0xFFFFB347), 1.15f));
        cosmetics.add(new Wings("raven_wings", "Raven Wings",
                new WingTexture(WingTexture.Style.FEATHER, 0xFF2A2833, 0xFF4A4659, 0xFF0C0B10, 0xFF1C1B22), 1.1f));
        cosmetics.add(new Wings("fairy_wings", "Fairy Wings",
                new WingTexture(WingTexture.Style.BUTTERFLY, 0xAAB8F4FF, 0xAAE8FBFF, 0xCC5FB8E8, 0xDDE8FBFF), 0.95f));
        cosmetics.add(new Wings("butterfly_wings", "Butterfly Wings",
                new WingTexture(WingTexture.Style.BUTTERFLY, 0xFFF27BD6, 0xFFFFB0EC, 0xFF1C1022, 0xFF1C1022), 0.95f));
        cosmetics.add(new Halo("halo_gold", "Golden Halo", 0xFFFFD34D, false));
        cosmetics.add(new Halo("halo_frost", "Frost Halo", 0xFFB8ECFF, false));
        cosmetics.add(new Halo("halo_theme", "Theme Halo", 0, true));
        cosmetics.add(new Hats.WitchHat("witch_hat", "Witch Hat", 0xFF2A1F3A, 0xFF9B6BFF));
        cosmetics.add(new Hats.Beanie("beanie_red", "Red Beanie", 0xFFC8283C, 0xFFE8E2EE));
        cosmetics.add(new Hats.Beanie("beanie_grey", "Grey Beanie", 0xFF6B6775, 0xFF3A3742));
        cosmetics.add(new Ears("cat_ears", "Cat Ears", Ears.Style.CAT, 0xFF26222E, 0xFFFF9FC8));
        cosmetics.add(new Ears("white_cat_ears", "White Cat Ears", Ears.Style.CAT, 0xFFF1EEF5, 0xFFFF9FC8));
        cosmetics.add(new Ears("fox_ears", "Fox Ears", Ears.Style.FOX, 0xFFE8742A, 0xFFFFF4EA));
        cosmetics.add(new Ears("bunny_ears", "Bunny Ears", Ears.Style.BUNNY, 0xFFF4F1F7, 0xFFFFB5D2));
        cosmetics.add(new Bandana("bandana_red", "Red Bandana", 0xFFC8283C, 0xFFF4F1F7));
        cosmetics.add(new Bandana("bandana_blue", "Blue Bandana", 0xFF2E5FC8, 0xFFF4F1F7));
        cosmetics.add(new Bandana("bandana_black", "Black Bandana", 0xFF1C1B22, 0xFFC8283C));
        cosmetics.add(new Aura("aura_theme", "Theme Aura", Aura.Style.HELIX, 0, 0, true));
        cosmetics.add(new Aura("aura_fire", "Fire Aura", Aura.Style.EMBERS, 0xFFFF4A1C, 0xFFFFD34D, false));
        cosmetics.add(new Aura("aura_frost", "Frost Aura", Aura.Style.FROST, 0xFF7FD8FF, 0xFFFFFFFF, false));
        cosmetics.add(new Aura("aura_void", "Void Aura", Aura.Style.VOID, 0xFF8A4DFF, 0xFF0C0614, false));
        cosmetics.add(new Aura("aura_star", "Starlight Aura", Aura.Style.STARS, 0xFFFFC95C, 0xFFFFF4D6, false));
        cosmetics.add(new Aura("aura_venom", "Venom Aura", Aura.Style.EMBERS, 0xFF2BFF6A, 0xFFD4FF7A, false));
    }

    public ResourceLocation getCapeTexture(EntityPlayer player) {
        if (equippedCape == null || player != mc.thePlayer) {
            return null;
        }
        return equippedCape.getTexture();
    }

    private void loadIndex() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                mc.getResourceManager().getResource(INDEX).getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\\|");
                String id = parts[0].trim();
                String name = parts.length > 1 ? parts[1].trim() : id;
                boolean free = parts.length < 3 || parts[2].trim().equalsIgnoreCase("FREE");
                capes.add(new Cape(id, name, free));
            }
        } catch (Exception e) {
            System.err.println("Avira: couldn't read the cape list: " + e);
        }
    }

    private void save() {
        JsonObject root = new JsonObject();
        root.addProperty("cape", equippedCape == null ? "" : equippedCape.getId());
        root.addProperty("clothCape", clothCape);
        for (Cosmetic.Type type : Cosmetic.Type.values()) {
            Cosmetic cosmetic = equipped.get(type);
            root.addProperty(type.name().toLowerCase(Locale.ROOT), cosmetic == null ? "" : cosmetic.getId());
        }
        file.getParentFile().mkdirs();
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            new GsonBuilder().setPrettyPrinting().create().toJson(root, writer);
        } catch (Exception e) {
            System.err.println("Avira: couldn't save " + file + ": " + e);
        }
    }

    private void load() {
        if (!file.isFile()) {
            return;
        }
        try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            JsonObject root = new JsonParser().parse(reader).getAsJsonObject();
            String id = root.has("cape") ? root.get("cape").getAsString() : "";
            if (root.has("clothCape")) {
                clothCape = root.get("clothCape").getAsBoolean();
            }
            for (Cape cape : capes) {
                if (cape.getId().equals(id)) {
                    equippedCape = cape;
                }
            }
            for (Cosmetic.Type type : Cosmetic.Type.values()) {
                String key = type.name().toLowerCase(Locale.ROOT);
                String saved = root.has(key) ? root.get(key).getAsString() : "";
                for (Cosmetic cosmetic : cosmetics) {
                    if (cosmetic.getType() == type && cosmetic.getId().equals(saved)) {
                        equipped.put(type, cosmetic);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Avira: couldn't read " + file + ": " + e);
        }
    }
}
