package io.jvmdebate;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.Executors;

public class Server {

    private static final Gson gson = new Gson();

    public static void main(String[] args) throws Exception {

        HttpServer server = HttpServer.create(
            new InetSocketAddress("127.0.0.1", 8080), 0
        );

        server.createContext("/api/health", exchange -> {

            JsonObject data = new JsonObject();

            data.addProperty("status", "ONLINE");
            data.addProperty("application", "JVM Debate Engine");
            data.addProperty("mode", "SIMULATION");
            data.addProperty("javaVersion",
                System.getProperty("java.version"));

            sendJson(exchange, data);
        });

        server.createContext("/api/metrics", exchange -> {

            JsonObject data = new JsonObject();

            data.addProperty("cpu", JVMMonitor.getCpuUsage());
            data.addProperty("heapUsed", JVMMonitor.getHeapUsedMB());
            data.addProperty("maxHeap", JVMMonitor.getMaxHeapMB());
            data.addProperty("heapPercent", JVMMonitor.getHeapUsagePercent());
            data.addProperty("threads", JVMMonitor.getThreadCount());
            data.addProperty("gcCount", JVMMonitor.getGCCount());
            data.addProperty("gcTime", JVMMonitor.getGCTime());

            sendJson(exchange, data);
        });

        server.createContext("/api/debate", exchange -> {

            try {

                if (!exchange.getRequestMethod().equals("POST")) {

                    sendResponse(
                        exchange, 405,
                        "text/plain; charset=UTF-8",
                        "POST required".getBytes(StandardCharsets.UTF_8)
                    );

                    return;
                }

                byte[] body =
                    exchange.getRequestBody().readNBytes(16385);

                if (body.length > 16384) {
                    throw new IllegalArgumentException(
                        "Request too large."
                    );
                }

                String request =
                    new String(body, StandardCharsets.UTF_8);

                JsonObject input =
                    gson.fromJson(request, JsonObject.class);

                if (input == null || !input.has("question")
                        || !input.has("strategy")) {

                    throw new IllegalArgumentException(
                        "Question and strategy are required."
                    );
                }

                String question =
                    input.get("question").getAsString().trim();

                String strategy =
                    input.get("strategy").getAsString();

                if (question.isBlank() || question.length() > 4000) {
                    throw new IllegalArgumentException(
                        "Question must contain 1 to 4000 characters."
                    );
                }

                AdaptiveDebateEngine engine =
                    new AdaptiveDebateEngine();

                AdaptiveDebateEngine.DebateResult result =
                    engine.execute(question, strategy);

                sendJson(
                    exchange,
                    gson.toJsonTree(result).getAsJsonObject()
                );

            } catch (IllegalArgumentException |
                     IllegalStateException |
                     com.google.gson.JsonParseException error) {

                JsonObject response = new JsonObject();

                response.addProperty("error", "Invalid debate request.");

                sendResponse(
                    exchange, 400,
                    "application/json; charset=UTF-8",
                    gson.toJson(response)
                        .getBytes(StandardCharsets.UTF_8)
                );

            } catch (Exception error) {

                JsonObject response = new JsonObject();

                response.addProperty("error", "Debate execution failed.");

                sendResponse(
                    exchange, 500,
                    "application/json; charset=UTF-8",
                    gson.toJson(response)
                        .getBytes(StandardCharsets.UTF_8)
                );
            }
        });

        server.createContext("/api/benchmark", exchange -> {

            try {

                if (!exchange.getRequestMethod().equals("POST")) {

                    sendResponse(
                        exchange, 405,
                        "text/plain; charset=UTF-8",
                        "POST required".getBytes(StandardCharsets.UTF_8)
                    );

                    return;
                }

                BenchmarkEngine engine =
                    new BenchmarkEngine();

                BenchmarkEngine.BenchmarkResult result =
                    engine.execute();

                sendJson(
                    exchange,
                    gson.toJsonTree(result).getAsJsonObject()
                );

            } catch (Exception error) {

                JsonObject response = new JsonObject();

                response.addProperty(
                    "error",
                    "Benchmark execution failed."
                );

                sendResponse(
                    exchange, 500,
                    "application/json; charset=UTF-8",
                    gson.toJson(response)
                        .getBytes(StandardCharsets.UTF_8)
                );
            }
        });

        server.createContext("/api/recording", exchange -> {

            try {

                if (!exchange.getRequestMethod().equals("POST")) {

                    sendResponse(
                        exchange, 405,
                        "text/plain; charset=UTF-8",
                        "POST required".getBytes(StandardCharsets.UTF_8)
                    );

                    return;
                }

                JFRMonitor.RecordingResult result;

                synchronized (JFRMonitor.class) {

                    JFRMonitor monitor = new JFRMonitor();

                    result = monitor.execute(
                        "Do virtual threads always improve application performance?"
                    );
                }

                sendJson(
                    exchange,
                    gson.toJsonTree(result).getAsJsonObject()
                );

            } catch (Exception error) {

                JsonObject response = new JsonObject();

                response.addProperty(
                    "error",
                    "JFR recording failed."
                );

                sendResponse(
                    exchange, 500,
                    "application/json; charset=UTF-8",
                    gson.toJson(response)
                        .getBytes(StandardCharsets.UTF_8)
                );
            }
        });

        server.createContext("/api/providers", exchange -> {

            if (!exchange.getRequestMethod().equals("GET")) {

                sendResponse(
                    exchange, 405,
                    "text/plain; charset=UTF-8",
                    "GET required".getBytes(StandardCharsets.UTF_8)
                );

                return;
            }

            AIProviderManager.ProviderStatus status =
                AIProviderManager.getStatus();

            sendJson(
                exchange,
                gson.toJsonTree(status).getAsJsonObject()
            );
        });

        server.createContext("/", exchange -> {

            String path = exchange.getRequestURI().getPath();

            switch (path) {

                case "/" -> serveFile(
                    exchange, "index.html",
                    "text/html; charset=UTF-8"
                );

                case "/style.css" -> serveFile(
                    exchange, "style.css",
                    "text/css; charset=UTF-8"
                );

                case "/app.js" -> serveFile(
                    exchange, "app.js",
                    "application/javascript; charset=UTF-8"
                );

                default -> sendResponse(
                    exchange, 404,
                    "text/plain; charset=UTF-8",
                    "Not Found".getBytes(StandardCharsets.UTF_8)
                );
            }
        });

        server.setExecutor(
            Executors.newVirtualThreadPerTaskExecutor()
        );

        server.start();

        System.out.println("==============================");
        System.out.println(" JVM DEBATE STUDIO");
        System.out.println("==============================");
        System.out.println("[STATUS] ONLINE");
        System.out.println("[MODE] SIMULATION");
        System.out.println("[URL] http://localhost:8080");
        System.out.println("==============================");
    }

    private static void serveFile(
            HttpExchange exchange,
            String filename,
            String contentType) throws IOException {

        try (InputStream input =
                Server.class.getResourceAsStream(
                    "/static/" + filename
                )) {

            if (input == null) {

                sendResponse(
                    exchange, 404,
                    "text/plain; charset=UTF-8",
                    "File not found".getBytes(StandardCharsets.UTF_8)
                );

                return;
            }

            sendResponse(
                exchange, 200,
                contentType, input.readAllBytes()
            );
        }
    }

    private static void sendJson(
            HttpExchange exchange,
            JsonObject data) throws IOException {

        sendResponse(
            exchange, 200,
            "application/json; charset=UTF-8",
            gson.toJson(data).getBytes(StandardCharsets.UTF_8)
        );
    }

    private static void sendResponse(
            HttpExchange exchange,
            int status,
            String contentType,
            byte[] response) throws IOException {

        exchange.getResponseHeaders().set(
            "Content-Type", contentType
        );

        exchange.getResponseHeaders().set(
            "Cache-Control", "no-store"
        );

        exchange.sendResponseHeaders(
            status, response.length
        );

        try (var output = exchange.getResponseBody()) {
            output.write(response);
        }
    }
}