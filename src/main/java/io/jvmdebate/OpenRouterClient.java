package io.jvmdebate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import com.google.gson.*;

public class OpenRouterClient implements AIProvider {

    private final String apiKey;
    private final String model;
    private final HttpClient client;

    public OpenRouterClient() {

        apiKey = System.getenv("OPENROUTER_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                "OPENROUTER_API_KEY is not configured."
            );
        }

        String configuredModel =
                System.getenv("OPENROUTER_MODEL");

        model = configuredModel == null || configuredModel.isBlank()
                ? "nvidia/nemotron-3.5-lightning:free"
                : configuredModel;

        client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .build();
    }

    public String generate(String prompt) throws Exception {

        JsonObject message = new JsonObject();
        message.addProperty("role", "user");
        message.addProperty("content", prompt);

        JsonArray messages = new JsonArray();
        messages.add(message);

        JsonObject payload = new JsonObject();
        payload.addProperty("model", model);
        payload.add("messages", messages);
        payload.addProperty("temperature", 0.2);
        payload.addProperty("max_tokens", 2048);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                    "https://openrouter.ai/api/v1/chat/completions"
                ))
                .timeout(Duration.ofSeconds(120))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                    payload.toString()
                ))
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new RuntimeException(
                "OpenRouter API Error: "
                + response.statusCode()
                + "\n" + response.body()
            );
        }

        JsonObject result = JsonParser.parseString(
                response.body()
        ).getAsJsonObject();

        JsonArray choices = result.getAsJsonArray("choices");

        if (choices == null || choices.isEmpty()) {
            throw new IllegalStateException(
                "Model returned no answer."
            );
        }

        JsonObject answer = choices.get(0)
                .getAsJsonObject()
                .getAsJsonObject("message");

        if (!answer.has("content")
                || answer.get("content").isJsonNull()
                || answer.get("content").getAsString().isBlank()) {
            throw new IllegalStateException(
                "Model returned empty content."
            );
        }

        return answer.get("content").getAsString();
    }

    public static void main(String[] args) throws Exception {

        OpenRouterClient ai = new OpenRouterClient();

        System.out.println("[NVIDIA] Connecting...");
        System.out.println("[MODEL] " + ai.model);

        long start = System.nanoTime();

        String answer = ai.generate(
            "Explain why binary search has O(log n) time complexity."
        );

        double latency =
                (System.nanoTime() - start) / 1_000_000.0;

        System.out.println("\n[NVIDIA RESPONSE]");
        System.out.println(answer);

        System.out.printf(
            "\n[LATENCY] %.2f ms%n", latency
        );

        System.out.println("[STATUS] Connection successful.");
    }
}