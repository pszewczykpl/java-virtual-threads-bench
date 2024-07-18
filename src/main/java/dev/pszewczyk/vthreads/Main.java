package dev.pszewczyk.vthreads;

import dev.pszewczyk.vthreads.model.BenchmarkConfig;
import dev.pszewczyk.vthreads.model.BenchmarkResult;
import dev.pszewczyk.vthreads.model.PinningComparisonResult;
import dev.pszewczyk.vthreads.pinning.PinningDemo;
import dev.pszewczyk.vthreads.report.ReportFormat;
import dev.pszewczyk.vthreads.report.ReportFormatter;
import dev.pszewczyk.vthreads.runner.BenchmarkRunner;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

public final class Main {
    public static void main(String[] args) {
        int tasks = 200;
        int delayMs = 25;
        int poolSize = 16;
        int warmup = 10;
        String mode = "io";
        ReportFormat format = ReportFormat.MARKDOWN;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--help", "-h" -> {
                    printUsage();
                    return;
                }
                case "--tasks" -> tasks = Integer.parseInt(requireValue(args, ++i, "--tasks"));
                case "--delay-ms" -> delayMs = Integer.parseInt(requireValue(args, ++i, "--delay-ms"));
                case "--pool-size" -> poolSize = Integer.parseInt(requireValue(args, ++i, "--pool-size"));
                case "--warmup" -> warmup = Integer.parseInt(requireValue(args, ++i, "--warmup"));
                case "--mode" -> mode = requireValue(args, ++i, "--mode").toLowerCase(Locale.ROOT);
                case "--format" -> format = ReportFormat.parse(requireValue(args, ++i, "--format"));
                default -> {
                    System.err.println("Unknown option: " + args[i]);
                    printUsage();
                    System.exit(1);
                }
            }
        }

        BenchmarkConfig config = new BenchmarkConfig(tasks, delayMs, poolSize, warmup, mode);
        BenchmarkRunner runner = new BenchmarkRunner();
        ReportFormatter formatter = new ReportFormatter();

        try {
            String output = switch (mode) {
                case "io" -> {
                    List<BenchmarkResult> results = runner.runIoComparison(config);
                    yield formatter.formatResults(results, format);
                }
                case "socket" -> {
                    List<BenchmarkResult> results = runner.runSocketComparison(config);
                    yield formatter.formatResults(results, format);
                }
                case "pinning" -> {
                    PinningDemo demo = new PinningDemo(runner);
                    PinningComparisonResult result = demo.run(config.tasks(), config.delayMs());
                    yield formatter.formatPinning(result, format);
                }
                default -> throw new IllegalArgumentException("Unsupported mode: " + mode);
            };
            System.out.print(output);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }

    private static String requireValue(String[] args, int index, String flag) {
        if (index >= args.length) {
            throw new IllegalArgumentException("Missing value for " + flag);
        }
        return args[index];
    }

    private static void printUsage() {
        System.out.println("java-virtual-threads-bench (Java 21 LTS)");
        System.out.println("Usage:");
        System.out.println("  java dev.pszewczyk.vthreads.Main [--mode io|socket|pinning] [--tasks 200] [--delay-ms 25] [--pool-size 16] [--warmup 10] [--format markdown|csv]");
    }
}
