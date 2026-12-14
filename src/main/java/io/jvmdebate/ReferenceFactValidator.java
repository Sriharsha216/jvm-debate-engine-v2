package io.jvmdebate;

import java.util.*;
import java.util.regex.Pattern;
import java.nio.file.*;
import com.google.gson.*;

public final class ReferenceFactValidator {

    public record ValidationResult(
        String status,
        List<String> detectedErrors,
        List<String> referenceFacts
    ) {}

    private static boolean matches(
            String text, String regex) {

        return Pattern.compile(
            regex,
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
        ).matcher(text).find();
    }

    public static ValidationResult validate(
            String question, String answer) {

        List<String> errors = new ArrayList<>();
        List<String> facts = new ArrayList<>();

        String q = question.toLowerCase(Locale.ROOT);

        if (q.contains("jvm") && q.contains("jdk")) {

            facts.add("JVM executes Java bytecode.");

            facts.add(
                "JDK contains development tools "
                + "and a Java runtime."
            );

            facts.add(
                "A full JDK is not required "
                + "to execute Java applications."
            );

            if (matches(answer,
                    "jdk is a prerequisite for using the jvm"
                    + "|jdk is required to run the jvm")) {

                errors.add(
                    "Incorrect claim that JVM requires JDK."
                );
            }

        } else if (q.contains("process")
                && q.contains("thread")) {

            facts.add(
                "Processes generally have separate "
                + "address spaces."
            );

            facts.add(
                "Threads within a process share "
                + "its memory and resources."
            );

            facts.add(
                "Thread.join() waits for termination."
            );

            facts.add(
                "Process.destroy() and destroyForcibly() "
                + "request process termination."
            );

            if (matches(answer,
                    "terminated using the `?join"
                    + "|join\\(\\) terminates")) {

                errors.add(
                    "Thread.join() does not terminate threads."
                );
            }

            if (matches(answer,
                    "terminated using the `?kill"
                    + "|process\\.kill\\(")) {

                errors.add(
                    "Java Process has no kill() method."
                );
            }

            if (matches(answer,
                    "thread is a separate instance of the jvm")) {

                errors.add(
                    "A thread is not a separate JVM instance."
                );
            }

        } else if (q.contains("garbage collection")) {

            facts.add(
                "Mainstream JVM garbage collectors "
                + "use object reachability."
            );

            facts.add(
                "Unreachable objects become eligible "
                + "for garbage collection."
            );

            facts.add(
                "Garbage collection does not guarantee "
                + "prevention of memory leaks."
            );

            if (matches(answer,
                    "reference count is decremented"
                    + "|reference count reaches zero")) {

                errors.add(
                    "Incorrect reference-counting "
                    + "description of JVM garbage collection."
                );
            }

            if (matches(answer,
                    "not been referenced for a specified amount of time")) {

                errors.add(
                    "GC eligibility is not based on "
                    + "elapsed unreferenced time."
                );
            }

            if (matches(answer,
                    "garbage collector runs at a fixed interval")) {

                errors.add(
                    "Garbage collection does not generally "
                    + "run at fixed intervals."
                );
            }

        } else {

            return new ValidationResult(
                "NO_REFERENCE_AVAILABLE",
                errors,
                facts
            );
        }

        return new ValidationResult(
            errors.isEmpty()
                ? "NO_KNOWN_ERROR_DETECTED"
                : "FACTUAL_ERROR_DETECTED",
            errors,
            facts
        );
    }

    public static void main(String[] args)
            throws Exception {

        JsonArray results = JsonParser.parseString(
            Files.readString(
                Path.of("live-benchmark-results.json")
            )
        ).getAsJsonArray();

        Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .create();

        for (JsonElement element : results) {

            JsonObject row = element.getAsJsonObject();

            if (!row.has("finalAnswer")
                    || row.get("finalAnswer").isJsonNull()) {

                continue;
            }

            String question =
                row.get("question").getAsString();

            String answer =
                row.get("finalAnswer").getAsString();

            var validation = validate(question, answer);

            row.add(
                "factualValidation",
                gson.toJsonTree(validation)
            );

            System.out.println(
                row.get("strategy").getAsString()
                + " | " + validation.status()
                + " | Errors: "
                + validation.detectedErrors().size()
            );
        }

        Files.writeString(
            Path.of("quality-benchmark-results.json"),
            gson.toJson(results)
        );

        System.out.println(
            "\n[STATUS] Factual validation completed."
        );

        System.out.println(
            "Saved: quality-benchmark-results.json"
        );
    }
}
