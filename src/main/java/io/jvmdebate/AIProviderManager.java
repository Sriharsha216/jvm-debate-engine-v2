package io.jvmdebate;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import com.google.gson.*;

public class AIProviderManager {

    public enum Mode {
        LIVE,
        SIMULATION
    }

    public record ProviderStatus(
        boolean geminiConfigured,
        boolean openRouterConfigured,
        boolean liveConfigurationAvailable,
        String activeMode
    ) {}

    private static boolean isConfigured(String name) {

        String value = System.getenv(name);

        return value != null && !value.isBlank();
    }

    public static boolean isOllamaAvailable() {

        try {

            HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                    "http://127.0.0.1:11434/api/tags"
                ))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();

            HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() != 200) {
                return false;
            }

            JsonArray models = JsonParser.parseString(
                response.body()
            ).getAsJsonObject().getAsJsonArray("models");

            if (models == null) {
                return false;
            }

            for (JsonElement element : models) {

                JsonObject model = element.getAsJsonObject();

                if (model.has("name") &&
                    model.get("name").getAsString()
                        .equals("llama3.2:1b")) {

                    return true;
                }
            }

            return false;

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();
            return false;

        } catch (Exception e) {

            return false;
        }
    }

    public static ProviderStatus getStatus() {

        boolean gemini =
            isConfigured("GEMINI_API_KEY");

        boolean openRouter =
            isConfigured("OPENROUTER_API_KEY");

        boolean ollama = isOllamaAvailable();

        return new ProviderStatus(
            gemini,
            openRouter,
            ollama,
            Mode.SIMULATION.name()
        );
    }

    public AIProvider getGenerator(Mode mode) {

        if (mode == Mode.LIVE) {
            return new LlamaClient();
        }

        return prompt ->
            "[SIMULATED GENERATOR] "
            + "Offline test response. "
            + "No external AI request was made.";
    }

    public AIProvider getReviewer(Mode mode) {

        if (mode == Mode.LIVE) {
            return new LlamaClient();
        }

        return prompt ->
            "[SIMULATED REVIEWER] "
            + "Offline review completed. "
            + "Factual accuracy has not been evaluated.";
    }

    public static void main(String[] args)
            throws Exception {

        System.out.println("==========================");
        System.out.println(" AI PROVIDER MANAGER");
        System.out.println("==========================");

        if (!isOllamaAvailable()) {

            System.out.println(
                "Ollama or required model unavailable."
            );

            return;
        }

        AIProviderManager manager =
            new AIProviderManager();

        AIProvider generator =
            manager.getGenerator(Mode.LIVE);

        AIProvider reviewer =
            manager.getReviewer(Mode.LIVE);

        String question =
            "Is Java better than Python for backend development?";

        System.out.println("\n[QUESTION]");
        System.out.println(question);

        String answer = generator.generate(
            "You are a software engineering expert. "
            + "Answer in three concise sentences: "
            + question
        );

        System.out.println("\n[GENERATOR]");
        System.out.println(answer);

        String review = reviewer.generate(
            "You are a critical software reviewer. "
            + "Identify weaknesses in this answer "
            + "and suggest improvements in three sentences.\n"
            + "Question: " + question + "\n"
            + "Answer: " + answer
        );

        System.out.println("\n[REVIEWER]");
        System.out.println(review);

        System.out.println(
            "\n[STATUS] Live agent test successful."
        );
    }
}
