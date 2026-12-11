package avira.cosmetics;

public final class Hats {

    private Hats() {
    }

    public static final class TopHat extends Cosmetic {
        private final int body;
        private final int band;

        public TopHat(String id, String name, int body, int band) {
            super(id, name, Type.HAT);
            this.body = body;
            this.band = band;
        }

        @Override
        public void render(float age) {
            Shapes.box(-5.6f, -8.7f, -5.6f, 5.6f, -8f, 5.6f, body);
            Shapes.box(-3.6f, -16f, -3.6f, 3.6f, -8.7f, 3.6f, body);
            Shapes.box(-3.75f, -10.2f, -3.75f, 3.75f, -8.7f, 3.75f, band);
        }

        @Override
        public float previewCenterY() {
            return -12f;
        }

        @Override
        public float previewSize() {
            return 12f;
        }
    }

    public static final class Crown extends Cosmetic {
        private final int gold;
        private final int gem;

        public Crown(String id, String name, int gold, int gem) {
            super(id, name, Type.HAT);
            this.gold = gold;
            this.gem = gem;
        }

        @Override
        public void render(float age) {
            float r = 4.4f, t = 0.6f, bottom = -7.6f, top = -10.2f;
            Shapes.box(-r, top, -r, r, bottom, -r + t, gold);
            Shapes.box(-r, top, r - t, r, bottom, r, gold);
            Shapes.box(-r, top, -r, -r + t, bottom, r, gold);
            Shapes.box(r - t, top, -r, r, bottom, r, gold);
            float edge = r - t, mid = -t / 2f;
            float[] spikes = { -r, -r, mid, -r, edge, -r, -r, mid, edge, mid, -r, edge, mid, edge, edge, edge };
            for (int i = 0; i < spikes.length; i += 2) {
                Shapes.box(spikes[i], top - 1.8f, spikes[i + 1], spikes[i] + t, top, spikes[i + 1] + t, gold);
            }
            Shapes.box(-0.7f, -9.6f, -r - 0.3f, 0.7f, -8.2f, -r + 0.2f, gem);
            Shapes.box(-0.7f, -9.6f, r - 0.2f, 0.7f, -8.2f, r + 0.3f, gem);
        }

        @Override
        public float previewCenterY() {
            return -9.8f;
        }

        @Override
        public float previewSize() {
            return 10f;
        }
    }

    public static final class PartyHat extends Cosmetic {
        private final int stripeA;
        private final int stripeB;

        public PartyHat(String id, String name, int stripeA, int stripeB) {
            super(id, name, Type.HAT);
            this.stripeA = stripeA;
            this.stripeB = stripeB;
        }

        @Override
        public void render(float age) {
            Shapes.cone(-7.9f, 3.6f, -17f, stripeA, stripeB, 16);
            Shapes.box(-0.9f, -18.2f, -0.9f, 0.9f, -16.6f, 0.9f, 0xFFFFFFFF);
        }

        @Override
        public float previewCenterY() {
            return -13f;
        }

        @Override
        public float previewSize() {
            return 12f;
        }
    }

    public static final class WitchHat extends Cosmetic {
        private final int body;
        private final int band;

        public WitchHat(String id, String name, int body, int band) {
            super(id, name, Type.HAT);
            this.body = body;
            this.band = band;
        }

        @Override
        public void render(float age) {
            Shapes.ring(-8.3f, 0f, 7.5f, body, body, 32);
            Shapes.tube(-8.3f, 7.5f, 0.4f, body, 32);
            Shapes.cone(-8.3f, 4.2f, -19f, body, body, 16);
            Shapes.tube(-9.1f, 3.9f, 1.4f, band, 24);
        }

        @Override
        public float previewCenterY() {
            return -13f;
        }

        @Override
        public float previewSize() {
            return 13f;
        }
    }

    public static final class Beanie extends Cosmetic {
        private final int knit;
        private final int fold;

        public Beanie(String id, String name, int knit, int fold) {
            super(id, name, Type.HAT);
            this.knit = knit;
            this.fold = fold;
        }

        @Override
        public void render(float age) {
            Shapes.box(-4.4f, -10f, -4.4f, 4.4f, -7f, 4.4f, knit);
            Shapes.box(-4.6f, -7.6f, -4.6f, 4.6f, -6f, 4.6f, fold);
            Shapes.box(-1.2f, -11.6f, -1.2f, 1.2f, -9.8f, 1.2f, fold);
        }

        @Override
        public float previewCenterY() {
            return -8.8f;
        }

        @Override
        public float previewSize() {
            return 8f;
        }
    }
}
