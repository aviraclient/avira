package avira.cosmetics;

import net.minecraft.util.ResourceLocation;

public class Cape {

    private final String id;
    private final String name;
    private final boolean free;
    private final ResourceLocation texture;

    public Cape(String id, String name, boolean free) {
        this.id = id;
        this.name = name;
        this.free = free;
        this.texture = new ResourceLocation("aviraclient/capes/" + id + ".png");
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public boolean isFree() {
        return free;
    }

    public ResourceLocation getTexture() {
        return texture;
    }
}
