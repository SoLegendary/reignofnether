package com.solegendary.reignofnether.rtsmap;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

// a match's timers, scheduled files and files paused on rtsapi wait, so a resumed match goes on with them
public class RonScriptsSaveData extends SavedData {

    private final MinecraftServer server;

    private RonScriptsSaveData(MinecraftServer server) {
        this.server = server;
    }

    // when the world opens: starts what was saved, and from then on saves with the world
    static void restore(MinecraftServer server) {
        server.overworld().getDataStorage().computeIfAbsent(tag -> {
            RonFiles.load(server, tag.getList("files", Tag.TAG_COMPOUND));
            RonBars.load(server, tag.getList("timers", Tag.TAG_COMPOUND));
            return new RonScriptsSaveData(server);
        }, () -> new RonScriptsSaveData(server), "saved-ron-scripts-data");
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put("files", RonFiles.save(server));
        tag.put("timers", RonBars.save());
        return tag;
    }

    // the time left changes every tick, so it's written at every world save
    @Override
    public boolean isDirty() {
        return true;
    }
}
