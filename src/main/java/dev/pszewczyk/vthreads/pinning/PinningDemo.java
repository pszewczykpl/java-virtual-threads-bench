package dev.pszewczyk.vthreads.pinning;

import dev.pszewczyk.vthreads.model.BenchmarkResult;
import dev.pszewczyk.vthreads.model.PinningComparisonResult;
import dev.pszewczyk.vthreads.runner.BenchmarkRunner;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Demonstrates Java 21 virtual-thread carrier pinning when blocking inside a
 * synchronized monitor versus unmounting cleanly inside a ReentrantLock.
 *
 * Each virtual thread uses its own distinct lock instance so there is zero
 * logical lock contention; any serialization observed under synchronized is
 * caused purely by carrier-thread pinning.
 */
public final class PinningDemo {
    private final BenchmarkRunner runner;

    public PinningDemo(BenchmarkRunner runner) {
        this.runner = runner;
    }

    public PinningComparisonResult run(int tasks, int delayMs) {
        BenchmarkResult syncResult = runner.executeWithExecutor(
            "Virtual Threads + synchronized (pinned)",
            "pinning",
            tasks,
            Executors.newVirtualThreadPerTaskExecutor(),
            taskId -> {
                Object perTaskMonitor = new Object();
                synchronized (perTaskMonitor) {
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
                ReentrantLock perTaskLock = new ReentrantLock();
                perTaskLock.lock();
                try {
                    sleepQuietly(delayMs);
                } finally {
                    perTaskLock.unlock();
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
