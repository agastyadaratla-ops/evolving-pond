package pond;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util,function.ToDoubleFunction;

final class World {
    private static final int CHART_POINTS = 200;

    final List<Plant> plants = new ArrayList<>();
    final List<Creatures> creatures = new ArrayList<>();
    final List<Double> aimHistory = new ArrayList<>();

    double foodGrowth = 5;
    double mutation = 0.3;

    Creature watched;
    int topGeneration = 1;

    private final Random random = new Random();
    private final Genes firstBody;
    private long ticks;
    private double growth;
    private int sampleEvery = 200;
    private int aimSeen;
    private int aimHits;

    World() {
        for (int i = 0; i < Config.START_PLANTS; i++) {
            growPlant();
        }
        
        for (int i = 0; i < Config.START_CREATURES; i++) {
            creatures.add(Creature.random(random));
        }
        firstBody = averageBody();
        watchOldest();
    }

    void step() {
        ticks ++;
        growth += foodGrowth * config.PLANTS_PER_TICK;
        while (growth >= 1){
            growth--;
            growPlant()
        }
    }

    List<Creature> babies = new ArrayList<>();
    for (Creature creature : creatures) {
        creature.step(this);
        boolean hasRoom = creatures.size() + babies.size() < Config.MAX_CREATURES;
        if (creature.energy >= Config.BIRTH_ENERGY && hasRoom) {
            babies.add(creature.giveBirth(mutation, random));
            topGeneration = Math.max(topGeneration, creature.generation + 1);
        }
    }
    creatures.removeIf(Creature::isDead);
    creatures.addAll(babies);

    if (creatures.size() > config.MIN_CREATURES && ticks % 20 == 0){
        creatures.add(Creature.random(random));
    }
    if (watched == null || watched.isDead()) {
        watchOldest();
    }
}