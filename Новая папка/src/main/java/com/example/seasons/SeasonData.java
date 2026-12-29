package com.example.seasons;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class SeasonData extends SavedData {
    public long ticks;
    public long lastDayTime = -1;

    public static SeasonData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(SeasonData::load, SeasonData::new, "seasons");
    }

    private static SeasonData load(CompoundTag tag) {
        SeasonData d = new SeasonData();
        d.ticks = tag.getLong("ticks");
        d.lastDayTime = tag.getLong("lastDayTime");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("ticks", ticks);
        tag.putLong("lastDayTime", lastDayTime);
        return tag;
    }
}
