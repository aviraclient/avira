package avira.ui.render;

import java.util.Arrays;

public enum Icon {

    DISCORD {
        @Override
        void paint(Pen p) {
            p.shape(8.6f, 5f, 6f, 5.9f, 4.4f, 7f, 3f, 10.2f, 2.4f, 13.6f, 2.6f, 16.4f, 4.6f, 17.9f, 7f, 18.9f,
                    8.2f, 17f, 10.4f, 17.5f, 12f, 17.6f, 13.6f, 17.5f, 15.8f, 17f, 17f, 18.9f, 19.4f, 17.9f,
                    21.4f, 16.4f, 21.6f, 13.6f, 21f, 10.2f, 19.6f, 7f, 18f, 5.9f, 15.4f, 5f, 14.9f, 6.2f,
                    12f, 5.8f, 9.1f, 6.2f);
            p.dot(9.3f, 12.6f, 1.5f);
            p.dot(14.7f, 12.6f, 1.5f);
        }
    },
    YOUTUBE {
        @Override
        void paint(Pen p) {
            p.roundRect(1.5f, 4.5f, 22.5f, 19f, 3.5f);
            p.shape(9.75f, 15.02f, 15.5f, 11.75f, 9.75f, 8.48f);
        }
    };

    abstract void paint(Pen pen);

    public void draw(float centerX, float centerY, float size, int color, float stroke) {
        draw(centerX, centerY, size, color, stroke, 0f);
    }

    public void draw(float centerX, float centerY, float size, int color, float stroke, float rotation) {
        paint(new Pen(centerX, centerY, size / 24f, rotation, stroke, color));
    }

    static final class Pen {

        private final float centerX, centerY, scale, cos, sin, widthPx;
        private final int color;
        private float[] points = new float[64];
        private int length;

        Pen(float centerX, float centerY, float scale, float rotation, float stroke, int color) {
            this.centerX = centerX;
            this.centerY = centerY;
            this.scale = scale;
            double radians = Math.toRadians(rotation);
            this.cos = (float) Math.cos(radians);
            this.sin = (float) Math.sin(radians);
            this.widthPx = Math.max(1f, stroke * scale * RenderUtil.scaleFactor());
            this.color = color;
        }

        void begin() {
            length = 0;
        }

        void to(float x, float y) {
            if (length + 2 > points.length) {
                points = Arrays.copyOf(points, points.length * 2);
            }
            float dx = x - 12f;
            float dy = y - 12f;
            points[length++] = centerX + (dx * cos - dy * sin) * scale;
            points[length++] = centerY + (dx * sin + dy * cos) * scale;
        }

        void arc(float x, float y, float radius, float fromDeg, float toDeg) {
            int steps = Math.max(2, (int) Math.ceil(Math.abs(toDeg - fromDeg) / 12f));
            for (int i = 0; i <= steps; i++) {
                double a = Math.toRadians(fromDeg + (toDeg - fromDeg) * i / steps);
                to(x + radius * (float) Math.cos(a), y + radius * (float) Math.sin(a));
            }
        }

        void end(boolean closed) {
            RenderUtil.polyline(points, length, closed, widthPx, color, true);
        }

        void shape(float... xy) {
            begin();
            for (int i = 0; i + 1 < xy.length; i += 2) {
                to(xy[i], xy[i + 1]);
            }
            end(true);
        }

        void roundRect(float x1, float y1, float x2, float y2, float r) {
            begin();
            arc(x1 + r, y1 + r, r, 180f, 270f);
            arc(x2 - r, y1 + r, r, 270f, 360f);
            arc(x2 - r, y2 - r, r, 0f, 90f);
            arc(x1 + r, y2 - r, r, 90f, 180f);
            end(true);
        }

        void dot(float x, float y, float radius) {
            begin();
            to(x, y);
            RenderUtil.circle(points[0], points[1], radius * scale, color);
        }
    }
}
