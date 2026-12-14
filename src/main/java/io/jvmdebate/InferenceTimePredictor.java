package io.jvmdebate;

public final class InferenceTimePredictor {

    private static final double ALPHA = 0.4;

    private static final double SAFETY_FACTOR = 1.25;

    private static final long DEFAULT_ESTIMATE_MS =
        15_000;

    private double estimatedLatencyMs =
        DEFAULT_ESTIMATE_MS;

    private int samples = 0;

    public synchronized void record(double latencyMs) {

        if (!Double.isFinite(latencyMs)
                || latencyMs <= 0) {

            return;
        }

        if (samples == 0) {

            estimatedLatencyMs = latencyMs;

        } else {

            estimatedLatencyMs =
                ALPHA * latencyMs
                + (1 - ALPHA) * estimatedLatencyMs;
        }

        samples++;
    }

    public synchronized long predictNextCallMs() {

        return (long) Math.ceil(
            estimatedLatencyMs * SAFETY_FACTOR
        );
    }

    public synchronized boolean canExecute(
            long remainingTimeMs) {

        return remainingTimeMs >= predictNextCallMs();
    }

    public record Summary(
        int samples,
        double estimatedLatencyMs,
        long predictedNextCallMs,
        double safetyFactor
    ) {}

    public synchronized Summary snapshot() {

        return new Summary(
            samples,
            estimatedLatencyMs,
            predictNextCallMs(),
            SAFETY_FACTOR
        );
    }

    public static void main(String[] args) {

        InferenceTimePredictor predictor =
            new InferenceTimePredictor();

        double[] measurements = {
            12000,
            18000,
            15000,
            14000,
            16000
        };

        for (double latency : measurements) {

            predictor.record(latency);

            System.out.println(
                "Observed: " + latency
                + " ms | Predicted: "
                + predictor.predictNextCallMs()
                + " ms"
            );
        }

        System.out.println(
            "\n[PREDICTION SUMMARY]"
        );

        System.out.println(
            new com.google.gson.GsonBuilder()
                .setPrettyPrinting()
                .create()
                .toJson(predictor.snapshot())
        );

        System.out.println(
            "\nCan execute with 5000 ms remaining: "
            + predictor.canExecute(5000)
        );

        System.out.println(
            "Can execute with 30000 ms remaining: "
            + predictor.canExecute(30000)
        );

        System.out.println(
            "\n[STATUS] Prediction test completed."
        );
    }
}
