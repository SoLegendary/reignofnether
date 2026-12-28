package com.solegendary.reignofnether.survival.special;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.ability.abilities.ThrowLingeringHarmingPotion;
import com.solegendary.reignofnether.alliance.AlliancesServerEvents;
import com.solegendary.reignofnether.building.Building;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingServerEvents;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.building.Buildings;
import com.solegendary.reignofnether.faction.Faction;
import com.solegendary.reignofnether.faction.Factions;
import com.solegendary.reignofnether.items.UnitItem;
import com.solegendary.reignofnether.items.UnitItems;
import com.solegendary.reignofnether.player.PlayerServerEvents;
import com.solegendary.reignofnether.player.RTSPlayer;
import com.solegendary.reignofnether.registrars.AttributeRegistrar;
import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.resources.Resources;
import com.solegendary.reignofnether.resources.ResourcesServerEvents;
import com.solegendary.reignofnether.survival.SurvivalServerEvents;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.RangedAttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.interfaces.WorkerUnit;
import com.solegendary.reignofnether.unit.units.villagers.WitchUnit;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Runs: winning wave defense with a beacon lets you carry 5% of your resources into a new world, where you pick one of
 * three modifiers (a random good effect with a random bad one). They add up over the run. What's carried waits in a file outside of any world.
 */
public class Run {

    enum Good { RESOURCES, BROADSWORDS, HERO_ITEM, HERO, FOOD, ORE, WOOD, UNITS, TOWN_HP, WATCHTOWER, MARKET }
    enum Bad { SPECIALS, POP, HEROES, RANGED_DAMAGE, MELEE_HP, SPEED, PORTAL, WAVE_TWO, CREEPERS, FIRE_WALLS, WITCHES }

    static final String KEY = "survival.reignofnether.run.";
    private static final double KEPT = 0.05;
    private static final int OFFERS = 3;
    private static final int TOWN_HP_BONUS = 100;
    static final float MORE_POP = 0.25f;
    private static final long NEW_WORLD_TICKS = 24000; // older worlds can't be used to continue a run
    private static final String TAG_BUFFED = "ronRunBuffed";

    private static final Random random = new Random();

    // every modifier picked so far, and how often: set on the server, and on every client by RunPacket
    private static volatile Map<Good, Integer> goods = Map.of();
    private static volatile Map<Bad, Integer> bads = Map.of();
    private static volatile Set<BlockPos> towns = Set.of();

    private static ServerLevel level = null;
    private static boolean firstLoad = false; // this world has never been played before
    private static long ticks = 0;

    static int count(Good g) { return goods.getOrDefault(g, 0); }
    static int count(Bad b) { return bads.getOrDefault(b, 0); }
    static boolean is(Good g) { return count(g) > 0; }
    static boolean is(Bad b) { return count(b) > 0; }

    static List<String> activeKeys() {
        List<String> keys = new ArrayList<>();
        goods.forEach((g, n) -> keys.addAll(Collections.nCopies(n, KEY + "good." + id(g))));
        bads.forEach((b, n) -> keys.addAll(Collections.nCopies(n, KEY + "bad." + id(b))));
        return keys;
    }

    // ------------------------------------------------------------------ called by the rest of the mod

    // Building.getMaxHealth: each player's first town center
    public static double maxHealth(double normal, BuildingPlacement placement) {
        return !towns.isEmpty() && placement.isCapitol && towns.contains(placement.originPos) ? normal + TOWN_HP_BONUS * count(Good.TOWN_HP) : normal;
    }

    // for gathered resources that are being dropped off
    public static void gather(Resources res) {
        if (is(Good.RESOURCES) && PlayerServerEvents.isRTSPlayer(res.ownerName)) {
            res.food = plusTenPercent(res.food);
            res.wood = plusTenPercent(res.wood);
            res.ore = plusTenPercent(res.ore);
            res.emerald = plusTenPercent(res.emerald);
        }
        ResourcesServerEvents.addSubtractResources(res);
    }

    // small loads still average out to 10%
    private static int plusTenPercent(int amount) {
        return amount <= 0 ? amount : amount + (int) (amount * 0.1 * count(Good.RESOURCES) + random.nextDouble());
    }

    // Wave.getNumPortals: only piglin waves use it
    public static int portals(int normal) { return normal + count(Bad.PORTAL); }

    // MonsterWaveSpawner and IllagerWaveSpawner.getRandomUnitOfTier
    public static EntityType<? extends Mob> monster(EntityType<? extends Mob> type) {
        return is(Bad.CREEPERS) && random.nextInt(5) == 0 ? EntityRegistrar.CREEPER_UNIT.get() : type;
    }
    public static EntityType<? extends Mob> illager(EntityType<? extends Mob> type) {
        return is(Bad.WITCHES) && random.nextInt(5) == 0 ? EntityRegistrar.WITCH_UNIT.get() : type;
    }

    // the same for the special and hero waves' own unit lists
    static List<EntityType<?>> extras(List<EntityType<?>> pool) {
        List<EntityType<?>> all = new ArrayList<>(pool);
        EntityType<?> extra = null;
        if (is(Bad.CREEPERS) && (pool.contains(EntityRegistrar.ZOMBIE_UNIT.get()) || pool.contains(EntityRegistrar.STRAY_UNIT.get())))
            extra = EntityRegistrar.CREEPER_UNIT.get();
        if (is(Bad.WITCHES) && pool.contains(EntityRegistrar.VINDICATOR_UNIT.get()))
            extra = EntityRegistrar.WITCH_UNIT.get();
        for (int i = 0; extra != null && i < Math.max(1, pool.size() / 4); i++)
            all.add(extra);
        return all;
    }

    // PlayerServerEvents.beaconVictory
    public static void beaconWin(String winner) {
        if (level == null || !SurvivalServerEvents.isEnabled())
            return;
        RunSaveData data = RunSaveData.get(level);
        if (!data.get("won").isEmpty())
            return; // one world, one win
        Properties next = new Properties();
        Set<String> winners = new HashSet<>(AlliancesServerEvents.getAllAllies(winner));
        winners.add(winner);
        for (Resources r : ResourcesServerEvents.resourcesList) {
            if (!winners.contains(r.ownerName) || !PlayerServerEvents.isRTSPlayer(r.ownerName))
                continue;
            int[] kept = {kept(r.food), kept(r.wood), kept(r.ore), kept(r.emerald)};
            next.setProperty("carry." + r.ownerName, kept[0] + "," + kept[1] + "," + kept[2] + "," + kept[3]);
            PlayerServerEvents.sendMessageToAllPlayersNoNewlines(KEY + "kept", true, r.ownerName, kept[0], kept[1], kept[2]);
        }
        next.setProperty("offers", rollOffers(random, goods.keySet(), bads.keySet()));
        // modifiers stack from world to world
        next.setProperty("good", data.get("good"));
        next.setProperty("bad", data.get("bad"));
        next.setProperty("world", String.valueOf(worldNumber(data) + 1));
        try {
            Files.writeString(file(), RunSaveData.write(next));
            data.set("won", "yes"); // it can't be carried on in this same world
            PlayerServerEvents.sendMessageToAllPlayers(KEY + "won", 0xFFAA00, true);
            syncAll(true);
        } catch (Exception e) {
            ReignOfNether.LOGGER.error("couldn't save the run to " + file(), e);
            PlayerServerEvents.sendMessageToAllPlayersNoNewlines(KEY + "save_failed");
        }
    }

    private static int worldNumber(RunSaveData data) {
        return data.get("world").isEmpty() ? 1 : Integer.parseInt(data.get("world"));
    }

    private static int kept(int amount) { return Math.max(0, (int) (amount * KEPT)); }

    // three different good effects, each with a different bad one; none that are already active, until those run out
    static String rollOffers(Random r, Set<Good> heldGoods, Set<Bad> heldBads) {
        List<Good> goods = new ArrayList<>(List.of(Good.values()));
        List<Bad> bads = new ArrayList<>(List.of(Bad.values()));
        if (goods.size() - heldGoods.size() >= OFFERS)
            goods.removeAll(heldGoods);
        if (bads.size() - heldBads.size() >= OFFERS)
            bads.removeAll(heldBads);
        Collections.shuffle(goods, r);
        Collections.shuffle(bads, r);
        List<String> offers = new ArrayList<>();
        for (int i = 0; i < OFFERS; i++)
            offers.add(id(goods.get(i)) + "," + id(bads.get(i)));
        return String.join(";", offers);
    }

    private static String id(Enum<?> e) { return e.name().toLowerCase(Locale.ROOT); }

    private static Path file() { return FMLPaths.CONFIGDIR.get().resolve("reignofnether-run.properties"); }

    // ------------------------------------------------------------------ state

    static void readActive(Properties p) {
        Map<Good, Integer> newGoods = new EnumMap<>(Good.class);
        Map<Bad, Integer> newBads = new EnumMap<>(Bad.class);
        for (String held : p.getProperty("good", "").split(";"))
            for (Good g : Good.values())
                if (id(g).equals(held))
                    newGoods.merge(g, 1, Integer::sum);
        for (String held : p.getProperty("bad", "").split(";"))
            for (Bad b : Bad.values())
                if (id(b).equals(held))
                    newBads.merge(b, 1, Integer::sum);
        goods = newGoods;
        bads = newBads;
        Set<BlockPos> set = new HashSet<>();
        for (String town : p.getProperty("towns", "").split(";")) {
            String[] xyz = town.split(",");
            if (xyz.length == 3)
                set.add(new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2])));
        }
        towns = set;
    }

    private static List<String> list(RunSaveData data, String key) {
        String value = data.get(key);
        return value.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(value.split(";")));
    }

    private static void addTo(RunSaveData data, String key, String value) {
        List<String> all = list(data, key);
        all.add(value);
        data.set(key, String.join(";", all));
    }

    private static void sync(ServerPlayer player) { sync(player, false, false); }

    private static void sync(ServerPlayer player, boolean popup, boolean waveDefense) {
        RunSaveData data = RunSaveData.get(level);
        Properties p = new Properties();
        for (String key : new String[]{"good", "bad", "towns", "offers"})
            p.setProperty(key, data.get(key));
        String name = player.getName().getString();
        RTSPlayer rtsPlayer = PlayerServerEvents.getRTSPlayer(name);
        if (rtsPlayer != null && list(data, "heroes").contains(name))
            p.setProperty("heroes", String.join(",", heroesOf(rtsPlayer.faction).keySet()));
        // only whoever is hosting can make the next world
        if (!data.get("won").isEmpty() && Files.exists(file()) && level.getServer().isSingleplayerOwner(player.getGameProfile())) {
            p.setProperty("next", "RTS Run " + (worldNumber(data) + 1));
            if (popup)
                p.setProperty("popup", "yes");
        }
        if (waveDefense)
            p.setProperty("mode", "wave_defense");
        RunPacket.send(player, RunSaveData.write(p));
    }

    private static void syncAll() { syncAll(false); }

    private static void syncAll(boolean popup) {
        for (ServerPlayer player : new ArrayList<>(PlayerServerEvents.players))
            sync(player, popup, false);
    }

    // ------------------------------------------------------------------ events

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent evt) {
        level = evt.getServer().getLevel(Level.OVERWORLD);
        if (level == null)
            return;
        firstLoad = !evt.getServer().isDedicatedServer() && level.getGameTime() < 20;
        RunSaveData data = RunSaveData.get(level);
        boolean fileExists = Files.exists(file());
        if (!data.get("offers").isEmpty() && !fileExists) {
            data.set("offers", ""); // used up in another world
        } else if (data.get("offers").isEmpty() && fileExists && data.get("good").isEmpty() && data.get("won").isEmpty() && level.getGameTime() < NEW_WORLD_TICKS) {
            try {
                Properties next = RunSaveData.parse(Files.readString(file()));
                for (String key : next.stringPropertyNames())
                    data.set(key, next.getProperty(key));
            } catch (Exception e) {
                ReignOfNether.LOGGER.error("couldn't read the run from " + file(), e);
            }
        }
        readActive(data.values);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent evt) {
        level = null;
        firstLoad = false;
        readActive(new Properties());
    }

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent evt) {
        if (level == null || !(evt.getEntity() instanceof ServerPlayer player))
            return;
        // a brand new single player world starts out on wave defense
        boolean waveDefense = firstLoad && level.getServer().isSingleplayerOwner(player.getGameProfile());
        if (waveDefense)
            firstLoad = false;
        sync(player, false, waveDefense);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent evt) {
        if (evt.phase != TickEvent.Phase.END || evt.level != level || ++ticks % 10 != 3)
            return;
        RunSaveData data = RunSaveData.get(level);
        List<RTSPlayer> players = new ArrayList<>(PlayerServerEvents.rtsPlayers);
        players.removeIf(p -> p.faction == null || Factions.NONE.equals(p.faction));

        if (!data.get("offers").isEmpty()) {
            // the match has started without a pick: ask again
            if (!players.isEmpty() && data.get("reminded").isEmpty()) {
                data.set("reminded", "yes");
                PlayerServerEvents.sendMessageToAllPlayersNoNewlines(KEY + "reminder", true);
                syncAll();
            }
            return;
        }
        if (goods.isEmpty())
            return;
        if (players.isEmpty()) {
            // the match was reset: the next one in this world starts with the same bonuses
            if (!data.get("started").isEmpty()) {
                for (String key : new String[]{"started", "based", "towns", "heroes", "wave_two"})
                    data.set(key, "");
                readActive(data.values);
                syncAll();
            }
            return;
        }
        if (!SurvivalServerEvents.isEnabled())
            return;

        if (is(Bad.WAVE_TWO) && data.get("wave_two").isEmpty()) {
            data.set("wave_two", "done");
            int first = 1 + count(Bad.WAVE_TWO);
            if (SurvivalServerEvents.nextWave.number < first)
                SurvivalServerEvents.setWaveNumber(first);
        }
        for (RTSPlayer player : players) {
            if (!list(data, "started").contains(player.name)) {
                LivingEntity worker = firstWorker(player.name);
                if (worker != null) {
                    addTo(data, "started", player.name);
                    startBonus(data, player, worker);
                }
            }
            if (!list(data, "based").contains(player.name)) {
                BuildingPlacement town = firstTown(player.name);
                if (town != null) {
                    addTo(data, "based", player.name);
                    townBonus(data, player, town);
                }
            }
        }
        buffEnemies();
    }

    @SubscribeEvent
    public static void onRegisterCommand(RegisterCommandsEvent evt) {
        // /rts-pick shows the choice again, /rts-pick 1|2|3 chooses
        LiteralArgumentBuilder<CommandSourceStack> pick = Commands.literal("rts-pick");
        pick.executes(ctx -> {
            if (level == null || !(ctx.getSource().getEntity() instanceof ServerPlayer player))
                return 0;
            sync(player);
            return 1;
        });
        for (int i = 0; i < OFFERS; i++) {
            int index = i;
            LiteralArgumentBuilder<CommandSourceStack> option = Commands.literal(String.valueOf(i + 1));
            option.executes(ctx -> ctx.getSource().getEntity() instanceof ServerPlayer player ? pick(player, index) : 0);
            pick.then(option);
        }
        evt.getDispatcher().register(pick);

        LiteralArgumentBuilder<CommandSourceStack> hero = Commands.literal("rts-hero");
        for (Faction faction : List.of(Factions.VILLAGERS, Factions.MONSTERS, Factions.PIGLINS))
            for (String id : heroesOf(faction).keySet()) {
                LiteralArgumentBuilder<CommandSourceStack> option = Commands.literal(id);
                option.executes(ctx -> ctx.getSource().getEntity() instanceof ServerPlayer player ? pickHero(player, id) : 0);
                hero.then(option);
            }
        evt.getDispatcher().register(hero);

        // for testing: ends the match as if the beacon had won it
        LiteralArgumentBuilder<CommandSourceStack> win = Commands.literal("rts-beacon-win");
        win.requires(s -> s.hasPermission(2));
        win.executes(ctx -> {
            if (!(ctx.getSource().getEntity() instanceof ServerPlayer player) || !SurvivalServerEvents.isEnabled() ||
                    !PlayerServerEvents.isRTSPlayer(player.getName().getString()))
                return 0;
            PlayerServerEvents.beaconVictory(player.getName().getString());
            return 1;
        });
        evt.getDispatcher().register(win);
    }

    private static int pick(ServerPlayer player, int index) {
        if (level == null)
            return 0;
        RunSaveData data = RunSaveData.get(level);
        List<String> offers = list(data, "offers");
        if (index >= offers.size())
            return 0;
        String[] offer = offers.get(index).split(",");
        addTo(data, "good", offer[0]);
        addTo(data, "bad", offer[1]);
        data.set("offers", "");
        readActive(data.values);
        try {
            Files.deleteIfExists(file()); // this run now lives in this world
        } catch (Exception e) {
            ReignOfNether.LOGGER.error("couldn't delete " + file(), e);
        }
        level.getDataStorage().save(); // save
        PlayerServerEvents.sendMessageToAllPlayersNoNewlines(KEY + "picked", true, player.getName().getString());
        PlayerServerEvents.sendMessageToAllPlayersNoNewlines(KEY + "good." + offer[0]);
        PlayerServerEvents.sendMessageToAllPlayersNoNewlines(KEY + "bad." + offer[1]);
        syncAll();
        return 1;
    }

    // ------------------------------------------------------------------ good effects

    private static void startBonus(RunSaveData data, RTSPlayer player, LivingEntity worker) {
        String name = player.name;
        String[] carried = data.get("carry." + name).split(",");
        if (carried.length == 4) {
            Resources res = new Resources(name, Integer.parseInt(carried[0]), Integer.parseInt(carried[1]), Integer.parseInt(carried[2]),
                    Integer.parseInt(carried[3]));
            if (res.getTotalValue() > 0)
                ResourcesServerEvents.addSubtractResources(res);
        }
        goods.forEach((g, n) -> {
            for (int i = 0; i < n; i++)
                startBonus(data, player, worker, g);
        });
        // asks for the hero, if there is one to pick
        for (ServerPlayer p : new ArrayList<>(PlayerServerEvents.players))
            if (name.equals(p.getName().getString()) && is(Good.HERO))
                sync(p);
    }

    private static void startBonus(RunSaveData data, RTSPlayer player, LivingEntity worker, Good good) {
        String name = player.name;
        switch (good) {
            case FOOD -> ResourcesServerEvents.addSubtractResources(new Resources(name, 200, 0, 0));
            case WOOD -> ResourcesServerEvents.addSubtractResources(new Resources(name, 0, 200, 0));
            case ORE -> ResourcesServerEvents.addSubtractResources(new Resources(name, 0, 0, 100));
            case BROADSWORDS -> {
                drop(worker, UnitItems.BROADSWORD);
                drop(worker, UnitItems.BROADSWORD);
            }
            case HERO_ITEM -> {
                List<UnitItem> items = new ArrayList<>();
                for (UnitItem item : UnitItems.ITEMS)
                    if (item != UnitItems.EMPTY && item != UnitItems.MERCHANT_TRIDENT && item != UnitItems.MERCHANT_SWORD &&
                            item != UnitItems.MERCHANT_CHESTPLATE && item.buyCost > 0)
                        items.add(item);
                drop(worker, items.get(random.nextInt(items.size())));
            }
            case UNITS -> {
                List<EntityType<?>> units = unitsOf(player.faction);
                for (int i = 0; i < 2; i++)
                    spawn(name, units.get(random.nextInt(units.size())), worker.getX() + 3, worker.getZ() + i * 3);
            }
            case HERO -> addTo(data, "heroes", name);
            default -> { }
        }
    }

    private static int pickHero(ServerPlayer player, String id) {
        if (level == null)
            return 0;
        String name = player.getName().getString();
        RunSaveData data = RunSaveData.get(level);
        List<String> waiting = list(data, "heroes");
        RTSPlayer rtsPlayer = PlayerServerEvents.getRTSPlayer(name);
        if (rtsPlayer == null || !waiting.contains(name))
            return 0;
        EntityType<?> type = heroesOf(rtsPlayer.faction).get(id);
        LivingEntity worker = firstWorker(name);
        if (type == null || worker == null)
            return 0;
        waiting.remove(name);
        data.set("heroes", String.join(";", waiting));
        spawn(name, type, worker.getX() + 2, worker.getZ() + 2);
        if (waiting.contains(name))
            sync(player); // another one to pick
        return 1;
    }

    // things that belong next to the first town center
    private static void townBonus(RunSaveData data, RTSPlayer player, BuildingPlacement town) {
        goods.forEach((g, n) -> {
            for (int i = 0; i < (g == Good.TOWN_HP ? 1 : n); i++)
                townBonus(data, player, town, g);
        });
    }

    private static void townBonus(RunSaveData data, RTSPlayer player, BuildingPlacement town, Good good) {
        boolean villagers = Factions.VILLAGERS.equals(player.faction), monsters = Factions.MONSTERS.equals(player.faction);
        switch (good) {
            case TOWN_HP -> {
                BlockPos o = town.originPos;
                addTo(data, "towns", o.getX() + "," + o.getY() + "," + o.getZ());
                readActive(data.values);
                syncAll();
            }
            case MARKET -> placeNear(player.name, town, villagers ? Buildings.VILLAGER_MARKET : monsters ? Buildings.MONSTER_MARKET : Buildings.PIGLIN_MARKET);
            case WATCHTOWER -> {
                BuildingPlacement tower = placeNear(player.name, town,
                        villagers ? Buildings.WATCHTOWER : monsters ? Buildings.DARK_WATCHTOWER : Buildings.BASTION);
                BlockPos at = tower != null ? tower.centrePos : town.centrePos;
                spawn(player.name, villagers ? EntityRegistrar.PILLAGER_UNIT.get() : monsters ? EntityRegistrar.SKELETON_UNIT.get() :
                        EntityRegistrar.HEADHUNTER_UNIT.get(), at.getX() + 9, at.getZ());
            }
            default -> { }
        }
    }

    // the flattest ground around a point that no building is too close to, or null
    static BlockPos flatSpot(ServerLevel level, BlockPos centre, int from, int to, int half, int gap) {
        BlockPos best = null;
        int bestScore = Integer.MAX_VALUE;
        for (int distance = from; distance <= to; distance += 3)
            for (int i = 0; i < 16; i++) {
                int x = centre.getX() + (int) (Math.cos(i * Math.PI / 8) * distance);
                int z = centre.getZ() + (int) (Math.sin(i * Math.PI / 8) * distance);
                int low = 999, high = -999;
                boolean blocked = false;
                for (int dx = -half; dx <= half && !blocked; dx += 3)
                    for (int dz = -half; dz <= half && !blocked; dz += 3) {
                        BlockPos g = WaveUtils.ground(level, x + dx, z + dz);
                        low = Math.min(low, g.getY());
                        high = Math.max(high, g.getY());
                        String block = WaveUtils.blockName(level.getBlockState(g));
                        blocked = block.equals("water") || block.equals("lava");
                    }
                for (BuildingPlacement b : BuildingServerEvents.getBuildings())
                    if (Math.hypot(b.centrePos.getX() - x, b.centrePos.getZ() - z) < gap)
                        blocked = true;
                int score = (high - low) * 10 + distance;
                if (!blocked && score < bestScore) {
                    bestScore = score;
                    best = WaveUtils.ground(level, x, z);
                }
            }
        return best;
    }

    private static BuildingPlacement placeNear(String owner, BuildingPlacement town, Building building) {
        BlockPos best = flatSpot(level, town.centrePos, 18, 30, 6, 14);
        if (best == null)
            best = WaveUtils.ground(level, town.centrePos.getX() + 18, town.centrePos.getZ());
        BuildingPlacement placed = BuildingServerEvents.placeBuilding(building, best.offset(-4, 0, -4), Rotation.NONE, owner,
                new int[0], false, false, true, true);
        if (placed != null) {
            placed.selfBuilding = true;
            BuildingUtils.clearBuildingArea(placed);
        }
        return placed;
    }

    private static LivingEntity firstWorker(String owner) {
        for (LivingEntity le : new ArrayList<>(UnitServerEvents.getAllUnits()))
            if (le instanceof WorkerUnit && le instanceof Unit unit && owner.equals(unit.getOwnerName()) && WaveUtils.alive(le))
                return le;
        return null;
    }

    private static BuildingPlacement firstTown(String owner) {
        for (BuildingPlacement b : BuildingServerEvents.getBuildings())
            if (b.isCapitol && owner.equals(b.ownerName))
                return b;
        return null;
    }

    @SuppressWarnings("unchecked")
    private static void spawn(String owner, EntityType<?> type, double x, double z) {
        UnitServerEvents.spawnMob((EntityType<? extends Mob>) type, level, WaveUtils.ground(level, x, z).offset(0, 1, 0), owner);
    }

    // only heroes can pick items up, so they have to lie there until there is one
    private static void drop(LivingEntity at, UnitItem item) {
        ItemStack stack = item.getNewItemStack();
        ItemEntity entity = new ItemEntity(level, at.getX(), at.getY() + 0.5, at.getZ(), stack);
        entity.lifespan = Integer.MAX_VALUE;
        level.addFreshEntity(entity);
    }

    private static Map<String, EntityType<?>> heroesOf(Faction faction) {
        Map<String, EntityType<?>> heroes = new LinkedHashMap<>();
        if (Factions.VILLAGERS.equals(faction)) {
            heroes.put("royal_guard_unit", EntityRegistrar.ROYAL_GUARD_UNIT.get());
            heroes.put("enchanter_unit", EntityRegistrar.ENCHANTER_UNIT.get());
            heroes.put("golem_smith_unit", EntityRegistrar.GOLEM_SMITH_UNIT.get());
        } else if (Factions.MONSTERS.equals(faction)) {
            heroes.put("necromancer_unit", EntityRegistrar.NECROMANCER_UNIT.get());
            heroes.put("wretched_wraith_unit", EntityRegistrar.WRETCHED_WRAITH_UNIT.get());
        } else if (Factions.PIGLINS.equals(faction)) {
            heroes.put("piglin_merchant_unit", EntityRegistrar.PIGLIN_MERCHANT_UNIT.get());
            heroes.put("wildfire_unit", EntityRegistrar.WILDFIRE_UNIT.get());
            heroes.put("witherborn_unit", EntityRegistrar.WITHERBORN_UNIT.get());
        }
        return heroes;
    }

    // everything a faction trains, apart from workers, scouts and heroes
    private static List<EntityType<?>> unitsOf(Faction faction) {
        if (Factions.VILLAGERS.equals(faction))
            return List.of(EntityRegistrar.VINDICATOR_UNIT.get(), EntityRegistrar.PILLAGER_UNIT.get(), EntityRegistrar.IRON_GOLEM_UNIT.get(),
                    EntityRegistrar.WITCH_UNIT.get(), EntityRegistrar.EVOKER_UNIT.get(), EntityRegistrar.WINDCALLER_UNIT.get(), EntityRegistrar.RAVAGER_UNIT.get());
        if (Factions.MONSTERS.equals(faction))
            return List.of(EntityRegistrar.ZOMBIE_UNIT.get(), EntityRegistrar.DROWNED_UNIT.get(), EntityRegistrar.HUSK_UNIT.get(),
                    EntityRegistrar.SKELETON_UNIT.get(), EntityRegistrar.BOGGED_UNIT.get(), EntityRegistrar.STRAY_UNIT.get(),
                    EntityRegistrar.SPIDER_UNIT.get(), EntityRegistrar.POISON_SPIDER_UNIT.get(), EntityRegistrar.CREEPER_UNIT.get(),
                    EntityRegistrar.WRAITH_UNIT.get(), EntityRegistrar.SLIME_UNIT.get(), EntityRegistrar.WARDEN_UNIT.get());
        return List.of(EntityRegistrar.BRUTE_UNIT.get(), EntityRegistrar.HEADHUNTER_UNIT.get(), EntityRegistrar.MARAUDER_UNIT.get(),
                EntityRegistrar.HOGLIN_UNIT.get(), EntityRegistrar.BLAZE_UNIT.get(), EntityRegistrar.WITHER_SKELETON_UNIT.get(),
                EntityRegistrar.MAGMA_CUBE_UNIT.get(), EntityRegistrar.GHAST_UNIT.get());
    }

    // ------------------------------------------------------------------ bad effects

    private static void buffEnemies() {
        int damage = 2 * count(Bad.RANGED_DAMAGE), hp = 10 * count(Bad.MELEE_HP);
        double speed = 0.04 * count(Bad.SPEED); // shown as 4 on the unit's stats
        if (damage == 0 && hp == 0 && speed == 0 && !is(Bad.WITCHES))
            return;
        for (LivingEntity le : WaveDirector.unitsOf(true)) {
            if (WaveUtils.tag(le, TAG_BUFFED))
                continue;
            WaveUtils.setTag(le, TAG_BUFFED);
            boolean ranged = le instanceof RangedAttackerUnit;
            if (damage > 0 && ranged && !(le instanceof WitchUnit)) // witches only do damage through their potions
                WaveUtils.addBase(le, AttributeRegistrar.ATTACK_DAMAGE.get(), damage);
            if (hp > 0 && !ranged && le instanceof AttackerUnit)
                WaveUtils.addMaxHealth(le, hp);
            if (speed > 0)
                WaveUtils.addBase(le, Attributes.MOVEMENT_SPEED, speed);
            armWitch(le);
        }
    }

    // witches do nothing until one of their potions is on autocast
    static void armWitch(LivingEntity le) {
        if (!(le instanceof WitchUnit witch) || witch.getAutocastPotion() != null)
            return;
        for (Ability ability : ((Unit) witch).getAbilities().get())
            if (ability instanceof ThrowLingeringHarmingPotion)
                ability.setAutocast(true, (Unit) witch);
    }
}
