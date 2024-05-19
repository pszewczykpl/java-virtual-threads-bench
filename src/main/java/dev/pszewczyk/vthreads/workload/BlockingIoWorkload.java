package dev.pszewczyk.vthreads.workload;

public final class BlockingIoWorkload {
    private final int delayMs;

    public BlockingIoWorkload(int delayMs) {
        if (delayMs < 1) {
            throw new IllegalArgumentException("delayMs must be >= 1");
        }
        this.delayMs = delayMs;
    }

    public long executeTask(int taskId) {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Task interrupted", e);
        }

        // Light deterministic CPU work after blocking I/O completes
        long acc = taskId * 31L + 7L;
        for (int i = 0; i < 64; i++) {
            acc = (acc * 1103515245L + 12345L) & 0x7fffffffL;
        }
        return acc;
    }
}
