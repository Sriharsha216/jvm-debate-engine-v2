package io.jvmdebate;

public class TokenAnalytics {

    private long totalInputTokens;
    private long totalOutputTokens;
    private long allocatedOutputTokens;

    private int apiCalls;
    private int truncatedResponses;
    private int missingTokenMetrics;

    public record Summary(
        int apiCalls,
        long totalInputTokens,
        long totalOutputTokens,
        long totalTokens,
        long allocatedOutputTokens,
        Long unusedOutputTokens,
        Double tokenUtilizationPercent,
        int truncatedResponses,
        int missingTokenMetrics,
        boolean metricsComplete,
        double apiCostINR
    ) {}

    public synchronized void record(
            LlamaClient.GenerationResult result,
            int outputBudget) {

        if (result == null || outputBudget <= 0) {

            throw new IllegalArgumentException(
                "Invalid generation metrics."
            );
        }

        apiCalls++;

        allocatedOutputTokens += outputBudget;

        if (result.inputTokens() >= 0) {

            totalInputTokens += result.inputTokens();
        }

        if (result.outputTokens() >= 0) {

            totalOutputTokens += result.outputTokens();
        }

        if (result.inputTokens() < 0
                || result.outputTokens() < 0) {

            missingTokenMetrics++;
        }

        if ("length".equalsIgnoreCase(
                result.doneReason())) {

            truncatedResponses++;
        }
    }

    public synchronized Summary snapshot() {

        boolean complete = missingTokenMetrics == 0;

        Long unused = complete
            ? allocatedOutputTokens - totalOutputTokens
            : null;

        Double utilization =
            complete && allocatedOutputTokens > 0

            ? (totalOutputTokens * 100.0)
                / allocatedOutputTokens

            : null;

        return new Summary(
            apiCalls,
            totalInputTokens,
            totalOutputTokens,
            totalInputTokens + totalOutputTokens,
            allocatedOutputTokens,
            unused,
            utilization,
            truncatedResponses,
            missingTokenMetrics,
            complete,
            0.0
        );
    }

    public static Summary combine(Summary... summaries) {

        long input = 0;
        long output = 0;
        long allocated = 0;

        int calls = 0;
        int truncated = 0;
        int missing = 0;

        double cost = 0;

        for (Summary summary : summaries) {

            if (summary == null) {
                continue;
            }

            input += summary.totalInputTokens();
            output += summary.totalOutputTokens();
            allocated += summary.allocatedOutputTokens();

            calls += summary.apiCalls();
            truncated += summary.truncatedResponses();
            missing += summary.missingTokenMetrics();

            cost += summary.apiCostINR();
        }

        boolean complete = missing == 0;

        Long unused = complete
            ? allocated - output
            : null;

        Double utilization =
            complete && allocated > 0
                ? output * 100.0 / allocated
                : null;

        return new Summary(
            calls,
            input,
            output,
            input + output,
            allocated,
            unused,
            utilization,
            truncated,
            missing,
            complete,
            cost
        );
    }

    public synchronized void reset() {

        totalInputTokens = 0;
        totalOutputTokens = 0;
        allocatedOutputTokens = 0;

        apiCalls = 0;
        truncatedResponses = 0;
        missingTokenMetrics = 0;
    }

    public static void main(String[] args) {

        TokenAnalytics analytics =
            new TokenAnalytics();

        analytics.record(
            new LlamaClient.GenerationResult(
                "Generator answer",
                68,
                110,
                12000,
                "stop"
            ),
            192
        );

        analytics.record(
            new LlamaClient.GenerationResult(
                "Reviewer answer",
                235,
                128,
                16000,
                "stop"
            ),
            256
        );

        System.out.println(
            "========== TOKEN ANALYTICS =========="
        );

        System.out.println(
            new com.google.gson.GsonBuilder()
                .setPrettyPrinting()
                .serializeNulls()
                .create()
                .toJson(analytics.snapshot())
        );

        System.out.println(
            "\n[STATUS] Token analytics test completed."
        );
    }
}

