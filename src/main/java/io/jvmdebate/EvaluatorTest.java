package io.jvmdebate;

public class EvaluatorTest {

    private record TestCase(
        String name,
        String generator,
        String reviewer,
        boolean expectedContradiction
    ) {}

    public static void main(String[] args) {

        TestCase[] tests = {

            new TestCase(
                "Identical Answers",
                "Java supports virtual threads",
                "Java supports virtual threads",
                false
            ),

            new TestCase(
                "Similar Answers",
                "Java supports virtual threads",
                "Java supports lightweight virtual threads",
                false
            ),

            new TestCase(
                "Direct Contradiction",
                "Java supports virtual threads",
                "Java does not support virtual threads",
                true
            ),

            new TestCase(
                "Unrelated Answers",
                "Java supports virtual threads",
                "Python is used for data analysis",
                false
            ),

            new TestCase(
                "Paraphrased Answers",
                "Java supports concurrent execution",
                "Multiple tasks can run concurrently in Java",
                false
            ),

            new TestCase(
                "Implicit Contradiction",
                "Java is statically typed",
                "Java is dynamically typed",
                true
            ),

            new TestCase(
                "Negation False Positive",
                "Java supports virtual threads",
                "Java supports virtual threads without manual scheduling",
                false
            )
        };

        int passed = 0;

        System.out.println(
            "========================================"
        );

        System.out.println(" EVALUATOR TEST SUITE");

        System.out.println(
            "========================================"
        );

        for (TestCase test : tests) {

            var result = ContradictionDetector.evaluate(
                test.generator(),
                test.reviewer()
            );

            boolean success =
                result.possibleContradiction()
                == test.expectedContradiction();

            if (success) {
                passed++;
            }

            System.out.println(
                "\nTEST: " + test.name()
            );

            System.out.println(
                "Generator: " + test.generator()
            );

            System.out.println(
                "Reviewer: " + test.reviewer()
            );

            System.out.printf(
                "Similarity: %.2f%%%n",
                result.similarity() * 100
            );

            System.out.printf(
                "Disagreement: %.2f%%%n",
                result.adjustedDisagreement() * 100
            );

            System.out.println(
                "Expected contradiction: "
                + test.expectedContradiction()
            );

            System.out.println(
                "Detected contradiction: "
                + result.possibleContradiction()
            );

            System.out.println(
                "Result: " + (success ? "PASS" : "FAIL")
            );
        }

        System.out.println(
            "\n========================================"
        );

        System.out.println(
            "Passed: " + passed + "/" + tests.length
        );

        System.out.printf(
            "Test pass rate: %.2f%%%n",
            passed * 100.0 / tests.length
        );

        System.out.println(
            "========================================"
        );
    }
}