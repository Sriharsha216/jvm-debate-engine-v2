package io.jvmdebate;

import java.nio.charset.StandardCharsets;

public final class ContextWindowGuard {

    private static final int SAFETY_RESERVE = 128;

    private ContextWindowGuard() {}

    public record Assessment(
        int estimatedInputTokens,
        int requestedOutputTokens,
        int contextCapacity,
        int safetyReserve,
        long estimatedTotalTokens,
        long remainingTokens,
        boolean safe
    ) {}

    public static int estimateTokens(String text) {

        if (text == null || text.isEmpty()) {
            return 0;
        }

        int bytes = text.getBytes(
            StandardCharsets.UTF_8
        ).length;

        return bytes;
    }

    public static Assessment assess(
            String prompt,
            int outputBudget,
            int contextBudget) {

        if (outputBudget <= 0 || contextBudget <= 0) {

            throw new IllegalArgumentException(
                "Invalid context or output budget."
            );
        }

        int input = estimateTokens(prompt);

        long total =
            (long) input
            + outputBudget
            + SAFETY_RESERVE;

        long remaining =
            contextBudget - total;

        return new Assessment(
            input,
            outputBudget,
            contextBudget,
            SAFETY_RESERVE,
            total,
            remaining,
            remaining >= 0
        );
    }

    public static void main(String[] args) {

        String normalPrompt =
            "Explain the difference between JVM and JDK.";

        String oversizedPrompt =
            "Explain Java architecture in detail. "
                .repeat(200);

        var normal = assess(
            normalPrompt,
            256,
            2048
        );

        var oversized = assess(
            oversizedPrompt,
            256,
            2048
        );

        var gson = new com.google.gson.GsonBuilder()
            .setPrettyPrinting()
            .create();

        System.out.println(
            "[NORMAL PROMPT]"
        );

        System.out.println(
            gson.toJson(normal)
        );

        System.out.println(
            "\n[OVERSIZED PROMPT]"
        );

        System.out.println(
            gson.toJson(oversized)
        );

        if (!normal.safe() || oversized.safe()) {

            throw new IllegalStateException(
                "Context protection test failed."
            );
        }

        System.out.println(
            "\n[STATUS] Context guard tests passed."
        );
    }
}
