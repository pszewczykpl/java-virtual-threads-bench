package dev.pszewczyk.vthreads.model;

public record PinningComparisonResult(
    BenchmarkResult synchronizedResult,
    BenchmarkResult reentrantLockResult,
    double speedupRatio
) {
}
