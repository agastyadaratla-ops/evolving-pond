package pond;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.GZIPOutputStream;

public final class PondServer {
    private static final int FRAMES_PER_SECOND = 30;
    private static final int TICKS_PER_FRAME = 2;
    private static final int MAX_SPEED = 20;
    private static final Path WEB = Path.of("web");

    private static final Map<String, String> FILES = Map.of(
            "/", "index.html",
            "/style.css", "style.css",
            "/app.js", "app.js");

    private static final Map<String, String> CONTENT_TYPES = Map.of(
        "html", "text/html; charset=utf-8",
        "css", "text/css; charset=utf-8",
        "js", "text/javascript; charset=utf-8"
    );

    private record Frame(long number, String json){

    }

    private final ScheduledExecutorService simulation = Executors.newSingleThreadScheduledExecutor();
    private final AtomicInteger viewers = new AtomicInteger();
    private World world = new World();
    private boolean running = true;
    private int speed = 1;

    private Frame latest = new Frame(0, "");

    public static void main(String[] args) throws IOException {
        if (!Files.exists(WEB.resolve("index.html"))) {
            System.err.println("Can't find web/index.html");
            System.exit(1);
        }
        String host = System.getenv().getOrDefault("HOST", "localhost");
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        new PondServer().start(host, port);
        System.out.println("The pond is open at http://" + host + ":" + port);

    }

    private void start(String host, int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(host, port), 0);
        server.createContext("/", this::handleFile);
        server.createContext("/stream", this::handleStream);
        server.createContext("/command", this::handleCommand);
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
        simulation.scheduleAtFixedRate(this::nextFrame, 0, 1000 / FRAMES_PER_SECOND, TimeUnit.MILLISECONDS);

    }

    private void nextFrame() {
        if (viewers.get() == 0) {
            return;
        }
        try {
            if (running) {
                for (int i = 0; i < speed * TICKS_PER_FRAME; i++){
                    world.step();
                }
            }
            publish(Snapshot.of(world, running, speed));
        }catch (RuntimeException e) {
            e.printStackTrace();
        }
    }

    private void apply(String name, double value, double x, double y){
        switch(name) {
            case "play" -> running = !running;
            case "speed" -> speed = (int) clamp(value, 1, MAX_SPEED);
            case "food" -> world.foodGrowth = clamp(value, 1, 10);
            case "mutation" -> world.mutation = clamp(value, 0, 100) / 100;
            case "click" -> world.click(clamp(x,0,1) * Config.WIDTH, clamp(y, 0, 1) * Config.HEIGHT);
            case "oldest" -> world.watchOldest();
            case "ping" -> {}
            case "restart" -> {
                World fresh = new World();
                fresh.foodGrowth = world.foodGrowth;
                fresh.mutation = world.mutation;
                world = fresh;
                running = true;
            }
            default -> System.err.println("Ignoring unknown comand: " + name);
        }
    }

    private synchronized void publish(String json){
        latest = new Frame(latest.number +1, json);
        notifyAll();
    }

    private synchronized Frame frameAfter(long number) throws InterruptedException {
        while (latest.number <= number) {
            wait();
        }
        return latest;
    }
    private void handleFile(HttpExchange exchange ) throws IOException {
        String file = FILES.get(exchange.getRequestURI().getPath());
        if (file == null) {
            reply(exchange, 404);
            return;
        }
        byte[] body = Files.readAllBytes(WEB.resolve(file));
        String extension = file.substring(file.lastIndexOf(".") + 1);
        exchange.getResponseHeaders().set("Content-Type", CONTENT_TYPES.get(extension));
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream out = exchange.getResponseBody()){
            out.write(body);
        }
    }

    private void handleStream(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        String accepts = exchange.getRequestHeaders().getFirst("Accept-Encoding");
        boolean gzip = accepts != null && accepts.contains("gzip");
        if (gzip) {
            exchange.getResponseHeaders().set("Content-Encoding", "gzip");
        }
        exchange.sendResponseHeaders(200, 0);

        viewers.incrementAndGet();
        try (OutputStream out = gzip ? new GZIPOutputStream(exchange.getResponseBody(), true) : exchange.getResponseBody()) {
            long sent = 0;
            while (true) {
                Frame frame = frameAfter(sent);
                out.write(("data: " + frame.json + "\n\n").getBytes(StandardCharsets.UTF_8));
                out.flush();
                sent = frame.number;
            }
        }catch (IOException e) {

        }catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            viewers.decrementAndGet();
        }
    }

    private void handleCommand(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("POST")) {
            reply(exchange, 405);
            return;
        }
        try {
            Map<String, String> query = 
                parseQuery(exchange.getRequestURI().getQuery());
            String name = query.getOrDefault("name", "");
            double value = number(query, "value");
            double x = number(query, "x");
            double y = number(query, "y");
            simulation.execute(() -> apply(name, value, x, y));
            reply(exchange, 204);
        }catch (NumberFormatException e){
            reply(exchange, 400);
        }
    }

        private static Map<String, String> parseQuery(String query) {
        Map<String, String> values = new HashMap<>();
        if (query != null) {
            for (String pair : query.split("&")) {
                String[] parts = pair.split("=", 2);
                values.put(parts[0], parts.length > 1 ? parts[1] : "");
            }
        }
        return values;
    }

    private static double number(Map<String, String> query, String key) {
        double value = Double.parseDouble(query.getOrDefault(key, "0"));
        if (!Double.isFinite(value)) {
            throw new NumberFormatException(key + " must be a normal number");
        }
        return value;
    }

    private static void reply(HttpExchange exchange, int status) throws IOException {
        exchange.sendResponseHeaders(status, -1);
        exchange.close();
    }

    private static double clamp(double value, double min, double max){
        return Math.max(min, Math.min(max, value));
    }
}