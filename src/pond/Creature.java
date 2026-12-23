package pond;

import java.util.Random;

final class Creature {
    private static int nextId = 1;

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

    double radius(){
        return Config.RADIUS * genes.size();
    }

    double sight(){
        return Config.SIGHT * genes.sight();
    }

    double reach(){
        return radius() * 1.5;
    }

    boolean isDead(){
        return energy <= 0 || age > Config.MAX_AGE;
    }

    void step (World world){
        age++;

        Plant food = world.nearestPlant(x, y, sight());
        double distance = Double.MAX_VALUE;
        double side = 0;
        double ahead = 0;
        double closeness = 0;

        if (food != null) {
            double dx = World.wrapDelta(food.x() - x, Config.WIDTH);
            double dy = World.wrapDelta(food.y() - y, Config.HEIGHT);
            double angle = Math.atan2(dy, dx) - heading;
            distance = Math.hypot(dx, dy);
            side = Math.sin(angle);
            ahead = Math.cos(angle);
            closeness = 1 - distance / sight();
            world.recordAim(ahead);
        }

        double hunger = 1 - energy / Config.BIRTH_ENERGY;

        brain.think(side, ahead, closeness, hunger);

        heading += brain.turn() * Config.TURN_RATE;
        speed = brain.swim() * genes.speed() * Config.TOP_SPEED;
        x = World.wrap(x + Math.cos(heading) * speed, Config.WIDTH);
        y = World.wrap(y + Math.sin(heading) * speed, Config.HEIGHT);

        double effort = brain.swim() * genes.speed();
        energy -= Config.LIVING_COST * genes.size() + Config.SWIM_COST * effort * effort + Config.SIGHT_COST * genes.sight();

        if (distance < reach()) {
            world.eat(food);
            energy += Config.MEAL_ENERGY;
            meals++;
        }
    }

    Creature giveBirth(double mutation, Random random) {
        energy /= 2;
        children++;
        return new Creature(
            x,y,
            random.nextDouble(2 * Math.PI),
            energy,
            brain.mutated(mutation, random),
            genes.mutated(mutation, random),
            generation + 1
        );
    }
}