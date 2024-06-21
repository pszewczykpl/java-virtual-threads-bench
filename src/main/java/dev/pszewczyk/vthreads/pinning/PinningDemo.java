package dev.pszewczyk.vthreads.pinning;

import dev.pszewczyk.vthreads.model.BenchmarkResult;
import dev.pszewczyk.vthreads.model.PinningComparisonResult;
import dev.pszewczyk.vthreads.runner.BenchmarkRunner;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.ReentrantLock;

public final class PinningDemo {
    private final BenchmarkRunner runner;

    public PinningDemo(BenchmarkRunner runner) {
        this.runner = runner;
    }

    public PinningComparisonResult run(int tasks, int delayMs) {
        Object sharedMonitor = new Object();
        ReentrantLock sharedLock = new ReentrantLock();

        BenchmarkResult syncResult = runner.executeWithExecutor(
            "Virtual Threads + synchronized (pinned)",
            "pinning",
            tasks,
            Executors.newVirtualThreadPerTaskExecutor(),
            taskId -> {
                synchronized (sharedMonitor) {
                    sleepQuietly(delayMs);
                }
            }
        );

        BenchmarkResult lockResult = runner.executeWithExecutor(
            "Virtual Threads + ReentrantLock (unmounted)",
            "pinning",
            tasks,
            Executors.newVirtualThreadPerTaskExecutor(),
            taskId -> {
                sharedLock.lock();
                try {
                    sleepQuietly(delayMs);
                } finally {
                    sharedLock.unlock();
                }
            }
        );

        double speedup = lockResult.totalWallMs() > 0.0
            ? syncResult.totalWallMs() / lockResult.totalWallMs()
            : 1.0;

        return new PinningComparisonResult(syncResult, lockResult, speedup);
    }

    private static void sleepQuietly(int delayMs) {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted during pinning demo", e);
        }
    }
}
