package avira.emotes;

public abstract class Emote {

    private final String id;
    private final String name;
    private final String icon;
    private final int duration;

    protected Emote(String id, String name, String icon, int duration) {
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.duration = duration;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getIcon() {
        return icon;
    }

    public int getDuration() {
        return duration;
    }

    public boolean holds() {
        return duration <= 0;
    }

    public boolean grounded() {
        return true;
    }

    public abstract void pose(Pose p, float t);

    protected static float sin(float x) {
        return (float) Math.sin(x);
    }

    protected static float cos(float x) {
        return (float) Math.cos(x);
    }

    protected static float wave(float t, float period) {
        return (float) Math.sin(t * Math.PI * 2.0 / period);
    }

    protected static float bounce(float t, float period) {
        return 0.5f - 0.5f * (float) Math.cos(t * Math.PI * 2.0 / period);
    }

    protected static float clamp(float x) {
        return x < 0f ? 0f : x > 1f ? 1f : x;
    }

    protected static float smooth(float x) {
        x = clamp(x);
        return x * x * (3f - 2f * x);
    }

    protected static float easeOut(float x) {
        x = 1f - clamp(x);
        return 1f - x * x * x;
    }

    protected static float back(float x) {
        x = clamp(x) - 1f;
        float c = 1.4f;
        return 1f + (c + 1f) * x * x * x + c * x * x;
    }

    protected static float rise(float t, float ticks) {
        return back(t / ticks);
    }

    protected static float ramp(float t, float ticks) {
        return easeOut(t / ticks);
    }

    protected static float window(float t, float start, float end, float ramp) {
        return smooth((t - start) / ramp) * smooth((end - t) / ramp);
    }

    protected static float positive(float x) {
        return x > 0f ? x * x : 0f;
    }
}
