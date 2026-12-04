package com.elfmcys.yesstevemodel.util;

/** 保留 26.3 的 clamp 语义（包括 MoLang 传入反向区间或 NaN 时的结果）。 */
public final class MathCompat {
    private MathCompat() {}

    public static int clamp(int value, int min, int max) {
        return Math.min(Math.max(value, min), max);
    }

    public static float clamp(float value, float min, float max) {
        return value < min ? min : Math.min(value, max);
    }

    public static double clamp(double value, double min, double max) {
        return value < min ? min : Math.min(value, max);
    }
}
