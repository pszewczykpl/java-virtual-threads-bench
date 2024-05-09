package dev.pszewczyk.vthreads.model;

public record BenchmarkConfig(
    int tasks,
    int delayMs,
    int platformPoolSize,
    int warmupTasks,
    String mode
) {
    public BenchmarkConfig {
        if (tasks < 1) {
            throw new IllegalArgumentException("tasks must be >= 1");
        }
        if (delayMs < 1) {
            throw new IllegalArgumentException("delayMs must be >= 1");
        }
        if (platformPoolSize < 1) {
            throw new IllegalArgumentException("platformPoolSize must be >= 1");
        }
        if (warmupTasks < 0) {
            throw new IllegalArgumentException("warmupTasks must be >= 0");
        }
    }
}
