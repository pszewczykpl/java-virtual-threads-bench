package dev.pszewczyk.vthreads.runner;

import dev.pszewczyk.vthreads.metrics.LatencyTracker;
import dev.pszewczyk.vthreads.model.BenchmarkConfig;
import dev.pszewczyk.vthreads.model.BenchmarkResult;
import dev.pszewczyk.vthreads.model.LatencyStats;
import dev.pszewczyk.vthreads.workload.BlockingIoWorkload;
import dev.pszewczyk.vthreads.workload.LocalSocketWorkload;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntConsumer;

public final class BenchmarkRunner {

    public List<BenchmarkResult> runIoComparison(BenchmarkConfig config) {
        BlockingIoWorkload workload = new BlockingIoWorkload(config.delayMs());
        IntConsumer task = workload::executeTask;

        if (config.warmupTasks() > 0) {
            executeWithExecutor("warmup", config.mode(), config.warmupTasks(),
                Executors.newVirtualThreadPerTaskExecutor(), task);
        }

        BenchmarkResult platform = executeWithExecutor(
            "Platform Threads (pool=" + config.platformPoolSize() + ")",
            "io",
            config.tasks(),
            Executors.newFixedThreadPool(config.platformPoolSize()),
            task
        );

        BenchmarkResult virtual = executeWithExecutor(
            "Virtual Threads (JEP 444)",
            "io",
            config.tasks(),
            Executors.newVirtualThreadPerTaskExecutor(),
            task
        );

        return List.of(platform, virtual);
    }

    public List<BenchmarkResult> runSocketComparison(BenchmarkConfig config) throws IOException {
        try (LocalSocketWorkload workload = new LocalSocketWorkload(config.delayMs())) {
            IntConsumer task = workload::sendRequest;

            if (config.warmupTasks() > 0) {
                executeWithExecutor("warmup", "socket", config.warmupTasks(),
                    Executors.newVirtualThreadPerTaskExecutor(), task);
            }

            BenchmarkResult platform = executeWithExecutor(
                "Platform Threads (pool=" + config.platformPoolSize() + ")",
                "socket",
                config.tasks(),
                Executors.newFixedThreadPool(config.platformPoolSize()),
                task
            );

            BenchmarkResult virtual = executeWithExecutor(
                "Virtual Threads (JEP 444)",
                "socket",
                config.tasks(),
                Executors.newVirtualThreadPerTaskExecutor(),
                task
            );

            return List.of(platform, virtual);
        }
    }

    public BenchmarkResult executeWithExecutor(
        String label,
        String mode,
        int tasks,
        ExecutorService executor,
        IntConsumer work
    ) {
        List<Future<Long>> futures = new ArrayList<>(tasks);
        long wallStart = System.nanoTime();

        try (executor) {
            for (int i = 0; i < tasks; i++) {
                final int taskId = i;
                futures.add(executor.submit(() -> {
                    long t0 = System.nanoTime();
                    work.accept(taskId);
                    return System.nanoTime() - t0;
                }));
            }

            List<Long> durations = new ArrayList<>(tasks);
            for (Future<Long> future : futures) {
                durations.add(future.get());
            }

            long wallNanos = System.nanoTime() - wallStart;
            LatencyStats stats = LatencyTracker.summarizeNanos(durations);
            double wallMs = wallNanos / 1_000_000.0;
            double throughput = LatencyTracker.throughputOpsPerSec(tasks, wallNanos);

            return new BenchmarkResult(label, mode, tasks, wallMs, throughput, stats);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Benchmark interrupted", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Benchmark task failed", e.getCause());
        }
    }
}
