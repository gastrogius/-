package com.example.seasons;

public enum Season {
    SPRING("spring", "Весна"), SUMMER("summer", "Лето"), AUTUMN("autumn", "Осень"), WINTER("winter", "Зима");

    public static final long LENGTH = 7 * 24000L;
    public static final long YEAR = LENGTH * 4;
    /** Последние 2 дня сезона цвета плавно переходят в следующий. */
    public static final long BLEND = 2 * 24000L;

    public final String id;
    public final String title;

    Season(String id, String title) { this.id = id; this.title = title; }

    public static Season at(long ticks) { return values()[(int) (Math.floorMod(ticks, YEAR) / LENGTH)]; }

    public Season next() { return values()[(ordinal() + 1) % 4]; }

    public static float blend(long ticks) {
        long left = LENGTH - Math.floorMod(ticks, LENGTH);
        return left >= BLEND ? 0f : 1f - (float) left / BLEND;
    }
}
