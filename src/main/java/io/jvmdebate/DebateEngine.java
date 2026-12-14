package io.jvmdebate;

import java.util.Scanner;

public class DebateEngine {

    private final GeminiClient generator;
    private final OpenRouterClient verifier;

    public DebateEngine() {
        generator = new GeminiClient();
        verifier = new OpenRouterClient();
    }

    public String debate(String question) throws Exception {

        long start = System.nanoTime();

        System.out.println("\n========================================");
        System.out.println("        AI-TO-AI DEBATE SESSION");
        System.out.println("========================================");

        System.out.println("\n[QUESTION] " + question);

        // Stage 1: Initial answer
        System.out.println("\n[ROUND 1] GEMINI - Generating answer...");

        String initialAnswer = generator.generate(
            "Answer the following question accurately and concisely. "
            + "Explain your reasoning and acknowledge uncertainty.\n"
            + question
        );

        System.out.println("\n[GEMINI]");
        System.out.println(initialAnswer);

        // Stage 2: Independent critique
        System.out.println("\n[ROUND 2] NVIDIA - Reviewing answer...");

        String critique = verifier.generate(
            "Act as an independent critical reviewer.\n"
            + "Identify factual errors, logical mistakes, "
            + "missing details and unsupported claims.\n"
            + "Do not agree blindly with the proposed answer.\n"
            + "Question:\n" + question
            + "\nProposed answer:\n" + initialAnswer
        );

        System.out.println("\n[NVIDIA]");
        System.out.println(critique);

        // Stage 3: Answer revision
        System.out.println("\n[ROUND 3] GEMINI - Revising answer...");

        String revisedAnswer = generator.generate(
            "Revise your answer using the reviewer feedback.\n"
            + "Accept valid corrections and reject incorrect criticism.\n"
            + "Do not introduce unsupported facts.\n"
            + "Question:\n" + question
            + "\nOriginal answer:\n" + initialAnswer
            + "\nReviewer feedback:\n" + critique
        );

        System.out.println("\n[GEMINI - REVISED]");
        System.out.println(revisedAnswer);

        // Stage 4: Final review
        System.out.println("\n[ROUND 4] NVIDIA - Final review...");

        String finalReview = verifier.generate(
            "Review the revised answer for factual and logical errors.\n"
            + "Clearly state any remaining uncertainty.\n"
            + "Do not claim external verification unless evidence exists.\n"
            + "Question:\n" + question
            + "\nRevised answer:\n" + revisedAnswer
        );

        System.out.println("\n[NVIDIA - FINAL REVIEW]");
        System.out.println(finalReview);

        double elapsed =
            (System.nanoTime() - start) / 1_000_000.0;

        System.out.println("\n========================================");
        System.out.println("             SESSION SUMMARY");
        System.out.println("========================================");

        System.out.println("[MODELS] Gemini + NVIDIA");
        System.out.println("[API CALLS] 4");
        System.out.println("[ROUNDS] 4");

        System.out.printf(
            "[TOTAL LATENCY] %.2f ms%n", elapsed
        );

        System.out.println(
            "[STATUS] Debate completed. Accuracy not independently verified."
        );

        return revisedAnswer;
    }

    public static void main(String[] args) throws Exception {

        Scanner scanner = new Scanner(System.in);

        System.out.println("JVM-AWARE AI DEBATE ENGINE");
        System.out.print("\nEnter your question: ");

        String question = scanner.nextLine();

        if (question.isBlank()) {
            System.out.println("Question cannot be empty.");
            return;
        }

        DebateEngine engine = new DebateEngine();

        String result = engine.debate(question);

        System.out.println("\n========================================");
        System.out.println("          FINAL REVISED ANSWER");
        System.out.println("========================================");
        System.out.println(result);
    }
}