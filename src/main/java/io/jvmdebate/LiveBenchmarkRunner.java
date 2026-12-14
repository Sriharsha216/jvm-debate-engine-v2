package io.jvmdebate;

import java.util.*;
import java.nio.file.*;
import com.google.gson.GsonBuilder;

public class LiveBenchmarkRunner {

    private static final String[] QUESTIONS = {

        "What is the difference between JVM and JDK?",

        "What is the difference between a process and a thread in Java?",

        "Explain garbage collection in Java."
    };

    private static final String[] STRATEGIES = {
        "single", "fixed", "adaptive"
    };

    public record BenchmarkResult(
        String question,
        String strategy,
        boolean successful,
        double latencyMs,
        int rounds,
        int apiCalls,
        Long totalTokens,
        Double tokenUtilization,
        String qualityStatus,
        String stopReason,
        Boolean deadlineReached,
        String finalAnswer,
        String error
    ) {}

    public static void main(String[] args)
            throws Exception {

        System.setProperty(
            "debate.timeBudgetMs", "60000"
        );

        List<BenchmarkResult> results =
            new ArrayList<>();

        var gson = new GsonBuilder()
            .setPrettyPrinting()
            .serializeNulls()
            .create();

        System.out.println(
            "\n========== LIVE JVM BENCHMARK =========="
        );

        System.out.println("Model: llama3.2:1b");
        System.out.println("Questions: " + QUESTIONS.length);
        System.out.println("Strategies: 3");
        System.out.println("Total executions: 9");
        System.out.println("Time budget: 60000 ms per run");

        long benchmarkStart = System.nanoTime();

        for (int q = 0; q < QUESTIONS.length; q++) {

            String question = QUESTIONS[q];

            for (int s = 0; s < STRATEGIES.length; s++) {

                String strategy =
                    STRATEGIES[(s + q) % STRATEGIES.length];

                System.out.println(
                    "\n========================================"
                );

                System.out.println(
                    "QUESTION: " + question
                );

                System.out.println(
                    "STRATEGY: " + strategy.toUpperCase()
                );

                long runStart = System.nanoTime();

                try {

                    AdaptiveDebateEngine engine =
                        new AdaptiveDebateEngine(
                            AIProviderManager.Mode.LIVE
                        );

                    var result =
                        engine.execute(question, strategy);

                    var tokens = result.tokenAnalytics();
                    var time = result.timeAnalytics();

                    boolean completeTokens =
                        tokens != null
                        && tokens.metricsComplete()
                        && tokens.apiCalls()
                            == result.realApiCalls()
                        && !result.stopReason()
                            .contains("TIMEOUT");

                    boolean successful =
                        !result.stopReason().contains("TIMEOUT")
                        && !result.stopReason().contains("OVERFLOW")
                        && !result.finalAnswer().isBlank()
                        && !result.finalAnswer().startsWith(
                            "No answer completed"
                        );

                    results.add(new BenchmarkResult(
                        question,
                        strategy,
                        successful,
                        result.latencyMs(),
                        result.totalRounds(),
                        result.realApiCalls(),
                        completeTokens
                            ? tokens.totalTokens() : null,
                        completeTokens
                            ? tokens.tokenUtilizationPercent()
                            : null,
                        result.qualityStatus(),
                        result.stopReason(),
                        time == null
                            ? null : time.deadlineReached(),
                        result.finalAnswer(),
                        null
                    ));

                    System.out.println(
                        "[BENCHMARK] Execution recorded."
                    );

                } catch (Exception ex) {

                    results.add(new BenchmarkResult(
                        question,
                        strategy,
                        false,
                        (System.nanoTime() - runStart)
                            / 1_000_000.0,
                        0,
                        -1,
                        null,
                        null,
                        "UNVERIFIED",
                        "ERROR",
                        null,
                        null,
                        ex.toString()
                    ));

                    System.out.println(
                        "[BENCHMARK ERROR] " + ex
                    );
                }

                Files.writeString(
                    Path.of("live-benchmark-results.json"),
                    gson.toJson(results)
                );
            }
        }

        System.out.println(
            "\n========== BENCHMARK SUMMARY =========="
        );

        System.out.printf(
            "%-12s %8s %12s %10s %12s%n",
            "Strategy",
            "Valid",
            "Avg Time(s)",
            "Avg Calls",
            "Avg Tokens"
        );

        for (String strategy : STRATEGIES) {

            var group = results.stream()
                .filter(r -> r.strategy().equals(strategy))
                .filter(BenchmarkResult::successful)
                .toList();

            double latency = group.stream()
                .mapToDouble(BenchmarkResult::latencyMs)
                .average()
                .orElse(Double.NaN);

            double calls = group.stream()
                .mapToInt(BenchmarkResult::apiCalls)
                .average()
                .orElse(Double.NaN);

            double tokens = group.stream()
                .filter(r -> r.totalTokens() != null)
                .mapToLong(BenchmarkResult::totalTokens)
                .average()
                .orElse(Double.NaN);

            System.out.printf(
                Locale.US,
                "%-12s %8d %12.2f %10.2f %12.2f%n",
                strategy.toUpperCase(),
                group.size(),
                latency / 1000.0,
                calls,
                tokens
            );
        }

        double duration =
            (System.nanoTime() - benchmarkStart)
                / 1_000_000_000.0;

        System.out.printf(
            "%nTotal benchmark duration: %.2f seconds%n",
            duration
        );

        System.out.println(
            "Results saved: live-benchmark-results.json"
        );

        System.out.println(
            "[STATUS] Benchmark completed."
        );
    }
}
