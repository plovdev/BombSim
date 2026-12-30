package com.plovdev.bombsim.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.*;

public final class Globals {
    public static final ExecutorService VIRTUAL_EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();
    private static final ScheduledExecutorService SCHEDULED_EXECUTOR_SERVICE = Executors.newScheduledThreadPool(5, r -> {
        Thread thread = new Thread(r, "bombsim-scheduler");
        thread.setDaemon(true);
        return thread;
    });
    private static final List<Runnable> SHUTDOWN_HOOKS = new CopyOnWriteArrayList<>();
    private static final Logger log = LoggerFactory.getLogger(Globals.class);

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            VIRTUAL_EXECUTOR.close();
            SCHEDULED_EXECUTOR_SERVICE.close();
        }));
        Runtime.getRuntime().addShutdownHook(new Thread(() -> SHUTDOWN_HOOKS.forEach(Runnable::run)));
    }

    private Globals() {
        throw new UnsupportedOperationException();
    }

    public static void addShutdownHook(Runnable hook) {
        SHUTDOWN_HOOKS.add(hook);
    }

    public static void removeShutdownHook(Runnable hook) {
        SHUTDOWN_HOOKS.remove(hook);
    }

    public static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            log.error("Sleeping error: ", e);
            Thread.currentThread().interrupt();
        }
    }

    public static void schedule(Runnable run, float seconds) {
        SCHEDULED_EXECUTOR_SERVICE.schedule(run, (int) Math.ceil(seconds), TimeUnit.SECONDS);
    }
}