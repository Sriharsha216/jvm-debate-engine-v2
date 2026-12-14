package io.jvmdebate;

import java.util.HashSet;
import java.util.Set;
import java.util.Locale;

public class DisagreementEvaluator {

    private static Set<String> tokenize(String text) {

        Set<String> words = new HashSet<>();

        if (text == null || text.isBlank()) {
            return words;
        }

        String normalized = text
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^\\p{L}\\p{N}\\s]", " ");

        for (String word : normalized.split("\\s+")) {

            if (!word.isBlank()) {
                words.add(word);
            }
        }

        return words;
    }

    public static double similarity(
            String first,
            String second) {

        Set<String> a = tokenize(first);
        Set<String> b = tokenize(second);

        if (a.isEmpty() || b.isEmpty()) {
            throw new IllegalArgumentException(
                "Both responses must contain words."
            );
        }

        Set<String> intersection =
            new HashSet<>(a);

        intersection.retainAll(b);

        Set<String> union =
            new HashSet<>(a);

        union.addAll(b);

        return (double) intersection.size()
                / union.size();
    }

    public static double disagreement(
            String first,
            String second) {

        return 1.0 - similarity(first, second);
    }

    public static void main(String[] args) {

        String generator =
            "Java supports virtual threads";

        String reviewer =
            "Java supports lightweight virtual threads";

        double similarity =
            similarity(generator, reviewer);

        double disagreement =
            disagreement(generator, reviewer);

        System.out.println("==========================");
        System.out.println(" DISAGREEMENT EVALUATOR");
        System.out.println("==========================");

        System.out.println("Generator: " + generator);
        System.out.println("Reviewer: " + reviewer);

        System.out.printf(
            "Similarity: %.2f%%%n",
            similarity * 100
        );

        System.out.printf(
            "Lexical disagreement: %.2f%%%n",
            disagreement * 100
        );
    }
}