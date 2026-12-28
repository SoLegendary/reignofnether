package com.solegendary.reignofnether.survival.special;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.Properties;

// what a world knows about the run it's part of, as plain key=value text
public class RunSaveData extends SavedData {
    final Properties values = new Properties();

    static RunSaveData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(RunSaveData::load, RunSaveData::new, "reignofnether-rts-run");
    }

    private static RunSaveData load(CompoundTag tag) {
        RunSaveData data = new RunSaveData();
        data.values.putAll(parse(tag.getString("run")));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putString("run", write(values));
        return tag;
    }

    String get(String key) { return values.getProperty(key, ""); }

    void set(String key, String value) {
        values.setProperty(key, value);
        setDirty();
    }

    static Properties parse(String text) {
        Properties p = new Properties();
        try {
            p.load(new StringReader(text));
        } catch (Exception ignored) { }
        return p;
    }

    static String write(Properties p) {
        StringWriter out = new StringWriter();
        try {
            p.store(out, null);
        } catch (Exception ignored) { }
        return out.toString();
    }
}
