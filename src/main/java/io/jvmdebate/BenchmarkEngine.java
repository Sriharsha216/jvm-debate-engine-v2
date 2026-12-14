package io.jvmdebate;

import java.util.ArrayList;
import java.util.List;
import com.google.gson.GsonBuilder;

public class BenchmarkEngine {

    private static final int TRIALS = 10;

    private final AdaptiveDebateEngine engine =
        new AdaptiveDebateEngine();

    public record StrategyResult(
        String strategy,
        double rounds,
        double operations,
        double latencyMs,
        double heapChangeMB,
        long gcEvents,
        double averageF1,
        double exactMatchRate,
        double contradictionRate,
        double averageGeneratedWords
    ) {}

    public record QuestionResult(
        String id,
        String category,
        String question,
        List<StrategyResult> results
    ) {}

    public record BenchmarkResult(
        String mode,
        int trials,
        List<StrategyResult> results,
        double latencyReduction,
        double operationReduction,
        int realApiCalls,
        String accuracy,
        int totalQuestions,
        int totalExecutions,
        List<QuestionResult> questionResults
    ) {}

    private static final String[] STRATEGIES = {
        "SINGLE_AGENT",
        "FIXED_DEBATE",
        "ADAPTIVE_DEBATE"
    };

    private static final String[] ENGINE_STRATEGIES = {
        "single",
        "fixed",
        "adaptive"
    };

    private static class Metrics {

        double rounds;
        double operations;
        double latency;
        double heap;
        long gc;
        int executions;

        double f1Total;
        int exactMatches;
        int contradictions;
        long generatedWords;

        private int countWords(String text) {

            if (text == null || text.isBlank()) {
                return 0;
            }

            return text.trim().split("\\s+").length;
        }

        void add(AdaptiveDebateEngine.DebateResult result, String reference) {

            rounds += result.totalRounds();
            operations += result.operations();
            latency += result.latencyMs();
            heap += result.heapChangeMB();
            gc += result.gcEvents();
            executions++;

            var evaluation = AnswerEvaluator.evaluate(
                result.finalAnswer(),
                reference
            );

            f1Total += evaluation.f1Score();

            if (evaluation.exactMatch()) {
                exactMatches++;
            }

            if (evaluation.possibleContradiction()) {
                contradictions++;
            }

            for (var round : result.rounds()) {

                if (!round.mode().equals("OPTIMIZED_REVIEW")) {
                    generatedWords += countWords(
                        round.generator()
                    );
                }

                if (!round.mode().equals("SINGLE_AGENT")) {
                    generatedWords += countWords(
                        round.reviewer()
                    );
                }
            }
        }

        StrategyResult summarize(String strategy) {

            return new StrategyResult(
                strategy,
                rounds / executions,
                operations / executions,
                latency / executions,
                heap / executions,
                gc,
                f1Total / executions,
                (double) exactMatches / executions,
                (double) contradictions / executions,
                (double) generatedWords / executions
            );
        }
    }

    private Metrics[] createMetrics() {

        return new Metrics[] {
            new Metrics(),
            new Metrics(),
            new Metrics()
        };
    }

    public synchronized BenchmarkResult execute()
            throws Exception {

        var questions =
            BenchmarkDataset.getQuestions();

        Metrics[] overall = createMetrics();

        List<QuestionResult> questionResults =
            new ArrayList<>();

        System.out.println(
            "[BENCHMARK] JVM warm-up started."
        );

        for (var question : questions) {

            for (String strategy : ENGINE_STRATEGIES) {

                engine.execute(
                    question.question(),
                    strategy
                );
            }
        }

        System.out.println(
            "[BENCHMARK] Warm-up completed."
        );

        for (var question : questions) {

            Metrics[] local = createMetrics();

            System.out.println(
                "\n[QUESTION] "
                + question.id()
                + " - "
                + question.category()
            );

            for (int trial = 0;
                    trial < TRIALS;
                    trial++) {

                for (int offset = 0;
                        offset < 3;
                        offset++) {

                    int i = (trial + offset) % 3;

                    var result = engine.execute(
                        question.question(),
                        ENGINE_STRATEGIES[i]
                    );

                    local[i].add(result, question.referenceAnswer());
                    overall[i].add(result, question.referenceAnswer());
                }

                System.out.println(
                    "[TRIAL] "
                    + (trial + 1)
                    + "/" + TRIALS
                );
            }

            List<StrategyResult> localResults =
                new ArrayList<>();

            for (int i = 0; i < 3; i++) {

                localResults.add(
                    local[i].summarize(
                        STRATEGIES[i]
                    )
                );
            }

            questionResults.add(
                new QuestionResult(
                    question.id(),
                    question.category(),
                    question.question(),
                    localResults
                )
            );
        }

        List<StrategyResult> results =
            new ArrayList<>();

        for (int i = 0; i < 3; i++) {

            results.add(
                overall[i].summarize(
                    STRATEGIES[i]
                )
            );
        }

        double fixedLatency =
            results.get(1).latencyMs();

        double adaptiveLatency =
            results.get(2).latencyMs();

        double fixedOperations =
            results.get(1).operations();

        double adaptiveOperations =
            results.get(2).operations();

        double latencyReduction =
            fixedLatency > 0
                ? (1 - adaptiveLatency
                    / fixedLatency) * 100
                : 0;

        double operationReduction =
            fixedOperations > 0
                ? (1 - adaptiveOperations
                    / fixedOperations) * 100
                : 0;

        return new BenchmarkResult(
            "SIMULATION",
            TRIALS,
            results,
            latencyReduction,
            operationReduction,
            0,
            "Not evaluated",
            questions.size(),
            questions.size() * TRIALS * 3,
            questionResults
        );
    }

    public void benchmark() throws Exception {

        BenchmarkResult result = execute();

        System.out.println(
            new GsonBuilder()
                .setPrettyPrinting()
                .create()
                .toJson(result)
        );
    }

    public static void main(String[] args)
            throws Exception {

        new BenchmarkEngine().benchmark();
    }
}