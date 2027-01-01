package com.ast.ouyalaunch;

/**
 * Motion of one tile that hangs on a string at its centre in a light breeze. Pure maths, no
 * Android types. Yaw and pitch overlap with different periods, so each corner moves towards
 * and away from the viewer at its own pace instead of the whole tile swinging like a pendulum.
 */
final class TileSway {
    static final float MAX_YAW = 7f;
    static final float MAX_PITCH = 5f;
    static final float MAX_ROLL = .6f;
    /** Time in which a page eases from rest into the full movement. */
    static final float EASE_IN_SECONDS = 1.2f;
    private static final double TURN = 2 * Math.PI;

    private TileSway() { }

    /** Writes yaw, pitch and roll in degrees to {@code out}. */
    static void at(float seconds, int column, int row, int seed, float[] out) {
        double a = phase(seed, 0), b = phase(seed, 1), c = phase(seed, 2), d = phase(seed, 3);
        // The breeze crosses the page from left to right and swells and fades slowly.
        double wind = TURN * seconds / 11.0 - column * .8 - row * .35;
        double gust = .7 + .3 * Math.sin(wind);
        double yaw = .62 * wave(seconds, 5.3, a) + .38 * wave(seconds, 3.1, b);
        double pitch = .62 * wave(seconds, 6.1, c) + .38 * wave(seconds, 3.7, d);
        out[0] = (float) (MAX_YAW * gust * yaw);
        out[1] = (float) (MAX_PITCH * gust * pitch);
        out[2] = (float) (MAX_ROLL * gust * wave(seconds, 7.3, a + c));
    }

    /** 0 at the start, 1 once the page has eased in, without a visible kink at either end. */
    static float easeIn(float seconds) {
        float x = Math.max(0f, Math.min(1f, seconds / EASE_IN_SECONDS));
        return x * x * (3 - 2 * x);
    }

    private static double wave(float seconds, double period, double phase) {
        return Math.sin(TURN * seconds / period + phase);
    }

    private static double phase(int seed, int channel) {
        int hash = (seed + channel * 0x9E3779B9) * 0x85EBCA6B;
        hash ^= hash >>> 15;
        hash *= 0xC2B2AE35;
        hash ^= hash >>> 13;
        return TURN * (hash & 0xFFFF) / 65536.0;
    }
}
