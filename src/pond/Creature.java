package pond;

import java.util.Random;

final class Creature {
    private static int nextID = 1;

    final int id = nextId++;
    final Brain brain;
    final Genes genes;
    final int generation;

    double x;
    double y;
    double heading;
    double speed;
    double energy;
    int age;
    int meals;
    int children;

    private Creature(double x, double y, double heading, double energy, Brain brain, Genes genes, int generation){
        this.x = x;
        this.y = y;
        this.heading = heading;
        this.energy = energy;
        this.brain = brain;
        this.genes = genes;
        this.generation = generation;
    }

    static Creature random(Random random) {
        return new Creature(
            random.nextDouble(Config.WIDTH),
            random.nextDouble(Config.HEIGHT),
            random.nextDouble(2 * Math.PI),
            Config.START_ENERGY,
            Brain.random(random),
            Genes.random(random),
            1
        );
    }
}