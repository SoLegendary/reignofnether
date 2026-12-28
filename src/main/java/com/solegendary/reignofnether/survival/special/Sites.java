package com.solegendary.reignofnether.survival.special;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.solegendary.reignofnether.building.BuildingBlock;
import com.solegendary.reignofnether.building.BuildingBlockData;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingServerEvents;
import com.solegendary.reignofnether.player.PlayerServerEvents;
import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.resources.Resources;
import com.solegendary.reignofnether.resources.ResourcesClientboundPacket;
import com.solegendary.reignofnether.resources.ResourcesServerEvents;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.units.monsters.SlimeUnit;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;

/**
 * Plains villages, mining outposts and soul sand camps, plus the creepers and slimes that roam jungles and swamps.
 *
 * Units keep the chunks around them loaded forever, so none of this can be spawned by world generation (it would load
 * the whole map). Each spot is worked out from the world seed and only built once a player comes close to it.
 */
public class Sites {

    private enum Kind {
        VILLAGE(640), OUTPOST(512), SOUL(320), DESERT_VILLAGE(512), GRAVEYARD(256);
        final int cell; // at most one per square of this many blocks
        Kind(int cell) { this.cell = cell; }
    }

    private static final int BUILD_RANGE = 170;
    private static final int KEEP_AWAY_FROM_BASES = 60;

    private static final String TAG_FOOD = "ronSiteFood";
    private static final String TAG_WOOD = "ronSiteWood";
    private static final String TAG_ORE = "ronSiteOre";
    private static final String TAG_VILLAGE = "ronSiteVillage";
    private static final String TAG_ROAMER = "ronSiteRoamer";

    private static final int VILLAGER_FOOD = 50;
    private static final int GRAVEYARD_WOOD = 3;
    private static final int GRAVEYARD_CHANCE = 70; // percent
    private static final int WITHER_SKELETON_ORE = 75;
    private static final int WITHERBORN_ORE = 400;
    private static final int MAX_ROAMERS = 6; // around each player

    private static final Random random = new Random();
    private static final Map<String, Optional<BlockPos>> found = new HashMap<>();
    private static long ticks = 0;

    // ------------------------------------------------------------------ events

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent evt) { found.clear(); }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent evt) {
        if (evt.phase != TickEvent.Phase.END || evt.level.isClientSide() || !WaveUtils.overworld(evt.level))
            return;
        ticks += 1;
        ServerLevel level = (ServerLevel) evt.level;
        if (ticks % 40 == 7)
            for (ServerPlayer player : new ArrayList<>(PlayerServerEvents.players))
                if (player.level() == level && buildNear(level, player.getX(), player.getZ()))
                    break; // one at a time
        if (ticks % 100 == 27)
            tickRoamers(level);
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent evt) {
        LivingEntity dead = evt.getEntity();
        if (dead.level().isClientSide() || !(dead instanceof Unit unit) || !unit.getOwnerName().isBlank())
            return;

        String village = WaveUtils.tagString(dead, TAG_VILLAGE);
        if (!village.isEmpty()) {
            ServerLevel level = (ServerLevel) dead.level();
            SiteSaveData data = SiteSaveData.get(level);
            if (!data.has("golem:" + village)) {
                data.add("golem:" + village);
                neutral(level, EntityRegistrar.IRON_GOLEM_UNIT.get(), dead.getOnPos());
            }
        }

        int food = WaveUtils.tagInt(dead, TAG_FOOD);
        int wood = WaveUtils.tagInt(dead, TAG_WOOD);
        int ore = WaveUtils.tagInt(dead, TAG_ORE);
        if ((food > 0 || wood > 0 || ore > 0) && evt.getSource().getEntity() instanceof Unit killer) {
            String owner = killer.getOwnerName();
            if (PlayerServerEvents.isRTSPlayer(owner)) {
                ResourcesClientboundPacket.showFloatingText(new Resources(owner, food, wood, ore), dead.getOnPos());
                ResourcesServerEvents.addSubtractResources(new Resources(owner, food, wood, ore));
            }
        }
    }

    // /rts-find village|outpost|soul|desert_village|graveyard
    @SubscribeEvent
    public static void onRegisterCommand(RegisterCommandsEvent evt) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("rts-find");
        root.requires(s -> s.hasPermission(2));
        for (Kind kind : Kind.values()) {
            String name = kind.name().toLowerCase(Locale.ROOT);
            LiteralArgumentBuilder<CommandSourceStack> option = Commands.literal(name);
            option.executes(ctx -> {
                ServerLevel level = ctx.getSource().getLevel();
                if (!WaveUtils.overworld(level) || PlayerServerEvents.players.isEmpty())
                    return 0;
                ServerPlayer player = PlayerServerEvents.players.get(0);
                if (ctx.getSource().getEntity() instanceof ServerPlayer sender)
                    player = sender;
                BlockPos best = null;
                int cx = Math.floorDiv((int) player.getX(), kind.cell), cz = Math.floorDiv((int) player.getZ(), kind.cell);
                for (int dx = -4; dx <= 4; dx++)
                    for (int dz = -4; dz <= 4; dz++) {
                        BlockPos bp = locate(level, kind, cx + dx, cz + dz);
                        if (bp != null && (best == null || flatDist(bp, player.getX(), player.getZ()) < flatDist(best, player.getX(), player.getZ())))
                            best = bp;
                    }
                if (best == null)
                    PlayerServerEvents.sendMessageToAllPlayersNoNewlines("survival.reignofnether.special.find_none", false, name);
                else
                    PlayerServerEvents.sendMessageToAllPlayersNoNewlines("survival.reignofnether.special.find", false, name, best.getX(), best.getZ());
                return 1;
            });
            root.then(option);
        }
        evt.getDispatcher().register(root);
    }

    // ------------------------------------------------------------------ finding spots

    private static boolean buildNear(ServerLevel level, double px, double pz) {
        SiteSaveData data = SiteSaveData.get(level);
        for (Kind kind : Kind.values()) {
            int cx = Math.floorDiv((int) px, kind.cell), cz = Math.floorDiv((int) pz, kind.cell);
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    String id = kind.name() + ":" + (cx + dx) + ":" + (cz + dz);
                    if (data.has(id))
                        continue;
                    BlockPos site = locate(level, kind, cx + dx, cz + dz);
                    if (site == null || flatDist(site, px, pz) > BUILD_RANGE || !allLoaded(level, site))
                        continue;
                    data.add(id);
                    if (nearBuilding(site, KEEP_AWAY_FROM_BASES))
                        continue; // someone has already settled here
                    switch (kind) {
                        case VILLAGE -> buildVillage(level, site, id, false);
                        case OUTPOST -> buildOutpost(level, site);
                        case SOUL -> spawnSoulCamp(level, site);
                        case DESERT_VILLAGE -> buildVillage(level, site, id, true);
                        case GRAVEYARD -> buildGraveyard(level, site);
                    }
                    return true;
                }
        }
        return false;
    }

    private static BlockPos locate(ServerLevel level, Kind kind, int cx, int cz) {
        return found.computeIfAbsent(kind + ":" + cx + ":" + cz, k -> Optional.ofNullable(search(level, kind, cx, cz))).orElse(null);
    }

    private static BlockPos search(ServerLevel level, Kind kind, int cx, int cz) {
        Random r = new Random(level.getSeed() * 31 + cx * 341873128712L + cz * 132897987541L + kind.ordinal() * 7919L);
        if (kind == Kind.GRAVEYARD && r.nextInt(100) >= GRAVEYARD_CHANCE)
            return null;
        BlockPos best = null;
        int bestScore = 0;
        for (int i = 0; i < 48; i++) {
            int x = cx * kind.cell + r.nextInt(kind.cell);
            int z = cz * kind.cell + r.nextInt(kind.cell);
            switch (kind) {
                case VILLAGE -> {
                    if (WaveUtils.biomeIs(level, x, z, "rts_plains") && ring(level, x, z, 26, "rts_plains") == 8)
                        return new BlockPos(x, 0, z);
                }
                case OUTPOST -> {
                    if (!WaveUtils.biomeIs(level, x, z, "rts_mountain") && ring(level, x, z, 20, "rts_mountain") == 0 &&
                            ring(level, x, z, 20, "rts_river") == 0 && ring(level, x, z, 48, "rts_mountain") >= 2)
                        return new BlockPos(x, 0, z);
                }
                // a soul sand desert elsewhere in the same desert is fine
                case DESERT_VILLAGE -> {
                    if (WaveUtils.biomeIs(level, x, z, "rts_desert") && ring(level, x, z, 26, "rts_desert") == 8)
                        return new BlockPos(x, 0, z);
                }
                case GRAVEYARD -> {
                    if (WaveUtils.biomeIs(level, x, z, "rts_mushroom") && ring(level, x, z, 13, "rts_mushroom") == 8)
                        return new BlockPos(x, 0, z);
                }
                case SOUL -> {
                    if (!WaveUtils.biomeIs(level, x, z, "rts_soul_desert"))
                        continue;
                    // the spot deepest inside the soul sand
                    int score = 1 + ring(level, x, z, 12, "rts_soul_desert") + ring(level, x, z, 28, "rts_soul_desert");
                    if (score > bestScore && score >= 8) {
                        best = new BlockPos(x, 0, z);
                        bestScore = score;
                    }
                }
            }
        }
        return best;
    }

    private static int ring(ServerLevel level, int x, int z, int radius, String biome) {
        int hits = 0;
        for (int i = 0; i < 8; i++)
            if (WaveUtils.biomeIs(level, x + (int) (Math.cos(i * Math.PI / 4) * radius), z + (int) (Math.sin(i * Math.PI / 4) * radius), biome))
                hits += 1;
        return hits;
    }

    private static double flatDist(BlockPos bp, double x, double z) {
        return Math.hypot(bp.getX() - x, bp.getZ() - z);
    }

    private static boolean allLoaded(ServerLevel level, BlockPos site) {
        for (int dx = -32; dx <= 32; dx += 16)
            for (int dz = -32; dz <= 32; dz += 16)
                if (!level.hasChunkAt(site.offset(dx, 0, dz)))
                    return false;
        return true;
    }

    private static boolean nearBuilding(BlockPos bp, double range) {
        for (BuildingPlacement b : BuildingServerEvents.getBuildings())
            if (flatDist(b.centrePos, bp.getX(), bp.getZ()) < range)
                return true;
        return false;
    }

    // ------------------------------------------------------------------ plains and desert villages

    private static final Map<String, String> DESERT_STYLE = Map.of(
            "oak_planks", "cut_sandstone", "oak_log", "chiseled_sandstone", "cobblestone", "smooth_sandstone",
            "oak_stairs", "sandstone_stairs", "spruce_stairs", "smooth_sandstone_stairs",
            "stone_brick_stairs", "sandstone_stairs", "oak_slab", "sandstone_slab");

    private static void buildVillage(ServerLevel level, BlockPos site, String id, boolean desert) {
        Map<String, String> style = desert ? DESERT_STYLE : Map.of();
        int x = site.getX(), z = site.getZ();
        if (desert)
            removeGrowth(level, x, z, 28, "cactus");
        placeTemplate(level, "villager_house", x - 18, z - 15, style);
        placeTemplate(level, "villager_house", x + 11, z - 16, style);
        placeTemplate(level, "villager_house", x - 17, z + 10, style);
        placeTemplate(level, "villager_house", x + 12, z + 9, style);
        placeTemplate(level, "villager_house", x - 4, z - 24, style);

        // paths meeting at a small square with hay bales and lamps
        BlockState path = WaveUtils.block(desert ? "smooth_sandstone" : "dirt_path");
        for (int i = -14; i <= 14; i++)
            for (int w = -1; w <= 1; w++) {
                pave(level, x + i, z + w, path);
                pave(level, x + w, z + i, path);
            }
        BlockState cobble = WaveUtils.block(desert ? "cut_sandstone" : "cobblestone");
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++)
                pave(level, x + dx, z + dz, cobble);
        BlockState hay = WaveUtils.block("hay_block");
        int[][] bales = {{5, 5}, {6, 5}, {5, 6}, {-6, 5}, {-6, 6}, {5, -6}};
        for (int[] b : bales)
            WaveUtils.setBlock(level, WaveUtils.ground(level, x + b[0], z + b[1]).offset(0, 1, 0), hay);
        int[][] lamps = {{-4, -4}, {4, 4}, {-4, 4}, {4, -4}};
        for (int[] l : lamps) {
            BlockPos g = WaveUtils.ground(level, x + l[0], z + l[1]);
            WaveUtils.setBlock(level, g.offset(0, 1, 0), WaveUtils.block("oak_fence"));
            WaveUtils.setBlock(level, g.offset(0, 2, 0), WaveUtils.block("lantern"));
        }
        int[][] homes = {{-8, -8}, {8, -8}, {-8, 7}, {8, 8}, {0, -10}, {2, 1}, {-2, -1}};
        for (int[] h : homes) {
            Entity villager = neutral(level, EntityRegistrar.VILLAGER_UNIT.get(), WaveUtils.ground(level, x + h[0], z + h[1]));
            if (villager != null) {
                WaveUtils.setTagInt(villager, TAG_FOOD, VILLAGER_FOOD);
                WaveUtils.setTagString(villager, TAG_VILLAGE, id);
            }
        }
    }

    // ------------------------------------------------------------------ mining outpost

    private static void buildOutpost(ServerLevel level, BlockPos site) {
        int x = site.getX(), z = site.getZ();
        placeTemplate(level, "villager_house", x - 13, z - 3, Map.of());

        // the mine: a rocky hill full of ore, with a propped-up tunnel leading into it
        int mx = x + 10;
        int base = WaveUtils.ground(level, mx, z).getY();
        BlockState air = WaveUtils.block("air"), stone = WaveUtils.block("stone"), planks = WaveUtils.block("oak_planks"), fence = WaveUtils.block("oak_fence");
        clear(level, mx - 9, z - 9, mx + 9, z + 9, base + 1, base + 12);
        String[] ores = {"coal_ore", "coal_ore", "iron_ore", "iron_ore", "iron_ore", "gold_ore", "gold_ore", "diamond_ore"};
        String[] rocks = {"stone", "stone", "cobblestone", "andesite"};
        for (int dx = -8; dx <= 8; dx++)
            for (int dz = -8; dz <= 8; dz++) {
                double d = Math.hypot(dx, dz) / 8.2;
                int height = (int) Math.round(7 * (1 - d * d));
                for (int y = base - 2; y <= base + height && d <= 1; y++) {
                    boolean ore = random.nextInt(5) == 0;
                    WaveUtils.setBlock(level, new BlockPos(mx + dx, y, z + dz),
                            WaveUtils.block(ore ? ores[random.nextInt(ores.length)] : rocks[random.nextInt(rocks.length)]));
                }
            }
        for (int dx = -9; dx <= 3; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 1; dy <= 3; dy++)
                    WaveUtils.setBlock(level, new BlockPos(mx + dx, base + dy, z + dz), air);
                if (level.getBlockState(new BlockPos(mx + dx, base, z + dz)).isAir())
                    WaveUtils.setBlock(level, new BlockPos(mx + dx, base, z + dz), stone);
            }
            if (Math.floorMod(dx, 4) == 3 && dx > -8) { // props
                for (int side = -2; side <= 2; side += 4)
                    for (int dy = 1; dy <= 3; dy++)
                        WaveUtils.setBlock(level, new BlockPos(mx + dx, base + dy, z + side), fence);
                for (int dz = -2; dz <= 2; dz++)
                    WaveUtils.setBlock(level, new BlockPos(mx + dx, base + 4, z + dz), planks);
            }
        }
        WaveUtils.setBlock(level, new BlockPos(mx + 3, base + 1, z), WaveUtils.block("lantern"));

        // loose ore around the camp
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6 + random.nextDouble() * 0.4;
            double r = 17 + random.nextInt(9);
            int ox = x + (int) (Math.cos(angle) * r), oz = z + (int) (Math.sin(angle) * r);
            BlockState ore = WaveUtils.block(ores[random.nextInt(ores.length - 1)]);
            for (int j = 0; j < 6; j++) {
                BlockPos g = WaveUtils.ground(level, ox + random.nextInt(3), oz + random.nextInt(3));
                WaveUtils.setBlock(level, j < 4 ? g : g.offset(0, 1, 0), ore);
            }
        }
        int[][] guards = {{0, 0}, {-2, 4}, {-2, -5}, {0, 7}, {0, -8}};
        for (int[] g : guards)
            neutral(level, EntityRegistrar.MILITIA_UNIT.get(), WaveUtils.ground(level, x + g[0], z + g[1]));
    }

    // ------------------------------------------------------------------ mushroom graveyard

    private static void buildGraveyard(ServerLevel level, BlockPos site) {
        int x = site.getX(), z = site.getZ();
        int half = 9;
        removeGrowth(level, x, z, half + 5, "mushroom_block", "mushroom_stem");
        // rows of graves with a path between them
        BlockState soil = WaveUtils.block("coarse_dirt"), podzol = WaveUtils.block("podzol"), gravel = WaveUtils.block("gravel");
        String[] stones = {"cobblestone_wall", "mossy_cobblestone_wall", "stone_brick_wall", "mossy_stone_brick_wall"};
        for (int dx = -half + 1; dx < half; dx++)
            for (int dz = -half + 1; dz < half; dz++)
                pave(level, x + dx, z + dz, Math.abs(dx) <= 1 ? gravel : random.nextInt(3) == 0 ? soil : podzol);
        for (int side = -1; side <= 1; side += 2)
            for (int row = -6; row <= 6; row += 4)
                for (int col = 3; col <= 6; col += 3) {
                    BlockPos g = WaveUtils.ground(level, x + side * col, z + row);
                    WaveUtils.setBlock(level, g.offset(0, 1, 0), WaveUtils.block(stones[random.nextInt(stones.length)]));
                    pave(level, x + side * col, z + row + 1, soil);
                }
        // a fence around it, open at both ends of the path
        List<BlockPos> fences = new ArrayList<>();
        for (int i = -half; i <= half; i++) {
            int[][] edge = {{i, -half}, {i, half}, {-half, i}, {half, i}};
            for (int[] e : edge)
                if (Math.abs(e[0]) > 1)
                    fences.add(WaveUtils.ground(level, x + e[0], z + e[1]).offset(0, 1, 0));
        }
        fences = new ArrayList<>(new LinkedHashSet<>(fences));
        for (BlockPos bp : fences)
            WaveUtils.setBlock(level, bp, WaveUtils.block("dark_oak_fence"));
        for (BlockPos bp : fences)
            WaveUtils.connect(level, bp);
        int[][] lamps = {{-half, -half}, {half, -half}, {-half, half}, {half, half}, {-2, -half}, {2, -half}, {-2, half}, {2, half}};
        for (int[] l : lamps)
            for (BlockPos bp : fences)
                if (bp.getX() == x + l[0] && bp.getZ() == z + l[1])
                    WaveUtils.setBlock(level, bp.offset(0, 1, 0), WaveUtils.block("soul_lantern"));

        int[][] undead = {{0, 0}, {-4, -4}, {4, -4}, {-4, 4}, {4, 4}, {0, -6}, {0, 6}, {-7, 0}, {7, 0}};
        for (int i = 0; i < undead.length; i++) {
            Entity entity = neutral(level, i % 2 == 0 ? EntityRegistrar.ZOMBIE_UNIT.get() : EntityRegistrar.SKELETON_UNIT.get(),
                    WaveUtils.ground(level, x + undead[i][0], z + undead[i][1]));
            if (entity instanceof LivingEntity living) {
                WaveUtils.setTagInt(living, TAG_WOOD, GRAVEYARD_WOOD);
                // they'd burn up on the first morning otherwise
                WaveUtils.equip(living, EquipmentSlot.HEAD, WaveUtils.unbreakable(Items.LEATHER_HELMET));
            }
        }
    }

    // ------------------------------------------------------------------ soul sand desert

    private static void spawnSoulCamp(ServerLevel level, BlockPos site) {
        int x = site.getX(), z = site.getZ();
        Entity boss = neutral(level, EntityRegistrar.WITHERBORN_UNIT.get(), WaveUtils.ground(level, x, z));
        if (boss instanceof HeroUnit hero)
            HeroBrain.setLevel(hero, 5);
        if (boss != null)
            WaveUtils.setTagInt(boss, TAG_ORE, WITHERBORN_ORE);
        int[][] guards = {{6, 0}, {-6, 0}, {0, 6}, {0, -6}};
        for (int[] g : guards) {
            Entity skeleton = neutral(level, EntityRegistrar.WITHER_SKELETON_UNIT.get(), WaveUtils.ground(level, x + g[0], z + g[1]));
            if (skeleton != null)
                WaveUtils.setTagInt(skeleton, TAG_ORE, WITHER_SKELETON_ORE);
        }
    }

    // ------------------------------------------------------------------ jungle creepers and swamp slimes

    private static void tickRoamers(ServerLevel level) {
        List<LivingEntity> roamers = new ArrayList<>();
        for (LivingEntity le : UnitServerEvents.getAllUnits())
            if (WaveUtils.alive(le) && WaveUtils.tag(le, TAG_ROAMER))
                roamers.add(le);

        List<ServerPlayer> players = new ArrayList<>(PlayerServerEvents.players);
        for (LivingEntity le : roamers) {
            boolean seen = false;
            for (ServerPlayer player : players)
                if (player.level() == level && Math.hypot(player.getX() - le.getX(), player.getZ() - le.getZ()) < 120)
                    seen = true;
            if (!seen)
                le.discard(); // they'd keep their chunks loaded otherwise
        }
        if (PlayerServerEvents.rtsPlayers.isEmpty())
            return;

        for (ServerPlayer player : players) {
            if (player.level() != level)
                continue;
            int count = 0;
            for (LivingEntity le : roamers)
                if (Math.hypot(player.getX() - le.getX(), player.getZ() - le.getZ()) < 90)
                    count += 1;
            if (count >= MAX_ROAMERS)
                continue;
            for (int attempt = 0; attempt < 6; attempt++) {
                double angle = random.nextDouble() * Math.PI * 2, r = 25 + random.nextInt(45);
                int x = (int) (player.getX() + Math.cos(angle) * r), z = (int) (player.getZ() + Math.sin(angle) * r);
                boolean jungle = WaveUtils.biomeIs(level, x, z, "rts_jungle");
                if (!jungle && !WaveUtils.biomeIs(level, x, z, "rts_swamp"))
                    continue;
                BlockPos column = new BlockPos(x, 0, z);
                if (!level.hasChunkAt(column) || nearBuilding(column, 30))
                    continue;
                Entity entity = UnitServerEvents.spawnMob(jungle ?
                        EntityRegistrar.CREEPER_UNIT.get() : EntityRegistrar.SLIME_UNIT.get(), level, WaveUtils.ground(level, x, z), "");
                if (entity != null) {
                    WaveUtils.setTag(entity, TAG_ROAMER);
                    if (entity instanceof SlimeUnit slime)
                        slime.setSize(2, true);
                }
                break;
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    // a unit that belongs to nobody and returns to where it was placed
    @SuppressWarnings("unchecked")
    private static Entity neutral(ServerLevel level, EntityType<?> type, BlockPos ground) {
        Entity entity = UnitServerEvents.spawnMob((EntityType<? extends Mob>) type, level, ground, "");
        if (entity instanceof Unit unit)
            unit.setAnchor(ground);
        return entity;
    }

    // giant mushrooms and cactuses count as ground, so they have to go before anything is built there
    private static void removeGrowth(ServerLevel level, int x, int z, int radius, String... names) {
        BlockState air = WaveUtils.block("air");
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++)
                for (int i = 0; i < 40; i++) {
                    BlockPos g = WaveUtils.ground(level, x + dx, z + dz);
                    String block = WaveUtils.blockName(level.getBlockState(g));
                    if (Arrays.stream(names).noneMatch(block::endsWith))
                        break;
                    WaveUtils.setBlock(level, g, air);
                }
    }

    private static void pave(ServerLevel level, int x, int z, BlockState bs) {
        BlockPos ground = WaveUtils.ground(level, x, z);
        BlockPos above = ground.offset(0, 1, 0);
        if (!level.getBlockState(above).isAir())
            WaveUtils.setBlock(level, above, WaveUtils.block("air"));
        WaveUtils.setBlock(level, ground, bs);
    }

    private static void clear(ServerLevel level, int x1, int z1, int x2, int z2, int y1, int y2) {
        BlockState air = WaveUtils.block("air");
        for (int x = x1; x <= x2; x++)
            for (int z = z1; z <= z2; z++)
                for (int y = y2; y >= y1; y--) {
                    BlockPos bp = new BlockPos(x, y, z);
                    if (!level.getBlockState(bp).isAir())
                        WaveUtils.setBlock(level, bp, air);
                }
    }

    // places one of the mod's building models as plain blocks, standing on top of the ground
    private static void placeTemplate(ServerLevel level, String name, int x, int z, Map<String, String> style) {
        List<BuildingBlock> blocks = BuildingBlockData.getBuildingBlocksFromNbt(name, level);
        int sx = 0, sy = 0, sz = 0;
        for (BuildingBlock b : blocks) {
            sx = Math.max(sx, b.getBlockPos().getX());
            sy = Math.max(sy, b.getBlockPos().getY());
            sz = Math.max(sz, b.getBlockPos().getZ());
        }
        // the usual height of the ground under and around it, so that one dip or bump doesn't sink the house
        List<Integer> heights = new ArrayList<>();
        for (int dx = -1; dx <= sx + 1; dx++)
            for (int dz = -1; dz <= sz + 1; dz++)
                heights.add(WaveUtils.ground(level, x + dx, z + dz).getY());
        Collections.sort(heights);
        int y = heights.get(heights.size() * 2 / 3) + 1; // the model's lowest layer is its floor
        clear(level, x - 2, z - 2, x + sx + 2, z + sz + 2, y, y + sy + 3);
        BlockState dirt = WaveUtils.block(style.isEmpty() ? "dirt" : "sandstone");
        for (int dx = 0; dx <= sx; dx++)
            for (int dz = 0; dz <= sz; dz++)
                for (int dy = 1; dy <= 4; dy++) {
                    BlockPos bp = new BlockPos(x + dx, y - dy, z + dz);
                    if (level.getBlockState(bp).isAir())
                        WaveUtils.setBlock(level, bp, dirt);
                }
        for (BuildingBlock b : blocks) {
            BlockState bs = b.getBlockState();
            if (bs.isAir())
                continue;
            String other = style.get(WaveUtils.blockName(bs));
            WaveUtils.setBlock(level, b.getBlockPos().offset(x, y, z), other == null ? bs : WaveUtils.reskin(bs, other));
        }
    }
}
