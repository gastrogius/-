package com.example.seasons;

/** Флаг, который читает миксин биома (сервер и клиент). */
public final class SeasonState {
    public static volatile boolean winter = false;
    private SeasonState() {}
}
