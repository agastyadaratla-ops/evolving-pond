package pond;

import java.util.Random;

final class Brain {
    static final int INPUTS = 5;
    static final int HIDDEN = 5;
    static final int OUTPUTS = 2;
    static final int WEIGHTS = INPUTS * HIDDEN + HIDDEN * OUTPUTS;

    final double[] weights;
    final double[] inputs = new double[INPUTS];
    final double[] hidden = new double[HIDDEN];
    final double[] outputs = new double[OUTPUTS];

    private Brain(double[] weights) {
        this.weights = weights;
    }

    static Brain random(Random random) {
        double[] weights = new double[WEIGHTS];
        for (int i = 0; i < WEIGHTS; i++) {
            weights[i] = random.nextGaussian();
        }
        return new Brain(weights);
    }

    void think(double side, double ahead, double closeness, double hunger) {
        inputs[0] = side;
        inputs[1] = ahead;
        inputs[2] = closeness;
        inputs[3] = hunger;
        inputs[4] = 1;

        int next = feed(inputs, hidden, 0);
        feed(hidden, outputs, next);
    }

    private int feed(double[] from, double[] to, int w) {
        for (int t = 0; t < to.length; t++) {
            double sum = 0;
            for (double signal : from) {
                sum += signal * weights[w++];
            }
            to[t] = Math.tanh(sum);
        }
        return w;
    }

    double turn() {
        return outputs[0];
    }

    double swim() {
        return Math.max(0, outputs[1]);
    }

    Brain mutated(double amount, Random random) {
        double[] copy = weights.clone();
        for (int i = 0; i < copy.length; i++) {
            if (random.nextDouble() < 0.3) {
                copy[i] += random.nextGaussian() * amount;
            }
        }
        return new Brain(copy);
    }
}

