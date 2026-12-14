package io.jvmdebate;

import java.util.Scanner;
import java.lang.management.ManagementFactory;

public class MockDebateEngine {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.println("JVM DEBATE ENGINE");
        System.out.println("MODE: SIMULATION");

        System.out.print("\nEnter question: ");
        String question = scanner.nextLine();

        long start = System.nanoTime();

        System.out.println("\n[QUESTION] " + question);

        System.out.println("\n[ROUND 1 - SIMULATED GENERATOR]");
        System.out.println(
            "Virtual threads improve scalability for blocking I/O."
        );

        System.out.println("\n[ROUND 2 - SIMULATED REVIEWER]");
        System.out.println(
            "Virtual threads do not necessarily improve CPU-bound tasks."
        );

        System.out.println("\n[ROUND 3 - SIMULATED REVISION]");
        System.out.println(
            "Virtual threads improve concurrency for many blocking tasks, "
            + "but do not automatically improve CPU-bound performance."
        );

        long heap = ManagementFactory.getMemoryMXBean()
                .getHeapMemoryUsage().getUsed();

        double latency =
                (System.nanoTime() - start) / 1_000_000.0;

        System.out.println("\n========== SESSION METRICS ==========");

        System.out.println("[MODE] SIMULATION");
        System.out.println("[ROUNDS] 3");
        System.out.println("[REAL API CALLS] 0");

        System.out.printf(
            "[HEAP MEMORY] %.2f MB%n",
            heap / (1024.0 * 1024.0)
        );

        System.out.printf(
            "[LOCAL LATENCY] %.2f ms%n", latency
        );

        System.out.println("[STATUS] Simulation completed.");
    }
}