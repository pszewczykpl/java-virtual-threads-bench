package dev.pszewczyk.vthreads;

import dev.pszewczyk.vthreads.metrics.LatencyTracker;
import dev.pszewczyk.vthreads.model.BenchmarkConfig;
import dev.pszewczyk.vthreads.model.BenchmarkResult;
import dev.pszewczyk.vthreads.model.LatencyStats;
import dev.pszewczyk.vthreads.model.PinningComparisonResult;
import dev.pszewczyk.vthreads.pinning.PinningDemo;
import dev.pszewczyk.vthreads.report.ReportFormat;
import dev.pszewczyk.vthreads.report.ReportFormatter;
import dev.pszewczyk.vthreads.runner.BenchmarkRunner;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class BenchmarkTestSuite {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        runTest("latency tracker calculates accurate percentiles", BenchmarkTestSuite::testLatencyPercentiles);
        runTest("virtual threads outperform small platform pool on blocking io", BenchmarkTestSuite::testBlockingIoWorkload);
        runTest("virtual threads outperform small platform pool on local sockets", BenchmarkTestSuite::testLocalSocketWorkload);
        runTest("reentrantlock avoids carrier pinning compared to synchronized", BenchmarkTestSuite::testPinningComparison);
        runTest("report formatter outputs valid markdown and csv", BenchmarkTestSuite::testReportFormatter);
        runTest("cli smoke test runs io mode in markdown and csv", BenchmarkTestSuite::testCliSmoke);

        System.out.printf("%nSummary: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static void runTest(String name, ThrowingRunnable fn) {
        try {
            fn.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("[FAIL] " + name + ": " + t.getMessage());
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void assertEquals(double expected, double actual, double eps, String message) {
        if (Math.abs(expected - actual) > eps) {
            throw new AssertionError(message + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void testLatencyPercentiles() {
        List<Long> nanos = List.of(
            10_000_000L, 20_000_000L, 30_000_000L, 40_000_000L, 50_000_000L,
            60_000_000L, 70_000_000L, 80_000_000L, 90_000_000L, 100_000_000L
        );
        LatencyStats stats = LatencyTracker.summarizeNanos(nanos);
        assertTrue(stats.count() == 10, "count must be 10");
        assertEquals(10.0, stats.minMs(), 0.01, "minMs");
        assertEquals(55.0, stats.meanMs(), 0.01, "meanMs");
        assertEquals(50.0, stats.p50Ms(), 0.01, "p50Ms");
        assertEquals(100.0, stats.p95Ms(), 0.01, "p95Ms");
        assertEquals(100.0, stats.p99Ms(), 0.01, "p99Ms");
        assertEquals(100.0, stats.maxMs(), 0.01, "maxMs");
    }

    private static void testBlockingIoWorkload() {
        BenchmarkRunner runner = new BenchmarkRunner();
        BenchmarkConfig config = new BenchmarkConfig(60, 25, 4, 4, "io");
        List<BenchmarkResult> results = runner.runIoComparison(config);

        assertTrue(results.size() == 2, "expected 2 benchmark results");
        BenchmarkResult platform = results.getFirst();
        BenchmarkResult virtual = results.getLast();

        assertTrue(virtual.tasks() == 60, "all virtual tasks completed");
        assertTrue(
            virtual.totalWallMs() < platform.totalWallMs() * 0.5,
            String.format("expected virtual threads (%.1fms) to be >2x faster than platform pool (%.1fms)",
                virtual.totalWallMs(), platform.totalWallMs())
        );
    }

    private static void testLocalSocketWorkload() throws Exception {
        BenchmarkRunner runner = new BenchmarkRunner();
        BenchmarkConfig config = new BenchmarkConfig(40, 20, 4, 2, "socket");
        List<BenchmarkResult> results = runner.runSocketComparison(config);

        BenchmarkResult platform = results.getFirst();
        BenchmarkResult virtual = results.getLast();

        assertTrue(platform.tasks() == 40 && virtual.tasks() == 40, "all socket tasks completed");
        assertTrue(
            virtual.totalWallMs() < platform.totalWallMs() * 0.7,
            String.format("expected virtual threads (%.1fms) to beat platform pool (%.1fms) on local sockets",
                virtual.totalWallMs(), platform.totalWallMs())
        );
    }

    private static void testPinningComparison() {
        BenchmarkRunner runner = new BenchmarkRunner();
        PinningDemo demo = new PinningDemo(runner);
        int cores = Math.max(2, Runtime.getRuntime().availableProcessors());
        int tasks = Math.min(256, cores * 6);
        PinningComparisonResult result = demo.run(tasks, 30);

        assertTrue(
            result.reentrantLockResult().totalWallMs() < result.synchronizedResult().totalWallMs(),
            String.format("expected ReentrantLock (%.1fms) to finish faster than pinned synchronized (%.1fms)",
                result.reentrantLockResult().totalWallMs(), result.synchronizedResult().totalWallMs())
        );
        assertTrue(result.speedupRatio() > 1.5, "expected speedup ratio > 1.2x, got " + result.speedupRatio());
    }

    private static void testReportFormatter() {
        LatencyStats stats = new LatencyStats(10, 10.0, 20.0, 20.0, 25.0, 28.0, 30.0);
        BenchmarkResult r = new BenchmarkResult("Virtual Threads", "io", 10, 35.0, 285.7, stats);
        ReportFormatter formatter = new ReportFormatter();

        String md = formatter.formatResults(List.of(r), ReportFormat.MARKDOWN);
        assertTrue(md.contains("| Runner | Mode | Tasks |"), "markdown header missing");
        assertTrue(md.contains("| Virtual Threads | io | 10 |"), "markdown row missing");

        String csv = formatter.formatResults(List.of(r), ReportFormat.CSV);
        assertTrue(csv.startsWith("runner,mode,tasks,wall_ms"), "csv header missing");
        assertTrue(csv.contains("\"Virtual Threads\",io,10,"), "csv row missing");
    }

    private static void testCliSmoke() {
        PrintStream originalOut = System.out;
        try {
            ByteArrayOutputStream mdBuf = new ByteArrayOutputStream();
            System.setOut(new PrintStream(mdBuf, true, StandardCharsets.UTF_8));
            Main.main(new String[]{"--mode", "io", "--tasks", "20", "--delay-ms", "10", "--pool-size", "4", "--warmup", "0", "--format", "markdown"});
            String mdOut = mdBuf.toString(StandardCharsets.UTF_8);
            assertTrue(mdOut.contains("Virtual Threads (JEP 444)"), "CLI markdown output missing virtual threads row");

            ByteArrayOutputStream csvBuf = new ByteArrayOutputStream();
            System.setOut(new PrintStream(csvBuf, true, StandardCharsets.UTF_8));
            Main.main(new String[]{"--mode", "io", "--tasks", "12", "--delay-ms", "10", "--pool-size", "4", "--warmup", "0", "--format", "csv"});
            String csvOut = csvBuf.toString(StandardCharsets.UTF_8);
            assertTrue(csvOut.startsWith("runner,mode,tasks,wall_ms"), "CLI csv output missing header");
        } finally {
            System.setOut(originalOut);
        }
    }
}
