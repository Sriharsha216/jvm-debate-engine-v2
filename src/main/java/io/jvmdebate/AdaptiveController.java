package io.jvmdebate;

public class AdaptiveController {

    public enum Decision {
        CONTINUE,
        OPTIMIZE,
        STOP
    }

    private static final int MAX_ROUNDS = 5;

    public Decision decide(
            double disagreement,
            int currentRound,
            double cpu,
            double heap) {

        if (!Double.isFinite(disagreement)
                || disagreement < 0
                || disagreement > 1) {
            throw new IllegalArgumentException(
                "Disagreement must be between 0 and 1."
            );
        }

        if (currentRound >= MAX_ROUNDS) {
            return Decision.STOP;
        }

        if (heap >= 90) {
            return Decision.STOP;
        }

        if (disagreement <= 0.15) {
            return Decision.STOP;
        }

        if (cpu < 0 || heap < 0
                || cpu >= 75 || heap >= 70) {
            return Decision.OPTIMIZE;
        }

        return Decision.CONTINUE;
    }

    public Decision evaluate(
            double disagreement,
            int currentRound) {

        double cpu = JVMMonitor.getCpuUsage();
        double heap = JVMMonitor.getHeapUsagePercent();

        Decision decision = decide(
            disagreement,
            currentRound,
            cpu,
            heap
        );

        System.out.println(
            "\n========== ADAPTIVE CONTROLLER =========="
        );

        System.out.printf("[CPU] %.2f%%%n", cpu);
        System.out.printf("[HEAP] %.2f%%%n", heap);

        System.out.printf(
            "[DISAGREEMENT] %.2f%%%n",
            disagreement * 100
        );

        System.out.println("[ROUND] " + currentRound);
        System.out.println("[DECISION] " + decision);

        return decision;
    }

    public static void main(String[] args) {

        AdaptiveController controller =
                new AdaptiveController();

        System.out.println("ADAPTIVE CONTROLLER TEST");

        System.out.println("\n[TEST 1] High disagreement");
        controller.evaluate(0.85, 1);

        System.out.println("\n[TEST 2] Moderate disagreement");
        controller.evaluate(0.45, 2);

        System.out.println("\n[TEST 3] Low disagreement");
        controller.evaluate(0.10, 3);

        System.out.println("\n[TEST 4] Maximum rounds");
        controller.evaluate(0.90, 5);

        System.out.println("\n[TEST 5] Simulated CPU pressure");
        System.out.println(
            controller.decide(0.85, 1, 85, 40)
        );

        System.out.println("\n[TEST 6] Simulated heap pressure");
        System.out.println(
            controller.decide(0.85, 1, 30, 95)
        );

        System.out.println("\n[STATUS] Tests completed.");
    }
}