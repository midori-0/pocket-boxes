package dev.pocketboxes.sim;

import dev.pocketboxes.mixin.ChunkOwner;
import dev.pocketboxes.mixin.LevelOwner;
import dev.pocketboxes.mixin.WorldRandom;
import dev.pocketboxes.transfer.Delivery;
import dev.pocketboxes.world.Room;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.RandomSequences;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * One owner for the entire pocket level. No tasks, futures or barriers are
 * exchanged per simulation step. The server only polls completed requests.
 */
public final class PocketWorker implements AutoCloseable {
    public interface Access {
        PocketWorker pocketboxes$worker();
    }

    @FunctionalInterface
    public interface LevelTick {
        void tick(ServerLevel level, BooleanSupplier hasTime);
    }

    public static LevelTick tickLevel = ServerLevel::tick;
    private static final long PERIOD = 50_000_000L;
    private static final int BATCH = 256;
    private final ServerLevel level;
    private final MinecraftServer server;
    private final PocketClock clock;
    private final Thread thread;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicReference<Throwable> failure = new AtomicReference<>();
    private final Queue<Runnable> work = new ConcurrentLinkedQueue<>();
    private final Queue<Runnable> travel = new ConcurrentLinkedQueue<>();
    private final Queue<Delivery> outputs = new ConcurrentLinkedQueue<>();
    private final ReentrantLock ownership = new ReentrantLock(true);
    private final BooleanSupplier budget = this::hasTime;
    private long deadline;

    public PocketWorker(ServerLevel level) {
        this.level = level;
        server = level.getServer();
        clock = PocketClock.install(level);
        // Vanilla shares these sequences across levels, including the mutable loot RNG.
        ((WorldRandom) level).pocketboxes$random(level.getDataStorage().computeIfAbsent(
                RandomSequences.factory(level.getSeed()), "pocketboxes_random"));
        thread = Thread.ofPlatform().name("Pocket Boxes simulation").daemon().unstarted(this::run);
    }

    public void start() {
        owner(thread);
        thread.start();
    }

    public static PocketWorker get(MinecraftServer server) {
        return ((Access) server).pocketboxes$worker();
    }

    public ServerLevel level() {
        return level;
    }

    public boolean isWorker() {
        return Thread.currentThread() == thread;
    }

    public boolean isExclusive() {
        return ownership.isHeldByCurrentThread() && server.isSameThread();
    }

    public void execute(Runnable task) {
        work.offer(task);
        LockSupport.unpark(thread);
    }

    /** Reuse one renewal request per placed box. A slow worker cannot accumulate duplicates. */
    public final class Renewal implements Runnable {
        private final Room room;
        private final AtomicBoolean queued = new AtomicBoolean();

        public Renewal(Room room) {
            this.room = room;
        }

        public void request() {
            if (queued.compareAndSet(false, true)) execute(this);
        }

        @Override
        public void run() {
            room.renew(level);
            queued.set(false);
        }
    }

    public void transfer(Runnable task) {
        travel.offer(task);
    }

    public void submit(Delivery delivery) {
        outputs.offer(delivery);
    }

    /** Server thread. Bounded drain and no waiting for the pocket thread. */
    public void poll() {
        Throwable crash = failure.get();
        if (crash != null) throw new IllegalStateException("Pocket simulation failed", crash);
        for (int i = 0; i < BATCH; i++) {
            Delivery delivery = outputs.poll();
            if (delivery == null) break;
            delivery.deliver(server);
        }
        if (!travel.isEmpty() && ownership.tryLock()) {
            try {
                owner(Thread.currentThread());
                drain(travel, 8);
            } finally {
                owner(thread);
                ownership.unlock();
            }
        }
    }

    // Only exceptional lifecycle operations (save, login, logout) require
    // synchronous access. Never called from the normal level tick path.
    public static <T> T exclusive(MinecraftServer server, Supplier<T> task) {
        PocketWorker worker = get(server);
        if (worker == null || worker.ownership.isHeldByCurrentThread()) {
            return task.get();
        }
        worker.ownership.lock();
        try {
            worker.owner(Thread.currentThread());
            return task.get();
        } finally {
            worker.owner(worker.thread);
            worker.ownership.unlock();
        }
    }

    private void owner(Thread owner) {
        ((LevelOwner) level).pocketboxes$thread(owner);
        ((ChunkOwner) level.getChunkSource()).pocketboxes$thread(owner);
    }

    private static void drain(Queue<Runnable> queue, int limit) {
        for (int i = 0; i < limit; i++) {
            Runnable task = queue.poll();
            if (task == null) break;
            task.run();
        }
    }

    private boolean hasTime() {
        return System.nanoTime() < deadline;
    }

    private void run() {
        try {
            deadline = System.nanoTime();
            while (running.get()) {
                ownership.lock();
                try {
                    drain(work, BATCH);
                    long now = System.nanoTime();
                    if (now >= deadline) {
                        deadline = now + PERIOD;
                        if (!server.isPaused()) tick();
                    }
                    // Always service at least one chunk task, even after an overrun.
                    for (int i = 0; i < BATCH; i++) {
                        if (!level.getChunkSource().pollTask() || !hasTime()) break;
                    }
                } finally {
                    ownership.unlock();
                }
                long remaining = deadline - System.nanoTime();
                if (remaining > 0 && work.isEmpty()) LockSupport.parkNanos(this, remaining);
                else if (!travel.isEmpty()) LockSupport.parkNanos(this, PERIOD);
            }
        } catch (Throwable error) {
            failure.set(error);
        }
    }

    private void tick() {
        if (level.tickRateManager().runsNormally()) clock.advance();
        // Our expiring region tickets do not appear in vanilla's /forceload set.
        level.resetEmptyTime();
        tickLevel.tick(level, budget);
        for (int i = level.players().size() - 1; i >= 0; --i) {
            ServerPlayer player = level.players().get(i);
            if (player.connection.isAcceptingMessages()) {
                player.connection.tick();
                player.connection.chunkSender.sendNextChunks(player);
            }
        }
    }

    @Override
    public void close() {
        running.set(false);
        LockSupport.unpark(thread);
        boolean interrupted = false;
        while (thread.isAlive()) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        owner(server.getRunningThread());
        if (interrupted) Thread.currentThread().interrupt();
    }
}
