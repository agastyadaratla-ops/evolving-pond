package pond;

final class Snapshot {
    private final StringBuilder json = new StringBuilder(16_384);

    private Snapshot() {}
    
    static String of(World world, boolean running, int speed) {
        return new Snapshot().write(world, running, speed);
    }

    private String write(World world, boolean running, int speed){
        json.append("{\"width\":").append((int) Config.WIDTH )
            .append(",\"height\":").append((int) Config.HEIGHT)
                .append(",\"running\":").append(running)
                .append(",\"speed\":").append(speed)
                .append(",\"foodGrowth\":").append((int) world.foodGrowth)
                .append(",\"mutation\":").append(Math.round(world.mutation * 100))
                .append(",\"generation\":").append(world.topGeneration);
        json.append(",\"plants\":[");
        for (Plant plant : world.plants) {
            numbers(plant.x(), plant.y());
            json.append(',');
        }
        close(']');

        json.append(",\"creatures\":[");
        for (Creature c : world.creatures) {
            numbers(c.x, c.y, c.heading, c.radius(), c.genes.hue(), c.speed, c.age);
            json.append(',');
        }
        close(']');

        json.append(",\"aim\":[");
         for (double score : world.aimHistory) {
            json.append(Math.round(score * 100)).append(',');
        }
        close(']');

        json.append(",\"body\":{\"Size\":").append(world.percentChange(Genes::size))
                .append(",\"Speed\":").append(world.percentChange(Genes::speed))
                .append(",\"Eyesight\":").append(world.percentChange(Genes::sight))
                .append('}');

        if (world.watched != null) {
            watched(world.watched);
        }
        return json.append('}').toString();
    }

    private void watched(Creature c) {
        json.append(",\"watched\":{\"id\":").append(c.id)
                .append(",\"generation\":").append(c.generation)
                .append(",\"seconds\":").append(c.age / 60)
                .append(",\"meals\":").append(c.meals)
                .append(",\"children\":").append(c.children)
                .append(",\"position\":");
        numbers(c.x, c.y, c.sight());
        json.append(",\"inputs\":");
        numbers(c.brain.inputs);
        json.append(",\"hidden\":");
        numbers(c.brain.hidden);
        json.append(",\"outputs\":");
        numbers(c.brain.outputs);
        json.append(",\"weights\":");
        numbers(c.brain.weights);
        json.append('}');
    }

    /** Writes [1.5,2.25,3.0], rounded to two decimals. */
    private void numbers(double... values) {
        json.append('[');
        for (double value : values) {
            json.append(Math.round(value * 100) / 100.0).append(',');
        }
        close(']');
    }

    /** Swaps a trailing comma for the closing bracket, or just adds the bracket to an empty list. */
    private void close(char bracket) {
        int last = json.length() - 1;
        if (json.charAt(last) == ',') {
            json.setCharAt(last, bracket);
        } else {
            json.append(bracket);
        }
    }
}
