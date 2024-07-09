package dev.pszewczyk.vthreads.report;

import java.util.Locale;

public enum ReportFormat {
    MARKDOWN,
    CSV;

    public static ReportFormat parse(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "markdown", "md" -> MARKDOWN;
            case "csv" -> CSV;
            default -> throw new IllegalArgumentException("Unsupported format: " + value);
        };
    }
}
