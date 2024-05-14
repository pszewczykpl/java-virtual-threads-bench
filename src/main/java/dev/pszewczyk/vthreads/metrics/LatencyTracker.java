package dev.pszewczyk.vthreads.metrics;

import dev.pszewczyk.vthreads.model.LatencyStats;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class LatencyTracker {
    private static final double NANOS_PER_MS = 1_000_000.0;

    private LatencyTracker() {
    }

    public static LatencyStats summarizeNanos(List<Long> durationsNanos) {
        if (durationsNanos == null || durationsNanos.isEmpty()) {
            throw new IllegalArgumentException("durationsNanos must not be empty");
        }

        List<Long> sorted = new ArrayList<>(durationsNanos);
        Collections.sort(sorted);

        long sum = 0L;
        for (long d : sorted) {
            sum += d;
        }

        int n = sorted.size();
        double minMs = sorted.getFirst() / NANOS_PER_MS;
        double maxMs = sorted.getLast() / NANOS_PER_MS;
        double meanMs = (sum / (double) n) / NANOS_PER_MS;
        double p50Ms = percentile(sorted, 0.50) / NANOS_PER_MS;
        double p95Ms = percentile(sorted, 0.95) / NANOS_PER_MS;
        double p99Ms = percentile(sorted, 0.99) / NANOS_PER_MS;

        return new LatencyStats(n, minMs, meanMs, p50Ms, p95Ms, p99Ms, maxMs);
    }

    public static double throughputOpsPerSec(int tasks, long wallNanos) {
        if (wallNanos <= 0L) {
            return 0.0;
        }
        return tasks / (wallNanos / 1_000_000_000.0);
    }

    private static long percentile(List<Long> sorted, double quantile) {
        int index = (int) Math.ceil(quantile * sorted.size()) - 1;
        int clamped = Math.max(0, Math.min(index, sorted.size() - 1));
        return sorted.get(clamped);
    }
}
