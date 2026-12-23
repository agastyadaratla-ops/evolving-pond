package pond;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.function.ToDoubleFunction;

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
        growth += foodGrowth * Config.PLANTS_PER_TICK;
        while (growth >= 1){
            growth--;
            growPlant();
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

    if (creatures.size() < Config.MIN_CREATURES && ticks % 20 == 0){
        creatures.add(Creature.random(random));
    }
    if (watched == null || watched.isDead()) {
        watchOldest();
    }
    if (ticks % sampleEvery == 0) {
        saveSample();
    }
    }

    

    //Plants

    private void growthPlant(){
        if (!plants.isEmpty() && random.nextDouble() < 0.6) {
            Plant parent = plants.get(random.nextInt(plants.size()));
            addPlant(parent.x() + random.nextGaussian() * 40, parent.y() + random.nextGaussian() * 40);
        }else{
            addPlant(random.nextDouble(Confgi.WIDTH), random.nextDouble(Config.HEIGHT));

        }
    }

    private void addPlant(double x, double y) {
        if (plants.size() < Config.MAX_PLANTS) {
            plants.add(new Plant(wrap(x, Config.WIDTH), wrap(y, Config.HEIGHT)));
        }
    }

    Plant nearestPlant(double x, double y, double range) {
        Plant nearest = null;
        double best = range * range;
        for (Plant plant : plants){
            double dx = wrapDelta(plant.x() - x, Config.WIDTH);
            double dy = wrapDelta(plant.y() - y, Config.HEIGHT);
            double distance = dx * dx + dy * dy;
            if (distance < best){
                best = distance;
                nearest = plant;
            }
        }
        return nearest;
    }

    void eat(Plant plant){
        plants.remove(plant);
    }

    //Click Behaviour

    void click(double x, double y){
        Creature hit = null;
        double best = 24 * 24;
        for (Creature creature : creatures) {
            double dx = wrapDelta(creature.x - x, Config.WIDTH);
            double dy = wrapDelta(creature.y - y, Config.HEIGHT);
            double distance = dx * dx + dy * dy;
            if (distance < best) {
                best = distance;
                hit = creature;
            }
        }
        if (hit != null){
            watched = hit;
            return;
        }
        for (int i = 0; i < 12; i++){
            addPlant(x + random.nextGaussian() * 25, y + random.nextGaussian() * 25);

        }
    }

    void watchOldest(){
            watched = creatures.stream().max(Comparator.comparingInt(c -> c.age)).orElse(null);
    }


    // Measuring Evolution
    void recordAim(double ahead){
        aimSeen++;
        if (ahead > Math.cos(Math.PI / 4)) {
            aimHits++;
        }
    }

    private void saveSample(){
        if (aimSeen > 0){
            aimHistory.add((double) aimHits / aimSeen);
        }
        aimSeen = 0;
        aimHits = 0;

        if (aimHistory.size() >= CHART_PONTS) {
            for (int i = 0; i < CHART_POINTS / 2; i++) {
                double pair = aimHistory.get(i) + aimHistory.remove(i + 1);
                aimHistory.set(i, pair / 2);
                }
            sampleEvery *= 2;
        }
    }

    private Genes averageBody(){
        return new Genes(average(Genes::size),average(Genes::speed),average(Genes::sight), 0);
    }

    private double average(ToDoubleFunction<Genes> trait){
        return creatures.stream().map(c -> c.genes).mapToDouble(trait.average().orElse(1));
    }

    int percentChange(ToDoubleFunction<Genes> trait) {
        double before = trait.applyAsDouble(firstBody);
        double now = trait.applyAsDouble(averageBody());
        return (int) Math.round((now / before - 1) * 100);
    }

    // Fix for creature swimming off edge
    static double wrap(double value, double size){
        return ((value % size) + size) % size;
    }

    static double wrapDelta(double delta, double size){
        if (delta > size / 2) return delta - size;
        if (delta < -size / 2) return delta + size;
        return delta;
    }

}