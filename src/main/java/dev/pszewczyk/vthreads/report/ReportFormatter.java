package dev.pszewczyk.vthreads.report;

import dev.pszewczyk.vthreads.model.BenchmarkResult;
import dev.pszewczyk.vthreads.model.LatencyStats;
import dev.pszewczyk.vthreads.model.PinningComparisonResult;
import java.util.List;
import java.util.Locale;

public final class ReportFormatter {

    public String formatResults(List<BenchmarkResult> results, ReportFormat format) {
        return switch (format) {
            case MARKDOWN -> formatMarkdown(results);
            case CSV -> formatCsv(results);
        };
    }

    public String formatPinning(PinningComparisonResult comparison, ReportFormat format) {
        List<BenchmarkResult> rows = List.of(
            comparison.synchronizedResult(),
            comparison.reentrantLockResult()
        );
        String body = formatResults(rows, format);
        return switch (format) {
            case MARKDOWN -> body + String.format(
                Locale.ROOT,
                "%n**ReentrantLock speedup over synchronized (pinning avoidance):** %.2fx%n",
                comparison.speedupRatio()
            );
            case CSV -> body;
        };
    }

    private String formatMarkdown(List<BenchmarkResult> results) {
        StringBuilder sb = new StringBuilder();
        sb.append("| Runner | Mode | Tasks | Wall (ms) | Ops/sec | p50 (ms) | p95 (ms) | p99 (ms) | Max (ms) |\n");
        sb.append("| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |\n");
        for (BenchmarkResult r : results) {
            LatencyStats s = r.latency();
            sb.append(String.format(
                Locale.ROOT,
                "| %s | %s | %d | %.2f | %.1f | %.2f | %.2f | %.2f | %.2f |\n",
                r.label(),
                r.mode(),
                r.tasks(),
                r.totalWallMs(),
                r.throughputOpsPerSec(),
                s.p50Ms(),
                s.p95Ms(),
                s.p99Ms(),
                s.maxMs()
            ));
        }
        return sb.toString();
    }

    private String formatCsv(List<BenchmarkResult> results) {
        StringBuilder sb = new StringBuilder();
        sb.append("runner,mode,tasks,wall_ms,ops_per_sec,min_ms,mean_ms,p50_ms,p95_ms,p99_ms,max_ms\n");
        for (BenchmarkResult r : results) {
            LatencyStats s = r.latency();
            sb.append(String.format(
                Locale.ROOT,
                "\"%s\",%s,%d,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f\n",
                r.label().replace("\"", "\"\""),
                r.mode(),
                r.tasks(),
                r.totalWallMs(),
                r.throughputOpsPerSec(),
                s.minMs(),
                s.meanMs(),
                s.p50Ms(),
                s.p95Ms(),
                s.p99Ms(),
                s.maxMs()
            ));
        }
        return sb.toString();
    }
}
