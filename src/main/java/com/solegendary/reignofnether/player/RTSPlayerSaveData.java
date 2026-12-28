package com.solegendary.reignofnether.player;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.TradeAction;
import com.solegendary.reignofnether.ability.abilities.TradeResources;
import com.solegendary.reignofnether.faction.Faction;
import com.solegendary.reignofnether.faction.Factions;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import java.util.Random;

public class RTSPlayerSaveData extends SavedData {

    public final ArrayList<RTSPlayer> rtsPlayers = new ArrayList<>();
    public final Map<String, String> soldierOf = new HashMap<>();     // PlayerRoles, soldier -> owner
    public final Map<String, String> coCommanderOf = new HashMap<>(); // PlayerRoles, co-commander -> owner
    public final Map<String, String> seatOccupants = new HashMap<>(); // StartPosServerEvents, seat name -> occupant

    // match state that used to live only in memory, so a saved game resumes as it was left
    public final Map<String, Set<String>> alliances = new HashMap<>();
    public final Set<String> alliedControl = new HashSet<>();
    public boolean rtsLocked = false;
    public long rtsGameTicks = 0;
    public boolean fogEnabled = false;
    public boolean matchEnded = false; // won already: nothing to resume

    private static RTSPlayerSaveData create() {
        return new RTSPlayerSaveData();
    }

    @Nonnull
    public static RTSPlayerSaveData getInstance(LevelAccessor level) {
        MinecraftServer server = level.getServer();
        if (server == null) {
            return create();
        }
        return server.overworld()
            .getDataStorage()
            .computeIfAbsent(RTSPlayerSaveData::load, RTSPlayerSaveData::create, "saved-rtsplayer-data");
    }

    public static RTSPlayerSaveData load(CompoundTag tag) {
        ReignOfNether.LOGGER.info("RTSPlayerSaveData.load");

        RTSPlayerSaveData data = create();
        ListTag ltag = (ListTag) tag.get("rtsplayers");

        if (ltag != null) {
            for (Tag ctag : ltag) {
                CompoundTag ptag = (CompoundTag) ctag;

                String name = ptag.getString("name");
                int id = ptag.getInt("id");
                int ticksWithoutCapitol = ptag.getInt("ticksWithoutCapitol");
                int beaconOwnerTicks = ptag.getInt("beaconOwnerTicks");
                Faction faction;
                try {
                    faction = Factions.getFaction(ResourceLocation.parse(ptag.getString("faction")));
                } catch (Exception e) {
                    faction = switch (ptag.getString("faction")) {
                        case "VILLAGERS" -> Factions.VILLAGERS;
                        case "MONSTERS" -> Factions.MONSTERS;
                        case "PIGLINS" -> Factions.PIGLINS;
	                    default -> Factions.NEUTRAL;
                    };
                }
                int[] scores = ptag.contains("scores") ? ptag.getIntArray("scores") : new RTSPlayerScores().getScoreListAsArray();

                Map<TradeAction, Integer> tradeRates = new HashMap<>();
                tradeRates.put(TradeAction.FOOD_FOR_EMERALD, ptag.contains("foodEmeraldRate") ? ptag.getInt("foodEmeraldRate") : TradeResources.START_SELL_RATE);
                tradeRates.put(TradeAction.EMERALD_FOR_FOOD, ptag.contains("emeraldFoodRate") ? ptag.getInt("emeraldFoodRate") : TradeResources.START_BUY_RATE);
                tradeRates.put(TradeAction.WOOD_FOR_EMERALD, ptag.contains("woodEmeraldRate") ? ptag.getInt("woodEmeraldRate") : TradeResources.START_SELL_RATE);
                tradeRates.put(TradeAction.EMERALD_FOR_WOOD, ptag.contains("emeraldWoodRate") ? ptag.getInt("emeraldWoodRate") : TradeResources.START_BUY_RATE);
                tradeRates.put(TradeAction.ORE_FOR_EMERALD, ptag.contains("oreEmeraldRate") ? ptag.getInt("oreEmeraldRate") : TradeResources.START_SELL_RATE);
                tradeRates.put(TradeAction.EMERALD_FOR_ORE, ptag.contains("emeraldOreRate") ? ptag.getInt("emeraldOreRate") : TradeResources.START_BUY_RATE);

                int creepScore = ptag.contains("creepScore") ? ptag.getInt("creepScore") : 0;
                int itemsDropped = ptag.contains("itemsDropped") ? ptag.getInt("itemsDropped") : 0;
                Long itemSeed = ptag.contains("itemSeed") ? ptag.getLong("itemSeed") : new Random().nextLong();
                Long raritySeed = ptag.contains("raritySeed") ? ptag.getLong("raritySeed") : new Random().nextLong();

                RTSPlayer rtsPlayer = RTSPlayer.getFromSave(
                        name, id, ticksWithoutCapitol, faction,
                        beaconOwnerTicks, scores,
                        tradeRates, creepScore, itemsDropped, itemSeed, raritySeed
                );
                rtsPlayer.startPosColorId = ptag.getInt("startPosColorId");
                rtsPlayer.botWavesSent = ptag.getInt("botWavesSent");
                if (ptag.contains("isDogPerson"))
                    rtsPlayer.isDogPerson = ptag.getBoolean("isDogPerson");
                for (int size : ptag.getIntArray("armyTimeline")) // empty in older saves
                    rtsPlayer.armyTimeline.add(size);
                data.rtsPlayers.add(rtsPlayer);

                ReignOfNether.LOGGER.info("RTSPlayerSaveData.load: " + name + "|" + id + "|" + faction);
            }
        }
        readNames(tag.getCompound("soldierOf"), data.soldierOf);
        readNames(tag.getCompound("coCommanderOf"), data.coCommanderOf);
        readNames(tag.getCompound("seatOccupants"), data.seatOccupants);

        CompoundTag match = tag.getCompound("match");
        CompoundTag allies = match.getCompound("alliances");
        for (String owner : allies.getAllKeys())
            for (Tag ally : allies.getList(owner, Tag.TAG_STRING))
                data.alliances.computeIfAbsent(owner, k -> new HashSet<>()).add(ally.getAsString());
        for (Tag t : match.getList("alliedControl", Tag.TAG_STRING))
            data.alliedControl.add(t.getAsString());
        data.rtsLocked = match.getBoolean("rtsLocked");
        data.rtsGameTicks = match.getLong("rtsGameTicks");
        data.fogEnabled = match.getBoolean("fogEnabled");
        data.matchEnded = match.getBoolean("matchEnded");
        return data;
    }

    private static void readNames(CompoundTag tag, Map<String, String> into) {
        for (String k : tag.getAllKeys())
            into.put(k, tag.getString(k));
    }

    private static CompoundTag writeNames(Map<String, String> from) {
        CompoundTag tag = new CompoundTag();
        from.forEach(tag::putString);
        return tag;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        //ReignOfNether.LOGGER.info("RTSPlayerSaveData.save");

        ListTag list = new ListTag();
        this.rtsPlayers.forEach(p -> {
            CompoundTag cTag = new CompoundTag();
            cTag.putString("name", p.name);
            cTag.putInt("id", p.id);
            cTag.putInt("ticksWithoutCapitol", p.ticksWithoutCapitol);
            cTag.putInt("beaconOwnerTicks", p.beaconOwnerTicks);
            cTag.putString("faction", p.faction.key.toString());
            cTag.putIntArray("scores", p.scores.getScoreListAsArray());
            cTag.putInt("foodEmeraldRate", p.tradeRates.get(TradeAction.FOOD_FOR_EMERALD));
            cTag.putInt("emeraldFoodRate", p.tradeRates.get(TradeAction.EMERALD_FOR_FOOD));
            cTag.putInt("woodEmeraldRate", p.tradeRates.get(TradeAction.WOOD_FOR_EMERALD));
            cTag.putInt("emeraldWoodRate", p.tradeRates.get(TradeAction.EMERALD_FOR_WOOD));
            cTag.putInt("oreEmeraldRate", p.tradeRates.get(TradeAction.ORE_FOR_EMERALD));
            cTag.putInt("emeraldOreRate", p.tradeRates.get(TradeAction.EMERALD_FOR_ORE));
            cTag.putInt("creepScore", p.creepScore);
            cTag.putInt("itemsDropped", p.itemsDropped);
            cTag.putLong("itemSeed", p.itemSeed);
            cTag.putLong("raritySeed", p.raritySeed);
            cTag.putInt("startPosColorId", p.startPosColorId);
            cTag.putInt("botWavesSent", p.botWavesSent);
            cTag.putBoolean("isDogPerson", p.isDogPerson);
            cTag.putIntArray("armyTimeline", p.armyTimeline);
            list.add(cTag);

            //ReignOfNether.LOGGER.info("RTSPlayerSaveData.save: " + p.name + "|" + p.id + "|" + p.faction);
        });
        tag.put("rtsplayers", list);
        tag.put("soldierOf", writeNames(soldierOf));
        tag.put("coCommanderOf", writeNames(coCommanderOf));
        tag.put("seatOccupants", writeNames(seatOccupants));

        CompoundTag match = new CompoundTag();
        CompoundTag allies = new CompoundTag();
        alliances.forEach((owner, set) -> {
            ListTag l = new ListTag();
            set.forEach(a -> l.add(StringTag.valueOf(a)));
            allies.put(owner, l);
        });
        match.put("alliances", allies);
        ListTag control = new ListTag();
        alliedControl.forEach(a -> control.add(StringTag.valueOf(a)));
        match.put("alliedControl", control);
        match.putBoolean("rtsLocked", rtsLocked);
        match.putLong("rtsGameTicks", rtsGameTicks);
        match.putBoolean("fogEnabled", fogEnabled);
        match.putBoolean("matchEnded", matchEnded);
        tag.put("match", match);
        return tag;
    }

    public void save() {
        this.setDirty();
    }
}
