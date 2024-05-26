package dev.pszewczyk.vthreads.workload;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public final class LocalSocketWorkload implements AutoCloseable {
    private final int delayMs;
    private final ServerSocket serverSocket;
    private final ExecutorService serverExecutor;
    private final AtomicBoolean running = new AtomicBoolean(true);

    public LocalSocketWorkload(int delayMs) throws IOException {
        if (delayMs < 1) {
            throw new IllegalArgumentException("delayMs must be >= 1");
        }
        this.delayMs = delayMs;
        this.serverSocket = new ServerSocket(0, 512, InetAddress.getLoopbackAddress());
        this.serverExecutor = Executors.newVirtualThreadPerTaskExecutor();
        Thread.ofVirtual().name("local-echo-acceptor").start(this::acceptLoop);
    }

    public int port() {
        return serverSocket.getLocalPort();
    }

    private void acceptLoop() {
        while (running.get()) {
            try {
                Socket client = serverSocket.accept();
                serverExecutor.submit(() -> handleClient(client));
            } catch (IOException ignored) {
                break;
            }
        }
    }

    private void handleClient(Socket client) {
        try (client;
             BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
             BufferedWriter out = new BufferedWriter(new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8))) {
            String line = in.readLine();
            if (line != null) {
                Thread.sleep(delayMs);
                out.write("ACK:" + line);
                out.newLine();
                out.flush();
            }
        } catch (IOException | InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    public String sendRequest(int taskId) {
        String payload = "req-" + taskId;
        try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), port());
             BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
            out.write(payload);
            out.newLine();
            out.flush();
            String reply = in.readLine();
            if (reply == null || !reply.equals("ACK:" + payload)) {
                throw new IllegalStateException("Unexpected echo reply: " + reply);
            }
            return reply;
        } catch (IOException e) {
            throw new IllegalStateException("Local socket request failed", e);
        }
    }

    @Override
    public void close() throws IOException {
        running.set(false);
        serverSocket.close();
        serverExecutor.close();
    }
}
