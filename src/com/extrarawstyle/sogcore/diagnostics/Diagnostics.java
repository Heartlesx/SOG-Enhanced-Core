package com.extrarawstyle.sogcore.diagnostics;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class Diagnostics {
    private static final Path LOG = Path.of("logs", "sog-enhanced-core.log");
    private static final int[] SECONDS = {2, 5, 10, 30};
    private static final ArrayBlockingQueue<String> messages = new ArrayBlockingQueue<>(64);
    private static volatile Thread server;
    private static volatile long tick;
    private static long watched;
    private static int threshold;
    private static long nextReport, nextSlowReport;
    private static Object logic;
    private static long started, searchStart, search, modifierStart, parallel, batch, visits;
    private static boolean batching;
    private static int raw, removed, inputs;
    private static int proxyCount, proxySkipped;
    private static long nextProxyReport, nextCycleReport, phaseStart;
    private static boolean cycle;
    private static final long[] phases = new long[3];

    public static void startTick() {
        if (server == null) {
            Executors.newSingleThreadScheduledExecutor(task -> {
                Thread thread = new Thread(task, "SEC recipe watchdog");
                thread.setDaemon(true);
                return thread;
            }).scheduleWithFixedDelay(Diagnostics::poll, 0, 200, TimeUnit.MILLISECONDS);
            messages.offer("0.0.1 server tick monitor started");
        }
        server = Thread.currentThread();
        tick = System.nanoTime();
    }

    public static void endTick() {
        tick = 0;
        logic = null;
    }

    public static void begin(Object owner) {
        if (Thread.currentThread() != server) return;
        logic = owner;
        cycle = false;
        proxyCount = proxySkipped = 0;
        raw = removed = inputs = 0;
        visits = search = parallel = batch = modifierStart = 0;
        started = System.nanoTime();
    }

    public static void beginCycle(Object owner) {
        if (Thread.currentThread() != server) return;
        // During the existing one-second reporting cooldown, skip all cycle timers.
        if (tick < nextCycleReport) {
            logic = null;
            return;
        }
        begin(owner);
        cycle = true;
        java.util.Arrays.fill(phases, 0);
    }

    public static void startPhase() {
        if (Thread.currentThread() == server && logic != null) phaseStart = System.nanoTime();
    }

    public static void endPhase(int index) {
        if (Thread.currentThread() == server && logic != null) phases[index] = System.nanoTime() - phaseStart;
    }

    public static void proxies(int count, int skipped) {
        if (Thread.currentThread() != server) return;
        proxyCount += count;
        proxySkipped += skipped;
    }

    public static void visit() {
        if (Thread.currentThread() == server) visits++;
    }

    public static void startSearch() {
        if (Thread.currentThread() == server) searchStart = System.nanoTime();
    }

    public static void endSearch() {
        if (Thread.currentThread() == server) search += System.nanoTime() - searchStart;
    }

    public static void handlers(int before, int after) {
        if (Thread.currentThread() != server) return;
        raw += before;
        removed += before - after;
    }

    public static void inputs(int count) {
        if (Thread.currentThread() == server) inputs += count;
    }

    public static void startModifier(boolean isBatch) {
        if (Thread.currentThread() != server || logic == null) return;
        batching = isBatch;
        modifierStart = System.nanoTime();
    }

    public static void endModifier() {
        if (Thread.currentThread() != server || logic == null || modifierStart == 0) return;
        long elapsed = System.nanoTime() - modifierStart;
        if (batching) batch += elapsed;
        else parallel += elapsed;
        modifierStart = 0;
    }

    public static void finish() {
        if (Thread.currentThread() != server || logic == null) return;
        long now = System.nanoTime();
        long elapsed = now - started;
        boolean slow = elapsed >= 5_000_000L;
        if (cycle) {
            if (now >= nextCycleReport && elapsed >= 250_000L) {
                nextCycleReport = now + 1_000_000_000L;
                messages.offer(position(logic) + " cycle_us=" + elapsed / 1000
                        + " modify_us=" + phases[0] / 1000 + " check_us=" + phases[1] / 1000
                        + " setup_us=" + phases[2] / 1000 + " parallel_us=" + parallel / 1000
                        + " batch_us=" + batch / 1000);
            }
            logic = null;
            return;
        }
        boolean reportProxy = proxyCount > 0 && now >= nextProxyReport;
        if (reportProxy || (slow ? now >= nextSlowReport : removed > 0 && now >= nextReport)) {
            if (reportProxy) nextProxyReport = now + 3_000_000_000L;
            if (slow) nextSlowReport = now + 1_000_000_000L;
            else nextReport = now + 10_000_000_000L;
            messages.offer(position(logic) + " handlers=" + raw + " skipped=" + removed
                    + " candidates=" + inputs + " visits=" + visits + " total_us=" + elapsed / 1000
                    + " search_us=" + search / 1000 + " parallel_us=" + parallel / 1000
                    + " batch_us=" + batch / 1000 + " proxies=" + proxyCount + " proxy_skipped=" + proxySkipped);
        }
        logic = null;
    }

    private static String position(Object owner) {
        try {
            Object machine = owner.getClass().getMethod("getMachine").invoke(owner);
            return String.valueOf(machine.getClass().getMethod("getPos").invoke(machine));
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return owner.getClass().getName();
        }
    }

    private static void poll() {
        try {
            String line;
            while ((line = messages.poll()) != null) write(line);
            long current = tick;
            if (current != watched) {
                watched = current;
                threshold = 0;
            }
            if (current == 0 || threshold == SECONDS.length) return;
            long seconds = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - current);
            if (seconds < SECONDS[threshold]) return;
            Thread target = server;
            StackTraceElement[] frames = target.getStackTrace();
            if (tick != current) return;
            threshold++;
            StringBuilder trace = new StringBuilder("server tick stalled ").append(seconds)
                    .append("s ").append(target.getState());
            for (StackTraceElement frame : frames) trace.append("\n    at ").append(frame);
            write(trace.toString());
        } catch (IOException | RuntimeException error) {
            System.err.println("SEC recipe watchdog: " + error);
        }
    }

    private static void write(String message) throws IOException {
        Files.createDirectories(LOG.getParent());
        Files.writeString(LOG, Instant.now() + " " + message + "\n",
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
