package dev.pszewczyk.vthreads.model;

public record BenchmarkResult(
    String label,
    String mode,
    int tasks,
    double totalWallMs,
    double throughputOpsPerSec,
    LatencyStats latency
) {
}
