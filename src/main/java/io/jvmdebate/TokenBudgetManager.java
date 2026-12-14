package io.jvmdebate;

import java.util.Locale;
import java.util.regex.Pattern;

public class TokenBudgetManager {

    public enum Complexity {
        SIMPLE,
        MEDIUM,
        COMPLEX
    }

    public record TokenBudget(
        Complexity complexity,
        int generatorTokens,
        int reviewerTokens,
        int contextTokens
    ) {}

    private static final Pattern COMPLEX_TASK =
        Pattern.compile(
            "\\b(implement|design|architecture|derive|"
            + "algorithm|debug|optimize|prove|"
            + "step.by.step|source code)\\b"
        );

    private static final Pattern MEDIUM_TASK =
        Pattern.compile(
            "\\b(compare|difference|explain|"
            + "advantages|disadvantages|"
            + "working|example|why|how)\\b"
        );

    public static Complexity classify(String question) {

        if (question == null || question.isBlank()) {

            throw new IllegalArgumentException(
                "Question cannot be empty."
            );
        }

        String text = question
            .toLowerCase(Locale.ROOT)
            .strip();

        int words = text.split("\\s+").length;

        if (words >= 40
                || COMPLEX_TASK.matcher(text).find()) {

            return Complexity.COMPLEX;
        }

        if (words >= 15
                || MEDIUM_TASK.matcher(text).find()) {

            return Complexity.MEDIUM;
        }

        return Complexity.SIMPLE;
    }

    public static TokenBudget allocate(String question) {

        Complexity complexity = classify(question);

        return switch (complexity) {

            case SIMPLE ->
                new TokenBudget(
                    complexity, 128, 192, 2048
                );

            case MEDIUM ->
                new TokenBudget(
                    complexity, 192, 256, 2048
                );

            case COMPLEX ->
                new TokenBudget(
                    complexity, 384, 512, 2048
                );
        };
    }

    public static void main(String[] args) {

        String[] questions = {

            "What is JVM?",

            "What is the difference between "
                + "a process and a thread in Java?",

            "Design a concurrent task scheduling "
                + "algorithm using Java virtual threads."
        };

        System.out.println(
            "========== TOKEN BUDGET MANAGER =========="
        );

        for (String question : questions) {

            TokenBudget budget = allocate(question);

            System.out.println(
                "\nQuestion: " + question
            );

            System.out.println(
                "Complexity: " + budget.complexity()
            );

            System.out.println(
                "Generator Budget: "
                + budget.generatorTokens()
            );

            System.out.println(
                "Reviewer Budget: "
                + budget.reviewerTokens()
            );

            System.out.println(
                "Context Budget: "
                + budget.contextTokens()
            );
        }

        System.out.println(
            "\n[STATUS] Token allocation test completed."
        );
    }
}
