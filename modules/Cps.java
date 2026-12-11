package avira.modules;

import java.util.ArrayDeque;
import java.util.Deque;

import org.lwjgl.input.Mouse;

import net.minecraft.client.Minecraft;

public final class Cps {

    private static final Deque<Long> LEFT = new ArrayDeque<Long>();
    private static final Deque<Long> RIGHT = new ArrayDeque<Long>();
    private static boolean leftWasDown, rightWasDown;
    private static long leftTotal;

    private Cps() {
    }

    public static void update() {
        long now = Minecraft.getSystemTime();
        boolean left = Mouse.isButtonDown(0);
        boolean right = Mouse.isButtonDown(1);
        if (left && !leftWasDown) {
            LEFT.addLast(now);
            if (Minecraft.getMinecraft().currentScreen == null) {
                leftTotal++;
            }
        }
        if (right && !rightWasDown) {
            RIGHT.addLast(now);
        }
        leftWasDown = left;
        rightWasDown = right;
        prune(LEFT, now);
        prune(RIGHT, now);
    }

    public static int left() {
        return LEFT.size();
    }

    public static long leftTotal() {
        return leftTotal;
    }

    public static int right() {
        return RIGHT.size();
    }

    private static void prune(Deque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000L) {
            clicks.removeFirst();
        }
    }
}
