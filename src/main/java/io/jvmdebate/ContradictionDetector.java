package io.jvmdebate;

import java.util.Locale;
import java.util.Set;
import java.util.Arrays;

public class ContradictionDetector {

    private static final Set<String> NEGATIONS = Set.of(
        "not", "no", "never", "cannot",
        "neither", "nor"
    );

    private static final String[][] OPPOSITES = {

        {"statically typed", "dynamically typed"},
        {"mutable", "immutable"},
        {"synchronous", "asynchronous"},
        {"enabled", "disabled"},
        {"increases", "decreases"},
        {"true", "false"},
        {"supported", "unsupported"},
        {"blocking", "non blocking"}
    };

    public record Evaluation(
        double similarity,
        double lexicalDisagreement,
        boolean possibleContradiction,
        double adjustedDisagreement
    ) {}

    private static String normalize(String text) {

        return text.toLowerCase(Locale.ROOT)
            .replace("n't", " not")
            .replaceAll("[^\\p{L}\\p{N}\\s]", " ")
            .replaceAll("\\s+", " ")
            .trim();
    }

    private static boolean hasNegation(String text) {

        return Arrays.stream(normalize(text).split("\\s+"))
            .anyMatch(NEGATIONS::contains);
    }

    private static boolean containsPhrase(
            String text,
            String phrase) {

        return (" " + normalize(text) + " ")
            .contains(" " + phrase + " ");
    }

    private static boolean hasOppositeTerms(
            String first,
            String second) {

        for (String[] pair : OPPOSITES) {

            boolean forward =
                containsPhrase(first, pair[0])
                && containsPhrase(second, pair[1]);

            boolean reverse =
                containsPhrase(first, pair[1])
                && containsPhrase(second, pair[0]);

            if (forward || reverse) {
                return true;
            }
        }

        return false;
    }

    public static Evaluation evaluate(
            String generator,
            String reviewer) {

        double similarity =
            DisagreementEvaluator.similarity(
                generator, reviewer
            );

        double lexicalDisagreement =
            1.0 - similarity;

        boolean negationConflict =
            similarity >= 0.40
            && hasNegation(generator)
                != hasNegation(reviewer);

        boolean oppositeConflict =
            similarity >= 0.30
            && hasOppositeTerms(generator, reviewer);

        boolean possibleContradiction =
            negationConflict || oppositeConflict;

        double adjustedDisagreement =
            possibleContradiction
                ? Math.max(lexicalDisagreement, 0.85)
                : lexicalDisagreement;

        return new Evaluation(
            similarity,
            lexicalDisagreement,
            possibleContradiction,
            adjustedDisagreement
        );
    }

    public static void main(String[] args) {

        var result = evaluate(
            "Java is statically typed",
            "Java is dynamically typed"
        );

        System.out.println(result);
    }
}