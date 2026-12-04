package com.mongsang.support;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;

/**
 * 같은 작업을 여러 스레드에서 "동시에" 시작시키는 테스트 도우미.
 *
 * <p>CountDownLatch로 모든 스레드를 출발선에 세워 두었다가 한 번에 출발시킨다. ExecutorService는 try-with-resources로 닫아서
 * 스레드가 남지 않게 한다. (메모리 누수 방지)
 */
public final class ConcurrentExecutor {

    private ConcurrentExecutor() {}

    /** 각 작업의 결과(성공 시 값, 실패 시 예외)를 순서대로 돌려준다. */
    public static <T> List<Outcome<T>> runAtOnce(int threadCount, IntFunction<Callable<T>> taskFactory)
            throws InterruptedException {
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<T>> futures = new ArrayList<>();

        try (ExecutorService executor = Executors.newFixedThreadPool(threadCount)) {
            for (int i = 0; i < threadCount; i++) {
                Callable<T> task = taskFactory.apply(i);
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return task.call();
                }));
            }
            if (!ready.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("threads did not become ready in time");
            }
            start.countDown();
        }

        List<Outcome<T>> outcomes = new ArrayList<>();
        for (Future<T> future : futures) {
            try {
                outcomes.add(Outcome.success(future.get()));
            } catch (ExecutionException e) {
                outcomes.add(Outcome.failure(e.getCause()));
            }
        }
        return outcomes;
    }

    public record Outcome<T>(T value, Throwable error) {

        static <T> Outcome<T> success(T value) {
            return new Outcome<>(value, null);
        }

        static <T> Outcome<T> failure(Throwable error) {
            return new Outcome<>(null, error);
        }

        public boolean isSuccess() {
            return error == null;
        }
    }
}
