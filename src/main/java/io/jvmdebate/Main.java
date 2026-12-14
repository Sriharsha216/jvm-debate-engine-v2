package io.jvmdebate;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;

public class Main {

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("       JVM-AWARE AI DEBATE ENGINE");
        System.out.println("========================================");

        System.out.println("[ENGINE] Initializing system...");

        System.out.println("[JAVA] Version: "
                + System.getProperty("java.version"));

        System.out.println("[JVM] Runtime: "
                + System.getProperty("java.vm.name"));

        System.out.println("[CPU] Available processors: "
                + Runtime.getRuntime().availableProcessors());

        MemoryMXBean memoryBean =
                ManagementFactory.getMemoryMXBean();

        long usedMemory =
                memoryBean.getHeapMemoryUsage().getUsed();

        long maxMemory =
                memoryBean.getHeapMemoryUsage().getMax();

        System.out.printf("[HEAP] Used memory: %.2f MB%n",
                usedMemory / 1048576.0);

        System.out.printf("[HEAP] Maximum memory: %.2f MB%n",
                maxMemory / 1048576.0);

        System.out.println("[STATUS] Core engine initialized successfully.");
    }
}