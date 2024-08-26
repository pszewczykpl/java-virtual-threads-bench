# java-virtual-threads-bench

An educational **Java 21 LTS** benchmarking lab comparing traditional **Platform Threads** (`Executors.newFixedThreadPool`) against **Virtual Threads** (JEP 444 `Executors.newVirtualThreadPerTaskExecutor`) across blocking I/O, local TCP sockets, and `synchronized` vs `ReentrantLock` carrier-thread pinning.

## What It Measures

1. **Simulated Blocking I/O (`--mode io`)**: Compares wall-clock latency, throughput (ops/sec), and latency percentiles (`p50`, `p95`, `p99`, `max`) when executing high-concurrency blocking tasks.
2. **Local TCP Socket Concurrency (`--mode socket`)**: Spins up an ephemeral loopback `ServerSocket` with configurable per-request delay and drives concurrent blocking `Socket` clients against it.
3. **Carrier-Thread Pinning (`--mode pinning`)**: Isolates Java 21's `synchronized` pinning behavior from lock contention by giving every virtual thread its own lock object—comparing blocking inside `synchronized` (pins carrier thread) against `ReentrantLock` (unmounts cleanly).

## Architecture

```
Main CLI (--mode io|socket|pinning --format markdown|csv)
  │
  ├──► BenchmarkRunner
  │      ├── BlockingIoWorkload (sleep + checksum)
  │      ├── LocalSocketWorkload (loopback ServerSocket + blocking Socket clients)
  │      └── LatencyTracker (min, mean, p50, p95, p99, max, ops/sec)
  │
  ├──► PinningDemo (per-task synchronized vs ReentrantLock on virtual threads)
  │
  └──► ReportFormatter (Java 21 switch expressions -> Markdown / CSV)
```

## Quick Start

```bash
# Compile with Java 21 LTS
mkdir -p out/main out/test
javac --release 21 -d out/main $(find src/main/java -name '*.java')
javac --release 21 -cp out/main -d out/test $(find src/test/java -name '*.java')

# Run deterministic test suite
java -cp out/main:out/test dev.pszewczyk.vthreads.BenchmarkTestSuite

# Run benchmarks
java -cp out/main dev.pszewczyk.vthreads.Main --mode io --tasks 200 --delay-ms 25 --pool-size 16 --format markdown
java -cp out/main dev.pszewczyk.vthreads.Main --mode socket --tasks 100 --delay-ms 20 --pool-size 8 --format markdown
java -cp out/main dev.pszewczyk.vthreads.Main --mode pinning --tasks 128 --delay-ms 30 --format markdown
```

## Docker

```bash
docker build -t java-virtual-threads-bench .
docker run --rm java-virtual-threads-bench --mode pinning --tasks 128 --delay-ms 30 --format markdown
```

## License

MIT — Copyright (c) 2024 Piotr Szewczyk.
