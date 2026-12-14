package io.jvmdebate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import com.google.gson.*;

public class GeminiClient implements AIProvider {

    private final String apiKey;
    private final HttpClient client;
    private final String model;

    public GeminiClient() {

        apiKey = System.getenv("GEMINI_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                "GEMINI_API_KEY is not configured."
            );
        }

        String configuredModel = System.getenv("GEMINI_MODEL");

        model = configuredModel == null || configuredModel.isBlank()
                ? "gemini-3.5-flash-lite"
                : configuredModel;

        client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .build();
    }

    public String generate(String prompt) throws Exception {

        JsonObject part = new JsonObject();
        part.addProperty("text", prompt);

        JsonArray parts = new JsonArray();
        parts.add(part);

        JsonObject content = new JsonObject();
        content.add("parts", parts);

        JsonArray contents = new JsonArray();
        contents.add(content);

        JsonObject payload = new JsonObject();
        payload.add("contents", contents);

        String endpoint =
            "https://generativelanguage.googleapis.com/v1beta/models/"
            + model + ":generateContent";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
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
                "Gemini API Error: " + response.statusCode()
                + "\n" + response.body()
            );
        }

        JsonObject result = JsonParser.parseString(
                response.body()
        ).getAsJsonObject();

        JsonArray candidates = result.getAsJsonArray("candidates");

        if (candidates == null || candidates.isEmpty()) {
            throw new IllegalStateException(
                "Gemini returned no answer."
            );
        }

        JsonArray responseParts = candidates
                .get(0).getAsJsonObject()
                .getAsJsonObject("content")
                .getAsJsonArray("parts");

        StringBuilder answer = new StringBuilder();

        for (JsonElement element : responseParts) {
            JsonObject item = element.getAsJsonObject();

            if (item.has("text")) {
                answer.append(item.get("text").getAsString());
            }
        }

        return answer.toString();
    }

    public static void main(String[] args) throws Exception {

        GeminiClient gemini = new GeminiClient();

        System.out.println("[GEMINI] Connecting to AI model...");

        long start = System.nanoTime();

        String answer = gemini.generate(
            "Explain Java Virtual Machine in three simple sentences."
        );

        double latency = (System.nanoTime() - start) / 1_000_000.0;

        System.out.println("\n[GEMINI RESPONSE]");
        System.out.println(answer);

        System.out.printf("\n[LATENCY] %.2f ms%n", latency);

        System.out.println("[STATUS] Gemini connection successful.");
    }
}
