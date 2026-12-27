package com.solegendary.reignofnether.rtsmap;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class RTSMapInfo {

    private String name;
    private List<String> author;
    private String description;
    private String version;
    private List<MapInfoStartPos> startPositions;
    private String defaultMode; // this is also the actual selected mode, but is the same as the default for the Gson to work
    private Map<String, List<List<Integer>>> modes;
    private List<String> ignoreNetherConversion; // resource IDs of blocks that will never be converted by nether zones
    private transient Set<String> ignoreNetherConversionSet = null; // transient == don't attempt to read from the json file

    /**
     * Intermediate deserialization class — Gson can't construct BlockPos directly.
     * Maps directly to your JSON spawn objects: { "id": 1, "x": 100, "y": 64, "z": 200 }
     */
    private static class MapInfoStartPos {
        int id;
        int x, y, z;

        BlockPos toBlockPos() {
            return new BlockPos(x, y, z);
        }
    }

    // --- Getters ---
    public String getName() { return name; }
    public List<String> getAuthor() { return author; }
    public String getDescription() { return description; }
    public String getVersion() { return version; }
    public String getDefaultMode() { return defaultMode; }
    public void setDefaultMode(String defaultMode) { this.defaultMode = defaultMode; }
    public Map<String, List<List<Integer>>> getModes() { return modes; }

    public boolean isNetherConversionIgnored(Block block) {
        if (ignoreNetherConversion == null || ignoreNetherConversion.isEmpty())
            return false;
        if (ignoreNetherConversionSet == null)
            ignoreNetherConversionSet = new HashSet<>(ignoreNetherConversion);
        var key = ForgeRegistries.BLOCKS.getKey(block);
        return key != null && ignoreNetherConversionSet.contains(key.toString());
    }

    private MapInfoStartPos getEntryById(int id) {
        return startPositions.stream()
                .filter(s -> s.id == id)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No spawn with id: " + id));
    }

    public List<List<BlockPos>> getTeams() {
        if (getDefaultMode().equalsIgnoreCase("none"))
            return List.of();

        List<List<Integer>> teamSpawnIds = modes.get(defaultMode);
        if (teamSpawnIds == null) return null;

        List<List<BlockPos>> teams = new java.util.ArrayList<>();
        for (List<Integer> teamSpawnId : teamSpawnIds) {
            List<BlockPos> team = teamSpawnId.stream()
                    .map(id -> getEntryById(id).toBlockPos())
                    .collect(Collectors.toList());
            teams.add(team);
        }
        return teams;
    }

    public boolean supportsMode(String mode) {
        return mode.equalsIgnoreCase("none") ||  modes != null && modes.containsKey(mode);
    }
}