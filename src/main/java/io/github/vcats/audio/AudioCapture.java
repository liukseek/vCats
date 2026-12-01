package io.github.vcats.audio;

import io.github.vcats.config.Options;
import io.github.vcats.util.Log;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class AudioCapture implements AutoCloseable {
    private static final int TAIL_LINES = 4;

    private final AtomicBoolean running = new AtomicBoolean(false);

    private List<Process> processes = List.of();

    public synchronized void start(Options options) throws IOException {
        if (running.get()) {
            return;
        }

        List<List<List<String>>> candidates = AudioSource.candidates(options);
        IOException failure = null;

        for (int i = 0; i < candidates.size(); i++) {
            try {
                startPipeline(candidates.get(i));
                failure = null;
                break;

            } catch (IOException e) {
                failure = e;

                if (i + 1 < candidates.size()) {
                    Log.info("audio: " + e.getMessage()
                            + "; trying a simpler capture command");
                }
            }
        }

        if (failure != null) {
            throw failure;
        }

        running.set(true);

        Log.info("audio capture started: "
                + options.audioFormat.id + " (" + options.audioFormat.sampleRate
                + " Hz, " + options.audioFormat.channels + " ch)");
    }

    private void startPipeline(List<List<String>> commands) throws IOException {
        List<ProcessBuilder> builders = new ArrayList<>();

        for (List<String> command : commands) {
            builders.add(new ProcessBuilder(command));
        }

        processes = builders.size() == 1
                ? List.of(builders.get(0).start())
                : ProcessBuilder.startPipeline(builders);

        // Show what the capture programs say, and keep the last lines so a
        // failure can be explained.
        Deque<String> tail = new ArrayDeque<>();

        for (Process process : processes) {
            Thread reader = new Thread(() -> readErrors(process, tail), "audio-stderr");
            reader.setDaemon(true);
            reader.start();
        }

        // A bad device or a sound server that refuses ffmpeg makes it exit
        // at once; say why instead of silently sending nothing.
        try {
            Thread.sleep(700);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        for (Process process : processes) {
            if (!process.isAlive() && process.exitValue() != 0) {
                int code = process.exitValue();
                close();

                String reason;

                synchronized (tail) {
                    reason = String.join(" | ", tail);
                }

                throw new IOException(
                        "the audio capture stopped right away (exit code "
                                + code + ")"
                                + (reason.isEmpty() ? "" : ": " + reason)
                );
            }
        }
    }

    private static void readErrors(Process process, Deque<String> tail) {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                process.getErrorStream(), StandardCharsets.UTF_8))) {

            String line;

            while ((line = in.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }

                Log.info("audio capture: " + line);

                synchronized (tail) {
                    tail.addLast(line.trim());

                    while (tail.size() > TAIL_LINES) {
                        tail.removeFirst();
                    }
                }
            }

        } catch (IOException ignored) {
        }
    }

    public synchronized InputStream getInputStream() {
        if (processes.isEmpty()) {
            throw new IllegalStateException(
                    "Audio capture has not started"
            );
        }

        return processes.getLast().getInputStream();
    }

    public synchronized boolean isRunning() {
        return running.get()
                && !processes.isEmpty()
                && processes.getLast().isAlive();
    }

    @Override
    public synchronized void close() {
        running.set(false);

        if (processes.isEmpty()) {
            return;
        }

        processes.forEach(Process::destroy);

        for (Process process : processes) {
            try {
                if (!process.waitFor(2, TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                }
            } catch (InterruptedException e) {
                process.destroyForcibly();
                Thread.currentThread().interrupt();
            }
        }

        processes = List.of();

        Log.info("audio capture stopped");
    }
}
