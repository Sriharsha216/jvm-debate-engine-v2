package io.jvmdebate;

import java.util.HashSet;
import java.util.Set;
import java.util.Locale;
import com.google.gson.GsonBuilder;

public class AnswerEvaluator {

    public record Evaluation(
        double precision,
        double recall,
        double f1Score,
        boolean exactMatch,
        boolean possibleContradiction
    ) {}

    private static Set<String> tokenize(String text) {

        Set<String> tokens = new HashSet<>();

        if (text == null || text.isBlank()) {
            return tokens;
        }

        String normalized = text
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^\\p{L}\\p{N}\\s]", " ")
            .trim();

        for (String token : normalized.split("\\s+")) {

            if (!token.isBlank()) {
                tokens.add(token);
            }
        }

        return tokens;
    }

    public static Evaluation evaluate(
            String answer,
            String reference) {

        Set<String> generated = tokenize(answer);
        Set<String> expected = tokenize(reference);

        if (generated.isEmpty() || expected.isEmpty()) {

            return new Evaluation(
                0, 0, 0, false, false
            );
        }

        Set<String> intersection =
            new HashSet<>(generated);

        intersection.retainAll(expected);

        double precision =
            (double) intersection.size()
            / generated.size();

        double recall =
            (double) intersection.size()
            / expected.size();

        double f1 = precision + recall == 0
            ? 0
            : 2 * precision * recall
                / (precision + recall);

        boolean exactMatch =
            answer.trim().equalsIgnoreCase(
                reference.trim()
            );

        boolean contradiction =
            ContradictionDetector
                .evaluate(answer, reference)
                .possibleContradiction();

        return new Evaluation(
            precision,
            recall,
            f1,
            exactMatch,
            contradiction
        );
    }

    public static void main(String[] args)
            throws Exception {

        AdaptiveDebateEngine engine =
            new AdaptiveDebateEngine();

        GsonBuilder gson =
            new GsonBuilder().setPrettyPrinting();

        for (var question :
                BenchmarkDataset.getQuestions()) {

            var result = engine.execute(
                question.question(),
                "adaptive"
            );

            var evaluation = evaluate(
                result.finalAnswer(),
                question.referenceAnswer()
            );

            System.out.println(
                "\nQUESTION: " + question.id()
                + " | " + question.category()
            );

            System.out.println(
                gson.create().toJson(evaluation)
            );
        }

        System.out.println(
            "\nEvaluation completed."
        );

        System.out.println(
            "Metric: Lexical reference overlap"
        );

        System.out.println(
            "Independent factual accuracy: Not evaluated"
        );
    }
}