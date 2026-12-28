package com.solegendary.reignofnether.survival.special;

import com.solegendary.reignofnether.faction.Faction;
import com.solegendary.reignofnether.faction.Factions;
import com.solegendary.reignofnether.survival.Wave;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

// Which kind of wave a wave number is. Worked out from the world's wave seed alone,
// so the server and every client always agree without any extra syncing.
public enum WaveType {
    NORMAL,
    // special waves: randomly replace a normal wave
    BASTION, HUNT, RAID, MILITIA, FULL_MOON, BREWING, METEOR, WEBBED_MOON,
    // hero waves: every third wave
    HERO_ROYAL_GUARD, HERO_ENCHANTER, HERO_NECROMANCER, HERO_WRAITH, HERO_MERCHANT, HERO_WILDFIRE,
    HERO_GOLEM_SMITH, HERO_WITHERBORN;

    public static final int HERO_WAVE_INTERVAL = 3;
    public static final float SPECIAL_WAVE_CHANCE = 0.4f;
    public static final int FIRST_SPECIAL_WAVE = 2;

    private static final List<WaveType> SPECIALS = List.of(BASTION, HUNT, RAID, MILITIA, FULL_MOON,
            BREWING, METEOR, WEBBED_MOON);
    // at least one wave up to this one is always special
    private static final int LAST_EARLY_WAVE = 5;
    private static final List<WaveType> HEROES = List.of(HERO_ROYAL_GUARD, HERO_ENCHANTER, HERO_NECROMANCER,
            HERO_WRAITH, HERO_MERCHANT, HERO_WILDFIRE, HERO_GOLEM_SMITH, HERO_WITHERBORN);

    public boolean isHero() { return ordinal() >= HERO_ROYAL_GUARD.ordinal(); }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    public String nameKey() { return "survival.reignofnether.special." + id(); }
    public String descriptionKey() { return nameKey() + ".desc"; }

    public static WaveType of(int number) {
        return of(Wave.randomSeed, number);
    }

    public static WaveType of(long seed, int number) {
        if (isHeroWave(number)) {
            // shuffled so that all of the heroes appear before any of them repeats
            int index = number / heroInterval() - 1;
            List<WaveType> order = new ArrayList<>(HEROES);
            Collections.shuffle(order, new Random(mix(seed, index / order.size())));
            return order.get(index % order.size());
        }
        if (number < FIRST_SPECIAL_WAVE)
            return NORMAL;
        if (!rollsSpecial(seed, number) && number != guaranteedEarlyWave(seed))
            return NORMAL;
        return SPECIALS.get(new Random(mix(seed, 5000L + number)).nextInt(SPECIALS.size()));
    }

    private static int heroInterval() { return Run.is(Run.Bad.HEROES) ? 2 : HERO_WAVE_INTERVAL; }
    private static boolean isHeroWave(int number) { return number > 0 && number % heroInterval() == 0; }

    private static boolean rollsSpecial(long seed, int number) {
        return new Random(mix(seed, 1000L + number)).nextFloat() < SPECIAL_WAVE_CHANCE * (1 << Math.min(4, Run.count(Run.Bad.SPECIALS)));
    }

    // the wave that has to be special because no other early one is, or 0
    private static int guaranteedEarlyWave(long seed) {
        List<Integer> early = new ArrayList<>();
        for (int number = FIRST_SPECIAL_WAVE; number <= LAST_EARLY_WAVE; number++)
            if (!isHeroWave(number)) {
                if (rollsSpecial(seed, number))
                    return 0;
                early.add(number);
            }
        return early.get(new Random(mix(seed, 9000L)).nextInt(early.size()));
    }

    public static void assignFactions(List<Wave> waves) {
        for (Wave wave : waves)
            wave.faction = factionOf(Wave.randomSeed, wave.number);
    }

    // normal waves: a random faction, but never the same one twice in a row
    static Faction factionOf(long seed, int number) {
        ResourceLocation key = null;
        for (int i = 1; i <= number; i++) {
            List<ResourceLocation> choices = new ArrayList<>(Factions.SURVIVAL_FACTIONS);
            choices.remove(key);
            key = choices.get(new Random(mix(seed, 20000L + i)).nextInt(choices.size()));
        }
        return Factions.getFaction(key);
    }

    private static long mix(long seed, long salt) {
        long h = seed + salt * 0x9E3779B97F4A7C15L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }
}
