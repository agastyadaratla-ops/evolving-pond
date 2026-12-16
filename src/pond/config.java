package pond;

final class Config {
    private Config() {}

    static final double WIDTH = 1280;
        static final double HEIGHT = 720;
        static final int START_CREATURES = 60;
        static final int MIN_CREATURES = 15;
        static final int MAX_CREATURES = 350;
        static final int START_PLANTS = 250;
        static final int MAX_PLANTS = 450;
        static final double PLANTS_PER_TICK = 0.12;

        static final double START_ENERGY = 60;
        static final double MEAL_ENERGY = 25;
        static final double BIRTH_ENERGY = 120;
        static final double LIVING_COST = 0.06;
        static final double SWIM_COST = 0.05;
        static final double SIGHT_COST = 0.02;
        static final int MAX_AGE = 3600;

        static final double top_speed = 2.2;
        static final double TURN_RATE = 0.15;
        static final double SIGHT = 110;
        static final double RADIUS = 8;
}