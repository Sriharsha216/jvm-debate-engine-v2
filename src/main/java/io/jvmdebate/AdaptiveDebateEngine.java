package io.jvmdebate;

import java.util.Scanner;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import com.google.gson.GsonBuilder;

public class AdaptiveDebateEngine {

    private final AdaptiveController controller =
        new AdaptiveController();

    private final AIProviderManager providerManager =
        new AIProviderManager();

    private final AIProviderManager.Mode executionMode;

    private final AIProvider generatorProvider;

    private final AIProvider reviewerProvider;

    private ExecutionTimeBudget activeTimeBudget;

    private static final long DEFAULT_TIME_BUDGET_MS =
        60_000;

    private long remainingRequestTimeout()
            throws java.net.http.HttpTimeoutException {

        long remaining = activeTimeBudget.remainingMs();

        if (remaining <= 0) {

            throw new java.net.http.HttpTimeoutException(
                "Debate time budget exhausted."
            );
        }

        return remaining;
    }

    public AdaptiveDebateEngine() {
        this(AIProviderManager.Mode.SIMULATION);
    }

    public AdaptiveDebateEngine(
            AIProviderManager.Mode mode) {

        this.executionMode = mode;

        if (mode == AIProviderManager.Mode.LIVE
                && !AIProviderManager.isOllamaAvailable()) {

            throw new IllegalStateException(
                "Ollama or required model is unavailable."
            );
        }

        this.generatorProvider =
            providerManager.getGenerator(mode);

        this.reviewerProvider =
            providerManager.getReviewer(mode);
    }

    public record RoundResult(
        int round,
        String mode,
        String generator,
        String reviewer,
        String revisedAnswer,
        double disagreement,
        double cpu,
        double heapPercent,
        String decision,
        String independentAnswer,
        String reviewVerdict,
        String reviewFeedback
    ) {
        public RoundResult(
            int round, String mode,
            String generator, String reviewer,
            String revisedAnswer, double disagreement,
            double cpu, double heapPercent,
            String decision
        ) {
            this(round, mode, generator, reviewer,
                revisedAnswer, disagreement, cpu,
                heapPercent, decision, "", "UNKNOWN", "");
        }
    }

    public record DebateResult(
        String question,
        String strategy,
        String mode,
        List<RoundResult> rounds,
        String finalAnswer,
        int totalRounds,
        int operations,
        int optimizedRounds,
        double latencyMs,
        double heapChangeMB,
        long gcEvents,
        long gcTimeMs,
        int realApiCalls,
        String qualityStatus,
        String stopReason,
        TokenAnalytics.Summary tokenAnalytics,
        ExecutionTimeBudget.Summary timeAnalytics
    ) {}

    private String generateAnswer(
            String question,
            int round,
            String previousAnswer) throws Exception {

        if (executionMode == AIProviderManager.Mode.LIVE) {

            var budget = TokenBudgetManager.allocate(question);

            String prompt =
                "Answer the question directly and accurately. "
                + "Use at most 100 words. "
                + "Avoid introductions and unnecessary examples. "
                + "Do not include code unless requested."
                + "\nQuestion: " + question
                + (previousAnswer.isBlank()
                    ? ""
                    : "\nImprove this previous answer: "
                        + previousAnswer);

            if (generatorProvider instanceof LlamaClient llama) {
                return llama.generate(
                    prompt,
                    budget,
                    remainingRequestTimeout()
                );
            }

            return generatorProvider.generate(prompt);
        }

        var fixture =
            BenchmarkDataset.findQuestion(question);

        if (fixture != null) {

            return round == 1
                ? fixture.generatorAnswer()
                : fixture.reviewerAnswer();
        }

        return generatorProvider.generate(question);
    }

    private String generateIndependentAnswer(
        String question) throws Exception {

    String prompt =
        "Answer the following question accurately. "
        + "Use concise language. "
        + "State uncertainty if necessary. "
        + "Do not invent facts.\nQuestion: "
        + question;

    if (reviewerProvider instanceof LlamaClient llama) {

        return llama.generate(
            prompt,
            TokenBudgetManager.allocate(question),
            remainingRequestTimeout()
        );
    }

    throw new IllegalStateException(
        "Independent local inference unavailable."
    );
}

    private String reviewAnswer(
            String question,
            String generator,
            int round) throws Exception {

        if (executionMode == AIProviderManager.Mode.LIVE) {

            if (reviewerProvider instanceof LlamaClient llama) {

                return llama.generateStructured(
                    LiveAgreementEvaluator.buildReviewPrompt(
                        question, generator
                    ),
                    TokenBudgetManager.allocate(question),
                    remainingRequestTimeout()
                );
            }

            throw new IllegalStateException(
                "Structured reviewer unavailable."
            );
        }

        var fixture =
            BenchmarkDataset.findQuestion(question);

        if (fixture != null) {

            return fixture.reviewerAnswer();
        }

        return reviewerProvider.generate(
            "Question: " + question
            + "\nProposed answer: " + generator
            + "\nProvide an independent answer."
        );
    }

    private void resetSessionAnalytics() {

        if (generatorProvider instanceof LlamaClient llama) {
            llama.resetTokenAnalytics();
        }

        if (reviewerProvider != generatorProvider
                && reviewerProvider instanceof LlamaClient llama) {

            llama.resetTokenAnalytics();
        }
    }

    private TokenAnalytics.Summary collectTokenAnalytics() {

        if (executionMode != AIProviderManager.Mode.LIVE) {
            return null;
        }

        TokenAnalytics.Summary generatorSummary = null;
        TokenAnalytics.Summary reviewerSummary = null;

        if (generatorProvider instanceof LlamaClient llama) {

            generatorSummary = llama.getTokenSummary();
        }

        if (reviewerProvider != generatorProvider
                && reviewerProvider instanceof LlamaClient llama) {

            reviewerSummary = llama.getTokenSummary();
        }

        return TokenAnalytics.combine(
            generatorSummary,
            reviewerSummary
        );
    }

    public synchronized DebateResult execute(
            String question,
            String strategy) throws Exception {

        if (question == null || question.isBlank()) {

            throw new IllegalArgumentException(
                "Question cannot be empty."
            );
        }

        if (!List.of("single", "fixed", "adaptive")
                .contains(strategy)) {

            throw new IllegalArgumentException(
                "Invalid strategy."
            );
        }

        if (executionMode == AIProviderManager.Mode.LIVE) {

            var budget = TokenBudgetManager.allocate(question);

            System.out.println(
                "[QUESTION COMPLEXITY] " + budget.complexity()
            );

            System.out.println(
                "[GENERATOR BUDGET] " + budget.generatorTokens()
            );

            System.out.println(
                "[REVIEWER BUDGET] " + budget.reviewerTokens()
            );

            System.out.println(
                "[CONTEXT BUDGET] " + budget.contextTokens()
            );
        }

        resetSessionAnalytics();

        long configuredBudget = Long.getLong(
            "debate.timeBudgetMs",
            DEFAULT_TIME_BUDGET_MS
        );

        activeTimeBudget =
            new ExecutionTimeBudget(configuredBudget);

        System.out.println(
            "[TIME BUDGET] " + configuredBudget + " ms"
        );

        long start = System.nanoTime();

        double initialHeap =
            JVMMonitor.getHeapUsedMB();

        long initialGC =
            JVMMonitor.getGCCount();

        long initialGCTime =
            JVMMonitor.getGCTime();

        List<RoundResult> results =
            new ArrayList<>();

        boolean optimized = false;

        int operations = 0;
        int optimizedRounds = 0;

        String qualityStatus =
            executionMode == AIProviderManager.Mode.LIVE
                ? "UNVERIFIED" : "SIMULATED";

        String stopReason = "MAX_ROUNDS";

        String answer = "";
        String previousGenerator = "";

        int maxRounds =
            strategy.equals("single") ? 1 : 5;

        for (int round = 1;
                round <= maxRounds;
                round++) {

            if (executionMode == AIProviderManager.Mode.LIVE
                    && activeTimeBudget.isExpired()) {

                stopReason = "TIME_BUDGET_EXHAUSTED";
                break;
            }

            String generator;
            String reviewer;
            String mode;
            String decision;

            double disagreement = -1;

            String independentAnswer = "";
            String reviewVerdict = "NOT_EXECUTED";
            String reviewFeedback = "";

            if (executionMode == AIProviderManager.Mode.LIVE
                    && strategy.equals("adaptive")
                    && round > 1
                    && !answer.isBlank()) {

                generator = answer;

                mode = "CORRECTION_AWARE_REVIEW";

                optimizedRounds++;

            } else if (optimized
                    && !previousGenerator.isBlank()) {

                generator = previousGenerator;

                mode = "OPTIMIZED_REVIEW";

                optimizedRounds++;

            } else {

                try {

                    generator = generateAnswer(
                        question, round, answer
                    );

                    operations++;

                } catch (
                    java.net.http.HttpTimeoutException ex
                ) {

                    stopReason = "GENERATOR_TIMEOUT";

                    System.out.println(
                        "[TIMEOUT] Generator deadline reached."
                    );

                    break;

                } catch (
                    LlamaClient.ContextOverflowException ex
                ) {

                    stopReason = "GENERATOR_CONTEXT_OVERFLOW";

                    if (answer.isBlank()) {

                        answer =
                            "Question exceeds the estimated context "
                            + "capacity. Please shorten your question.";

                        qualityStatus = "UNVERIFIED";
                    }

                    System.out.println(
                        "[CONTEXT BLOCKED] " + ex.getMessage()
                    );

                    break;
                }

                mode = "STANDARD_DEBATE";
            }

            previousGenerator = generator;

            if (strategy.equals("single")) {

                mode = "SINGLE_AGENT";

                stopReason = "SINGLE_AGENT_COMPLETED";

                reviewer = "Not executed.";

                answer = generator;

                decision = "STOP";

            } else {

                if (executionMode == AIProviderManager.Mode.LIVE
                        && strategy.equals("adaptive")
                        && round > 1
                        && reviewerProvider instanceof LlamaClient llama) {

                    var prediction =
                        llama.getReviewerPrediction();

                    long remaining =
                        activeTimeBudget.remainingMs();

                    System.out.println(
                        "[PREDICTED REVIEW TIME] "
                        + prediction.predictedNextCallMs()
                        + " ms"
                    );

                    System.out.println(
                        "[AVAILABLE TIME] "
                        + remaining + " ms"
                    );

                    if (prediction.samples() > 0
                            && remaining
                            < prediction.predictedNextCallMs()) {

                        answer = generator;

                        qualityStatus = "UNVERIFIED";

                        stopReason =
                            "PREDICTIVE_TIME_LIMIT";

                        System.out.println(
                            "[PREDICTIVE STOP] "
                            + "Insufficient time for next review."
                        );

                        break;
                    }
                }

                try {

                    if (executionMode == AIProviderManager.Mode.LIVE
                            && round == 1
                            && strategy.equals("adaptive")) {

                        independentAnswer =
                            generateIndependentAnswer(question);

                        operations++;
                    }

                    String reviewInput = generator;

                    if (!independentAnswer.isBlank()) {

                        reviewInput =
                            "Candidate A:\n" + generator
                            + "\nCandidate B:\n"
                            + independentAnswer
                            + "\nCompare both candidates fairly. "
                            + "Select or combine supported claims. "
                            + "Explain meaningful differences. "
                            + "Do not force disagreement.";
                    }

                    reviewer = reviewAnswer(
                        question,
                        reviewInput,
                        round
                    );

                    operations++;

                } catch (
                    java.net.http.HttpTimeoutException ex
                ) {

                    answer = generator;
                    qualityStatus = "UNVERIFIED";
                    stopReason = "REVIEWER_TIMEOUT";

                    results.add(new RoundResult(
                        round,
                        mode,
                        generator,
                        "Review timed out.",
                        answer,
                        -1,
                        -1,
                        -1,
                        "STOP", independentAnswer, "UNKNOWN", "Comparative review incomplete."
                    ));

                    System.out.println(
                        "[TIMEOUT] Available answer preserved."
                    );

                    break;

                } catch (
                    LlamaClient.ContextOverflowException ex
                ) {

                    answer = generator;

                    qualityStatus = "UNVERIFIED";

                    stopReason = "REVIEWER_CONTEXT_OVERFLOW";

                    results.add(new RoundResult(
                        round,
                        mode,
                        generator,
                        "Review blocked by context guard.",
                        answer,
                        -1,
                        -1,
                        -1,
                        "STOP", independentAnswer, "UNKNOWN", "Comparative review incomplete."
                    ));

                    System.out.println(
                        "[CONTEXT BLOCKED] " + ex.getMessage()
                    );

                    System.out.println(
                        "[FALLBACK] Generator answer preserved."
                    );

                    break;
                }

                boolean reviewerAccepted = false;

                LiveAgreementEvaluator.Verdict verdict =
                    LiveAgreementEvaluator.Verdict.UNKNOWN;
                boolean invalidReview = false;

                if (executionMode == AIProviderManager.Mode.LIVE) {

                    var liveEvaluation =
                        LiveAgreementEvaluator.evaluate(reviewer);

                    reviewVerdict = liveEvaluation.verdict().name();
                    reviewFeedback = liveEvaluation.feedback();

                    if (liveEvaluation.valid()) {

                        reviewer =
                            liveEvaluation.correctedAnswer();

                        verdict = liveEvaluation.verdict();

                        reviewerAccepted =
                            verdict ==
                            LiveAgreementEvaluator.Verdict.AGREE;

                        System.out.println(
                            "[REVIEW VERDICT] "
                            + liveEvaluation.verdict()
                        );

                    } else {

                        invalidReview = true;

                        reviewer = generator;

                        System.out.println(
                            "[REVIEW VERDICT] UNKNOWN"
                        );

                        System.out.println(
                            "[FALLBACK] Generator answer preserved."
                        );
                    }
                }

                var evaluation =
                    ContradictionDetector.evaluate(
                        generator,
                        reviewer
                    );

                disagreement =
                    evaluation.adjustedDisagreement();

                answer = reviewer;

                double currentCpu =
                    JVMMonitor.getCpuUsage();

                double currentHeap =
                    JVMMonitor.getHeapUsagePercent();

                if (strategy.equals("adaptive")) {

                    decision = controller.decide(
                        disagreement,
                        round,
                        currentCpu,
                        currentHeap
                    ).name();

                } else {

                    decision = "CONTINUE";
                }

                if (executionMode == AIProviderManager.Mode.LIVE) {

                    boolean approved =
                        !invalidReview
                        && reviewerAccepted
                        && !evaluation.possibleContradiction();

                    boolean stagnant =
                        !invalidReview
                        && generator.strip()
                            .replaceAll("\\s+", " ")
                            .equalsIgnoreCase(
                                reviewer.strip()
                                    .replaceAll("\\s+", " ")
                            );

                    qualityStatus = approved
                        ? "REVIEWER_APPROVED"
                        : "UNVERIFIED";

                    if (invalidReview) {
                        disagreement = -1;
                    }

                    if (currentHeap >= 90) {

                        decision = "STOP";
                        stopReason = "HEAP_LIMIT";

                    } else if (strategy.equals("adaptive")
                            && approved) {

                        decision = "STOP";
                        stopReason = "REVIEWER_AGREEMENT";

                    } else if (strategy.equals("adaptive")
                            && stagnant) {

                        decision = "STOP";
                        stopReason = "UNVERIFIED_STAGNATION";

                    } else if (round >= maxRounds) {

                        decision = "STOP";
                        stopReason = "MAX_ROUNDS";

                    } else {

                        decision = "CONTINUE";
                    }

                    System.out.println(
                        "[QUALITY STATUS] " + qualityStatus
                    );

                    if (decision.equals("STOP")) {

                        System.out.println(
                            "[STOP REASON] " + stopReason
                        );
                    }

                } else if (round == maxRounds) {

                    decision = "STOP";
                }
            }

            double cpu =
                JVMMonitor.getCpuUsage();

            double heapPercent =
                JVMMonitor.getHeapUsagePercent();

            results.add(new RoundResult(
                round,
                mode,
                generator,
                reviewer,
                answer,
                disagreement,
                Double.isFinite(cpu) ? cpu : -1,
                Double.isFinite(heapPercent)
                    ? heapPercent : -1,
                decision,
                independentAnswer,
                reviewVerdict,
                reviewFeedback
            ));

            if (decision.equals("STOP")) {
                break;
            }

            optimized =
                decision.equals("OPTIMIZE");
        }

        double latency =
            (System.nanoTime() - start)
                / 1_000_000.0;

        if (answer.isBlank()) {

            answer =
                "No answer completed within the execution budget.";

            qualityStatus = "UNVERIFIED";
        }

        System.out.println(
            "[TIME REMAINING] "
            + activeTimeBudget.remainingMs()
            + " ms"
        );

        System.out.println(
            "[FINAL STOP REASON] " + stopReason
        );

        TokenAnalytics.Summary tokenSummary =
            collectTokenAnalytics();

        ExecutionTimeBudget.Summary timeSummary =
            executionMode == AIProviderManager.Mode.LIVE
                ? activeTimeBudget.snapshot()
                : null;

        return new DebateResult(
            question,
            strategy,
            executionMode.name(),
            results,
            answer,
            results.size(),
            operations,
            optimizedRounds,
            latency,
            JVMMonitor.getHeapUsedMB() - initialHeap,
            JVMMonitor.getGCCount() - initialGC,
            JVMMonitor.getGCTime() - initialGCTime,
            executionMode == AIProviderManager.Mode.LIVE
                ? operations : 0,
            qualityStatus,
            executionMode == AIProviderManager.Mode.SIMULATION
                ? "SIMULATION_COMPLETED" : stopReason,
            tokenSummary,
            timeSummary
        );
    }

    public void run(String question)
            throws Exception {

        DebateResult result =
            execute(question, "adaptive");

        System.out.println(
            new GsonBuilder()
                .setPrettyPrinting()
                .serializeNulls()
                .create()
                .toJson(result)
        );
    }

    public static void main(String[] args)
            throws Exception {

        Scanner scanner =
            new Scanner(System.in);

        System.out.print(
            "Enter your question: "
        );

        String question =
            scanner.nextLine();

        AIProviderManager.Mode mode =
            args.length > 0
            && args[0].equalsIgnoreCase("live")
                ? AIProviderManager.Mode.LIVE
                : AIProviderManager.Mode.SIMULATION;

        new AdaptiveDebateEngine(mode).run(question);
    }
}








