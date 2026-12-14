package io.jvmdebate;

import java.util.List;

public class BenchmarkDataset {

    public record TestQuestion(
        String id,
        String category,
        String question,
        String generatorAnswer,
        String reviewerAnswer,
        String referenceAnswer
    ) {}

    public static List<TestQuestion> getQuestions() {

        return List.of(

            new TestQuestion(
                "Q01",
                "Java",
                "Do virtual threads always improve performance?",
                "Virtual threads improve concurrency.",
                "Virtual threads improve scalability for blocking I/O but do not accelerate CPU-bound tasks.",
                "Virtual threads improve scalability for blocking I/O but do not accelerate CPU-bound tasks."
            ),

            new TestQuestion(
                "Q02",
                "Data Structures",
                "What is binary search time complexity?",
                "Binary search has O(n) time complexity.",
                "Binary search has O(log n) time complexity on a sorted array.",
                "Binary search has O(log n) worst-case time complexity on a sorted array."
            ),

            new TestQuestion(
                "Q03",
                "Operating Systems",
                "What causes deadlock?",
                "Deadlock occurs when processes wait for resources.",
                "Deadlock can occur when mutual exclusion, hold and wait, no preemption and circular wait coexist.",
                "Deadlock can occur when mutual exclusion, hold and wait, no preemption and circular wait coexist."
            ),

            new TestQuestion(
                "Q04",
                "Database",
                "What is a primary key?",
                "A primary key identifies database records.",
                "A primary key uniquely identifies each row and cannot contain null values.",
                "A primary key uniquely identifies each row and cannot contain null values."
            ),

            new TestQuestion(
                "Q05",
                "Networking",
                "What is the difference between TCP and UDP?",
                "TCP and UDP are transport protocols.",
                "TCP provides reliable ordered delivery while UDP does not guarantee delivery or ordering.",
                "TCP provides reliable ordered delivery while UDP does not guarantee delivery or ordering."
            ),

            new TestQuestion(
                "Q06",
                "JVM",
                "Does garbage collection prevent all memory leaks?",
                "Garbage collection prevents all memory leaks.",
                "Garbage collection does not prevent memory leaks caused by retained reachable objects.",
                "Garbage collection does not prevent memory leaks caused by retained reachable objects."
            )
        );
    }

    public static TestQuestion findQuestion(String question) {

        if (question == null) {
            return null;
        }

        for (TestQuestion item : getQuestions()) {

            if (item.question().trim()
                    .equalsIgnoreCase(question.trim())) {

                return item;
            }
        }

        return null;
    }

    public static void main(String[] args) {

        List<TestQuestion> questions =
            getQuestions();

        System.out.println(
            "================================"
        );

        System.out.println(
            " MULTI-QUESTION BENCHMARK DATASET"
        );

        System.out.println(
            "================================"
        );

        for (TestQuestion question : questions) {

            System.out.println(
                question.id()
                + " | "
                + question.category()
                + " | "
                + question.question()
            );
        }

        System.out.println(
            "\nTotal questions: " + questions.size()
        );

        System.out.println(
            "Dataset type: SCRIPTED TEST FIXTURES"
        );
    }
}