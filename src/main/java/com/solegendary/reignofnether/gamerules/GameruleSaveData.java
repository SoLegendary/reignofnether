package com.solegendary.reignofnether.gamerules;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nonnull;

public class GameruleSaveData extends SavedData {

    // 0 = never migrated (new world, or one last opened before gamerule migrations existed)
    public int migrationVersion = 0;

    private static GameruleSaveData create() {
        return new GameruleSaveData();
    }

    @Nonnull
    public static GameruleSaveData getInstance(LevelAccessor level) {
        MinecraftServer server = level.getServer();
        if (server == null) {
            return create();
        }
        return server.overworld()
            .getDataStorage()
            .computeIfAbsent(GameruleSaveData::load, GameruleSaveData::create, "saved-gamerule-data");
    }

    public static GameruleSaveData load(CompoundTag tag) {
        GameruleSaveData data = create();
        data.migrationVersion = tag.getInt("migrationVersion");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("migrationVersion", this.migrationVersion);
        return tag;
    }

    public void save() {
        this.setDirty();
    }
}
