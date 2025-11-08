package ru.svifty7.dota2bot.util;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.svifty7.dota2bot.exception.RateLimitException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;

@Slf4j
@Component
public class RateLimitHelper {

    private static final long RATE_LIMIT_DELAY_MS = 30_000;
    private static final long ITERATION_DELAY_MS = 3_000;
    private static final int MAX_RETRIES = 3;

    private volatile boolean shutdownRequested = false;
    private volatile CountDownLatch processingLatch = new CountDownLatch(0);

    public <T> void executeWithRateLimit(Iterable<T> items, Consumer<T> action) {
        processItems(items, item -> {
            action.accept(item);
            return null;
        });
    }

    public <T, R> List<R> executeWithRateLimit(Iterable<T> items, ResultAction<T, R> action) {
        return processItemsAndCollectResults(items, action);
    }

    private <T, R> void processItems(Iterable<T> items, ResultAction<T, R> action) {
        processingLatch = new CountDownLatch(1);

        try {
            int processed = 0;
            for (T item : items) {
                if (checkShutdown("before item")) break;

                if (processed > 0 && waitInterruptible("Iteration delay", ITERATION_DELAY_MS)) {
                    break;
                }

                if (checkShutdown("after wait")) break;

                try {
                    executeWithRetry(item, action, ++processed);
                } catch (RateLimitException e) {
                    throw e;
                } catch (Exception e) {
                    log.error("Item #{} failed: {}", processed, e.getMessage());
                }
            }
        } finally {
            processingLatch.countDown();
        }
    }

    private <T, R> List<R> processItemsAndCollectResults(Iterable<T> items, ResultAction<T, R> action) {
        processingLatch = new CountDownLatch(1);
        List<R> results = new ArrayList<>();

        try {
            int processed = 0;
            for (T item : items) {
                if (checkShutdown("before item")) break;

                if (processed > 0 && waitInterruptible("Iteration delay", ITERATION_DELAY_MS)) {
                    break;
                }

                if (checkShutdown("after wait")) break;

                try {
                    R result = executeWithRetryAndCollect(item, action, ++processed);
                    results.add(result);
                } catch (RateLimitException e) {
                    throw e;
                } catch (Exception e) {
                    log.error("Item #{} failed: {}", processed, e.getMessage());
                }
            }
            return results;
        } finally {
            processingLatch.countDown();
        }
    }

    private <T, R> R executeWithRetryAndCollect(T item, ResultAction<T, R> action, int itemNumber) {
        int attempt = 0;

        while (true) {
            if (checkShutdown("before attempt")) {
                throw new RuntimeException("Shutdown requested");
            }

            try {
                R result = action.execute(item);
                if (attempt > 0) {
                    log.info("Item #{} succeeded after {} attempt(s)", itemNumber, attempt);
                }
                return result;
            } catch (RateLimitException e) {
                attempt++;

                if (attempt > MAX_RETRIES) {
                    log.error("Max retries exceeded for item #{}", itemNumber);
                    throw e;
                }

                if (checkShutdown("before retry wait")) {
                    throw new RuntimeException("Shutdown requested");
                }

                if (waitInterruptible("Rate limit retry", RATE_LIMIT_DELAY_MS)) {
                    throw new RuntimeException("Retry wait interrupted");
                }
            }
        }
    }

    private <T> void executeWithRetry(T item, ResultAction<T, ?> action, int itemNumber) {
        executeWithRetryAndCollect(item, action, itemNumber);
    }

    private boolean checkShutdown(String context) {
        if (shutdownRequested) {
            log.info("Stopped {}", context);
            return true;
        }
        return false;
    }

    private boolean waitInterruptible(String action, long delayMs) {
        try {
            Thread.sleep(delayMs);
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Wait interrupted: {}", action);
            return true;
        }
    }

    @PreDestroy
    public void shutdown() {
        log.info("RateLimitHelper shutdown requested");
        shutdownRequested = true;

        try {
            processingLatch.await();
            log.info("RateLimitHelper processing completed");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("RateLimitHelper shutdown interrupted");
        }
    }

    @FunctionalInterface
    public interface ResultAction<T, R> {
        R execute(T item) throws RateLimitException;
    }
}
