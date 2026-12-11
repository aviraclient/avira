package avira.emotes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Emotes {

    private static final List<Emote> ALL = new ArrayList<Emote>();

    static {
        add(new Emote("wave", "Wave", "waving_hand", 52) {
            @Override
            public void pose(Pose p, float t) {
                float r = rise(t, 8f);
                float w = wave(t - 8f, 11f) * smooth((t - 6f) / 6f);
                p.rightArmX = -100f * r;
                p.rightArmY = 75f * r;
                p.rightArmBend = (95f + 28f * w) * r;
                p.leftArmZ = -3f - 4f * r;
                p.headZ = -5f * r + 2f * w;
                p.headX = -3f * r;
                p.bodyY = 5f * r;
                p.roll = 1.5f * w * r;
            }
        });
        add(new Emote("dab", "Dab", "sports_kabaddi", 36) {
            @Override
            public void pose(Pose p, float t) {
                float pre = smooth(t / 3f) * (1f - smooth((t - 3f) / 3f));
                float s = rise(t - 3f, 5f);
                p.rightArmZ = 128f * s + 20f * pre;
                p.rightArmX = -18f * s + 25f * pre;
                p.leftArmX = -100f * s + 20f * pre;
                p.leftArmY = 48f * s;
                p.leftArmZ = 10f * s;
                p.leftArmBend = 70f * s + 30f * pre;
                p.rightArmBend = 30f * pre;
                p.headX = 34f * s + 1.5f * wave(t, 20f) * s;
                p.headY = 28f * s;
                p.headZ = -8f * s;
                p.bodyY = 8f * s;
                p.lean = 6f * s - 4f * pre;
                p.crouch(34f * pre + 24f * s);
            }
        });
        add(new Emote("clap", "Clap", "pan_tool", 60) {
            @Override
            public void pose(Pose p, float t) {
                float r = ramp(t, 7f);
                float open = bounce(t, 7f);
                p.arms(-40f * r, (-30f + 28f * open) * r, 2f * r);
                p.bendArms(75f * r);
                p.headX = (-5f + 3f * open) * r;
                p.lean = 2f * open * r;
                p.crouch(20f * open * r);
            }
        });
        add(new Emote("tpose", "T-Pose", "accessibility_new", 0) {
            @Override
            public void pose(Pose p, float t) {
                float r = rise(t, 10f);
                p.arms(0f, 0f, 3f + 87f * r);
                p.headX = -2f * r;
            }
        });
        add(new Emote("salute", "Salute", "military_tech", 46) {
            @Override
            public void pose(Pose p, float t) {
                float r = rise(t, 7f);
                p.rightArmX = -105f * r;
                p.rightArmY = 78f * r;
                p.rightArmBend = 125f * r;
                p.headX = -4f * r;
                p.lean = -3f * r;
            }
        });
        add(new Emote("facepalm", "Facepalm", "sentiment_dissatisfied", 52) {
            @Override
            public void pose(Pose p, float t) {
                float r = ramp(t, 10f);
                float shake = wave(t - 10f, 22f) * smooth((t - 10f) / 8f);
                p.rightArmX = -45f * r;
                p.rightArmY = -25f * r;
                p.rightArmBend = 125f * r;
                p.headX = 28f * r;
                p.headY = 9f * shake;
                p.lean = 6f * r;
                p.crouch(16f * r);
            }
        });
        add(new Emote("shrug", "Shrug", "help", 38) {
            @Override
            public void pose(Pose p, float t) {
                float up = rise(t, 6f) * (1f - smooth((t - 24f) / 10f));
                p.arms(-10f * up, 40f * up, 3f + 14f * up);
                p.bendArms(90f * up);
                p.headZ = 13f * up;
                p.headX = -4f * up;
                p.crouch(10f * up);
            }
        });
        add(new Emote("bow", "Bow", "volunteer_activism", 46) {
            @Override
            public void pose(Pose p, float t) {
                float b = smooth(t / 12f) * (1f - smooth((t - 30f) / 12f));
                p.lean = 45f * b;
                p.headX = 12f * b;
                p.rightArmX = -50f * b;
                p.rightArmY = -40f * b;
                p.rightArmBend = 85f * b;
                p.leftArmX = 40f * b;
                p.leftArmZ = -3f - 3f * b;
                p.leftArmBend = 30f * b;
            }
        });
        add(new Emote("sit", "Sit", "chair", 0) {
            @Override
            public boolean grounded() {
                return false;
            }

            @Override
            public void pose(Pose p, float t) {
                float s = smooth(t / 12f);
                float breath = sin(t * 0.08f);
                p.rootY = -10f * s;
                p.legs(-105f * s, 6f * s, 0f);
                p.bendLegs(115f * s);
                p.arms(-55f * s, -12f * s, 3f);
                p.bendArms(35f * s);
                p.headX = 4f * sin(t * 0.05f) * s;
                p.lean = -2f * s + 1.2f * breath * s;
            }
        });
        add(new Emote("lay", "Lay Down", "hotel", 0) {
            @Override
            public boolean grounded() {
                return false;
            }

            @Override
            public void pose(Pose p, float t) {
                float s = smooth(t / 16f);
                p.pivot = 0f;
                p.tilt = 90f * s;
                p.rootY = 3f * s;
                p.arms(-160f * s, 0f, 3f + 35f * s);
                p.bendArms(70f * s);
                p.rightLegX = -45f * s;
                p.rightLegBend = 85f * s;
                p.leftLegX = 3f * s;
                p.headX = (-12f + 2f * sin(t * 0.06f)) * s;
            }
        });
        add(new Emote("floss", "Floss", "swap_horiz", 0) {
            @Override
            public void pose(Pose p, float t) {
                float r = smooth(t / 6f);
                float side = wave(t, 14f);
                float swap = cos((float) (t * Math.PI * 2.0 / 14.0));
                p.rightArmZ = 34f * side * r;
                p.leftArmZ = 34f * side * r;
                p.rightArmX = 28f * swap * r;
                p.leftArmX = -28f * swap * r;
                p.rootX = -1.6f * side * r;
                p.roll = 4f * side * r;
                p.headZ = -6f * side * r;
                p.crouch(30f * bounce(t, 7f) * r);
            }
        });
        add(new Emote("groove", "Groove", "nightlife", 0) {
            @Override
            public void pose(Pose p, float t) {
                float r = smooth(t / 6f);
                float beat = wave(t, 20f);
                p.crouch(40f * bounce(t, 10f) * r);
                p.rightArmX = (-45f + 35f * beat) * r;
                p.leftArmX = (-45f - 35f * beat) * r;
                p.rightArmZ = 3f + 17f * r;
                p.leftArmZ = -3f - 17f * r;
                p.bendArms(80f * r);
                p.rightLegX = -28f * positive(beat) * r;
                p.leftLegX = -28f * positive(-beat) * r;
                p.rightLegBend = 45f * positive(beat) * r + 8f * r;
                p.leftLegBend = 45f * positive(-beat) * r + 8f * r;
                p.bodyY = 12f * beat * r;
                p.headX = 8f * wave(t, 10f) * r;
                p.headY = -10f * beat * r;
            }
        });
        add(new Emote("zombie", "Zombie", "sick", 0) {
            @Override
            public void pose(Pose p, float t) {
                float r = smooth(t / 10f);
                p.arms(-90f * r, 0f, 2f);
                p.rightArmX += 6f * sin(t * 0.21f) * r;
                p.leftArmX += 6f * sin(t * 0.21f + 2f) * r;
                p.rightArmBend = 12f * r;
                p.leftArmBend = 12f * r;
                p.headZ = 16f * sin(t * 0.09f) * r;
                p.headX = 12f * r;
                p.roll = 4f * sin(t * 0.09f + 1f) * r;
                p.rightLegBend = 15f * positive(sin(t * 0.09f)) * r;
                p.leftLegBend = 15f * positive(-sin(t * 0.09f)) * r;
            }
        });
        add(new Emote("point", "Point", "near_me", 40) {
            @Override
            public void pose(Pose p, float t) {
                float r = rise(t, 6f);
                p.rightArmX = -92f * r + 5f * wave(t, 12f) * r;
                p.rightArmZ = 3f + r;
                p.leftArmBend = 20f * r;
                p.headX = -4f * r;
                p.headY = -6f * r;
                p.lean = 3f * r;
            }
        });
        add(new Emote("thumbs", "Thumbs Up", "thumb_up", 40) {
            @Override
            public void pose(Pose p, float t) {
                float r = rise(t, 6f);
                float pump = wave(t, 14f);
                p.rightArmX = (-25f + 6f * pump) * r;
                p.rightArmZ = 3f + 8f * r;
                p.rightArmBend = (85f + 8f * pump) * r;
                p.headX = 6f * pump * r;
            }
        });
        add(new Emote("cheer", "Cheer", "celebration", 60) {
            @Override
            public void pose(Pose p, float t) {
                float r = ramp(t, 6f);
                float hop = bounce(t, 19.6f);
                p.arms(-168f * r, 0f, (22f + 12f * wave(t, 10f)) * r + 3f);
                p.bendArms(20f * r);
                p.rootY = 4f * hop * r;
                p.legs(-12f * hop * r, 0f, 4f * hop * r);
                p.bendLegs(30f * hop * r);
                p.headX = -12f * r;
            }
        });
        add(new Emote("spin", "Spin", "rotate_right", 40) {
            @Override
            public void pose(Pose p, float t) {
                float x = clamp(t / 36f);
                float arc = sin(x * (float) Math.PI);
                p.rootYaw = 720f * smooth(x);
                p.arms(0f, 0f, 3f + 79f * arc);
                p.headX = -8f * arc;
                p.crouch(18f * arc);
            }
        });
        add(new Emote("meditate", "Meditate", "self_improvement", 0) {
            @Override
            public boolean grounded() {
                return false;
            }

            @Override
            public void pose(Pose p, float t) {
                float s = smooth(t / 16f);
                p.rootY = (-8f + 2.5f * sin(t * 0.08f)) * s;
                p.legs(-90f * s, 42f * s, 0f);
                p.bendLegs(125f * s);
                p.arms(-30f * s, 0f, 3f + 25f * s);
                p.bendArms(30f * s);
                p.headX = 6f * s + 2f * sin(t * 0.05f) * s;
            }
        });
        add(new Emote("guitar", "Air Guitar", "music_note", 0) {
            @Override
            public void pose(Pose p, float t) {
                float r = smooth(t / 8f);
                float strum = wave(t, 5f);
                p.leftArmX = -60f * r;
                p.leftArmY = -45f * r;
                p.leftArmZ = -3f - 6f * r;
                p.leftArmBend = 35f * r;
                p.rightArmX = (-30f + 10f * strum) * r;
                p.rightArmY = 30f * r;
                p.rightArmBend = (70f + 20f * strum) * r;
                p.lean = -8f * r;
                p.headX = (14f + 14f * wave(t, 10f)) * r;
                p.rightLegX = -10f * positive(wave(t, 10f)) * r;
                p.rightLegBend = 25f * positive(wave(t, 10f)) * r;
            }
        });
        add(new Emote("pushups", "Push-ups", "fitness_center", 0) {
            @Override
            public boolean grounded() {
                return false;
            }

            @Override
            public void pose(Pose p, float t) {
                float r = smooth(t / 14f);
                float down = bounce(t, 26f);
                float angle = 62f + 12f * down;
                p.pivot = 0f;
                p.tilt = -angle * r;
                p.arms(-(angle - 18f * down) * r, 0f, 3f + 5f * r);
                p.bendArms(75f * down * r);
                p.headX = -50f * r;
            }
        });
        add(new Emote("headbang", "Headbang", "headphones", 0) {
            @Override
            public void pose(Pose p, float t) {
                float r = smooth(t / 6f);
                float bang = wave(t, 9f);
                p.headX = (14f + 26f * bang) * r;
                p.rightArmX = -150f * r;
                p.rightArmZ = 3f + (11f + 8f * bang) * r;
                p.rightArmBend = 30f * r;
                p.leftArmX = (-40f + 20f * bang) * r;
                p.leftArmZ = -3f - 7f * r;
                p.leftArmBend = (60f + 15f * bang) * r;
                p.lean = (4f + 6f * bang) * r;
                p.crouch(34f * bounce(t, 4.5f) * r);
            }
        });
        add(new Emote("flex", "Flex", "sports_mma", 50) {
            @Override
            public void pose(Pose p, float t) {
                float r = rise(t, 7f);
                float pump = bounce(t, 16f);
                p.arms(-90f * r, 82f * r, 0f);
                p.bendArms((100f + 15f * pump) * r);
                p.headX = -10f * r;
                p.legs(0f, 0f, 6f * r);
                p.crouch(14f * pump * r);
            }
        });
    }

    private Emotes() {
    }

    private static void add(Emote emote) {
        ALL.add(emote);
    }

    public static List<Emote> all() {
        return Collections.unmodifiableList(ALL);
    }

    public static Emote byId(String id) {
        for (Emote emote : ALL) {
            if (emote.getId().equals(id)) {
                return emote;
            }
        }
        return null;
    }
}
