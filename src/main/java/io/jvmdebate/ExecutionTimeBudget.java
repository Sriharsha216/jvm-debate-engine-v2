package io.jvmdebate;

import java.time.Duration;

public final class ExecutionTimeBudget {

    private final long budgetNanos;
    private final long startNanos;

    public ExecutionTimeBudget(long budgetMs) {

        if (budgetMs <= 0) {

            throw new IllegalArgumentException(
                "Time budget must be positive."
            );
        }

        this.budgetNanos =
            Duration.ofMillis(budgetMs).toNanos();

        this.startNanos = System.nanoTime();
    }

    public long elapsedMs() {

        return (System.nanoTime() - startNanos)
            / 1_000_000;
    }

    public long remainingMs() {

        long remaining = budgetNanos
            - (System.nanoTime() - startNanos);

        return Math.max(0, remaining / 1_000_000);
    }

    public boolean isExpired() {

        return System.nanoTime() - startNanos
            >= budgetNanos;
    }

    public boolean canContinue(long estimatedCallMs) {

        if (estimatedCallMs <= 0) {

            throw new IllegalArgumentException(
                "Estimated call time must be positive."
            );
        }

        return !isExpired()
            && remainingMs() >= estimatedCallMs;
    }

    public record Summary(
        long allocatedTimeMs,
        long elapsedTimeMs,
        long remainingTimeMs,
        long exceededTimeMs,
        double timeUtilizationPercent,
        boolean deadlineReached
    ) {}

    public Summary snapshot() {

        long elapsedNanos =
            System.nanoTime() - startNanos;

        long allocated = budgetNanos / 1_000_000;

        long elapsed = elapsedNanos / 1_000_000;

        long remaining = Math.max(
            0,
            (budgetNanos - elapsedNanos) / 1_000_000
        );

        long exceeded = Math.max(
            0,
            (elapsedNanos - budgetNanos) / 1_000_000
        );

        double utilization =
            elapsedNanos * 100.0 / budgetNanos;

        return new Summary(
            allocated,
            elapsed,
            remaining,
            exceeded,
            utilization,
            elapsedNanos >= budgetNanos
        );
    }

    public static void main(String[] args)
            throws Exception {

        ExecutionTimeBudget budget =
            new ExecutionTimeBudget(3000);

        System.out.println(
            "Time Budget: 3000 ms"
        );

        System.out.println(
            "Can execute 1000 ms task: "
            + budget.canContinue(1000)
        );

        Thread.sleep(1500);

        System.out.println(
            "Elapsed: " + budget.elapsedMs() + " ms"
        );

        System.out.println(
            "Remaining: " + budget.remainingMs() + " ms"
        );

        System.out.println(
            "Can execute 2000 ms task: "
            + budget.canContinue(2000)
        );

        Thread.sleep(1700);

        System.out.println(
            "Budget Expired: " + budget.isExpired()
        );
    }
}
