package com.solegendary.reignofnether.survival.special;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

// remembers which villages, outposts and soul sand camps have already been placed in this world
public class SiteSaveData extends SavedData {
    private final Set<String> done = new LinkedHashSet<>();

    static SiteSaveData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(SiteSaveData::load, SiteSaveData::new, "reignofnether-rts-sites");
    }

    private static SiteSaveData load(CompoundTag tag) {
        SiteSaveData data = new SiteSaveData();
        String joined = tag.getString("done");
        if (!joined.isEmpty())
            data.done.addAll(Arrays.asList(joined.split(";")));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putString("done", String.join(";", done));
        return tag;
    }

    boolean has(String id) { return done.contains(id); }

    void add(String id) {
        done.add(id);
        setDirty();
    }
}
