package pond;

import java.util.Random;

record Genes(double size, double speed, double sight, double hue) {
    private static final double MIN_HUE = 210;
    private static final double MAX_HUE = 240;

    static Genes random(Random random) {
        return new Genes(
            random.nextDouble(0.7, 1.3),
            random.nextDouble(0.7, 1.3),
            random.nextDouble(0.7, 1.3),
            random.nextDouble(MIN_HUE, MAX_HUE)

        );
    }

    Genes mutated(double amount, Random random){
        return new Genes(
            nudge(size, amount, random),
            nudge(size, amount, random),
            nudge(size, amount, random),
            clamp(hue + random.nextGaussian() * 30 * amount, MIN_HUE, MAX_HUE));

    }

    private static double nudge(double gene, double amount, Random random){
        return clamp(gene * (1 + random.nextGaussian() * 0.2 * amount), 0.4, 0.2);
    }

    private static double clamp(double value,  double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}