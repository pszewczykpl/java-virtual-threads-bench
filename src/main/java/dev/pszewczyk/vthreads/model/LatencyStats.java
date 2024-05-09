package dev.pszewczyk.vthreads.model;

public record LatencyStats(
    int count,
    double minMs,
    double meanMs,
    double p50Ms,
    double p95Ms,
    double p99Ms,
    double maxMs
) {
}
