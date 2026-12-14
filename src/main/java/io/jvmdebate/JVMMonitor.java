package io.jvmdebate;

import java.lang.management.*;
import com.sun.management.OperatingSystemMXBean;

public class JVMMonitor {

    private static final MemoryMXBean memory =
            ManagementFactory.getMemoryMXBean();

    private static final ThreadMXBean threads =
            ManagementFactory.getThreadMXBean();

    private static final RuntimeMXBean runtime =
            ManagementFactory.getRuntimeMXBean();

    private static final OperatingSystemMXBean os =
            ManagementFactory.getPlatformMXBean(
                OperatingSystemMXBean.class
            );

    public static double getHeapUsedMB() {
        return memory.getHeapMemoryUsage().getUsed()
                / (1024.0 * 1024.0);
    }

    public static double getMaxHeapMB() {
        return memory.getHeapMemoryUsage().getMax()
                / (1024.0 * 1024.0);
    }

    public static double getHeapUsagePercent() {
        double max = getMaxHeapMB();

        return max > 0
                ? getHeapUsedMB() / max * 100
                : -1;
    }

    public static double getCpuUsage() {
        double load = os.getProcessCpuLoad();
        return load < 0 ? -1 : load * 100;
    }

    public static int getThreadCount() {
        return threads.getThreadCount();
    }

    public static long getGCCount() {

        long total = 0;

        for (GarbageCollectorMXBean gc :
                ManagementFactory.getGarbageCollectorMXBeans()) {

            if (gc.getCollectionCount() >= 0) {
                total += gc.getCollectionCount();
            }
        }

        return total;
    }

    public static long getGCTime() {

        long total = 0;

        for (GarbageCollectorMXBean gc :
                ManagementFactory.getGarbageCollectorMXBeans()) {

            if (gc.getCollectionTime() >= 0) {
                total += gc.getCollectionTime();
            }
        }

        return total;
    }

    public static void printMetrics() {

        System.out.println("\n========== JVM TELEMETRY ==========");

        double cpu = getCpuUsage();

        if (cpu >= 0) {
            System.out.printf("[CPU USAGE] %.2f%%%n", cpu);
        } else {
            System.out.println("[CPU USAGE] Unavailable");
        }

        System.out.printf(
            "[HEAP USED] %.2f MB%n", getHeapUsedMB()
        );

        System.out.printf(
            "[MAX HEAP] %.2f MB%n", getMaxHeapMB()
        );

        System.out.printf(
            "[HEAP USAGE] %.2f%%%n", getHeapUsagePercent()
        );

        System.out.println(
            "[PLATFORM THREADS] " + getThreadCount()
        );

        System.out.println(
            "[GC COUNT] " + getGCCount()
        );

        System.out.println(
            "[GC TIME] " + getGCTime() + " ms"
        );

        System.out.println(
            "[JVM UPTIME] " + runtime.getUptime() + " ms"
        );

        System.out.println("===================================");
    }

    public static void main(String[] args)
            throws InterruptedException {

        System.out.println("JVM MONITOR STARTED");

        for (int i = 1; i <= 5; i++) {

            System.out.println("\n[SAMPLE " + i + "]");

            printMetrics();

            Thread.sleep(2000);
        }

        System.out.println("\n[STATUS] Monitoring completed.");
    }
}