package io.jvmdebate;

import com.google.gson.*;
import java.util.Locale;

public class LiveAgreementEvaluator {

    public enum Verdict {
        AGREE,
        MINOR,
        MAJOR,
        UNKNOWN
    }

    public record Evaluation(
        Verdict verdict,
        String correctedAnswer,
        boolean valid,
        String feedback
    ) {
        public Evaluation(
            Verdict verdict,
            String correctedAnswer,
            boolean valid
        ) {
            this(verdict, correctedAnswer, valid, "");
        }
    }

    private static Evaluation invalid() {
        return new Evaluation(
            Verdict.UNKNOWN,
            "",
            false,
            "Reviewer did not return a valid structured response."
        );
    }

    private static boolean isString(
            JsonObject json, String key) {

        return json.has(key)
            && json.get(key).isJsonPrimitive()
            && json.getAsJsonPrimitive(key).isString();
    }

    public static Evaluation evaluate(String response) {

        if (response == null || response.isBlank()) {
            return invalid();
        }

        try {

            JsonObject json = JsonParser
                .parseString(response.trim())
                .getAsJsonObject();

            if (!isString(json, "verdict")
                    || !isString(json, "correctedAnswer")) {
                return invalid();
            }

            Verdict verdict = Verdict.valueOf(
                json.get("verdict")
                    .getAsString()
                    .trim()
                    .toUpperCase(Locale.ROOT)
            );

            String answer = json
                .get("correctedAnswer")
                .getAsString()
                .trim();

            String feedback = isString(json, "feedback")
                ? json.get("feedback").getAsString().trim()
                : "";

            if (verdict == Verdict.UNKNOWN
                    || answer.isBlank()) {
                return invalid();
            }

            if (feedback.isBlank()) {
                feedback =
                    "Reviewer supplied no explicit feedback.";
            }

            return new Evaluation(
                verdict, answer, true, feedback
            );

        } catch (RuntimeException e) {
            return invalid();
        }
    }

    public static String buildReviewPrompt(
            String question,
            String proposedAnswer) {

        return """
            You are a critical answer reviewer.

            Check the proposed answer for factual errors,
            missing essential information and relevance.

            Return a JSON object containing three fields:

            verdict: Select the appropriate allowed verdict.
            feedback: Explain your actual evaluation.
            correctedAnswer: Provide the best supported answer.

            Evaluate before selecting the verdict.
            Do not assume the proposed answer is wrong.
            Do not assume the proposed answer is correct.
            Do not invent facts or disagreements.
            Acknowledge uncertainty when necessary.

            Allowed verdicts:
            AGREE: No material correction needed.
            MINOR: Small correction or omission.
            MAJOR: Significant error or omission.

            Rules:
            Feedback must identify a specific issue
            or explain why no correction is needed.

            If MINOR or MAJOR, correct the identified
            issue in correctedAnswer.

            If AGREE, preserve the original meaning.

            Do not invent errors just to change the answer.
            Keep feedback under 25 words.
            Keep correctedAnswer under 75 words.
            Return JSON only.

            Question:
            """ + question + """

            Proposed answer:
            """ + proposedAnswer;
    }

    public static void main(String[] args)
            throws Exception {

        LlamaClient llama = new LlamaClient();

        String prompt = buildReviewPrompt(
            "What is a JVM?",
            "JVM is a Java compiler that converts source code into bytecode."
        );

        String response =
            llama.generateStructured(prompt);

        Evaluation result = evaluate(response);

        System.out.println("\n[RAW JSON]");
        System.out.println(response);

        System.out.println("\n[VERDICT]");
        System.out.println(result.verdict());

        System.out.println("\n[REVIEW FEEDBACK]");
        System.out.println(result.feedback());

        System.out.println("\n[CORRECTED ANSWER]");
        System.out.println(result.correctedAnswer());

        System.out.println("\n[VALID]");
        System.out.println(result.valid());

        if (!result.valid()) {
            throw new IllegalStateException(
                "Structured evaluation failed."
            );
        }

        System.out.println(
            "\n[STATUS] Live evaluation successful."
        );
    }
}

