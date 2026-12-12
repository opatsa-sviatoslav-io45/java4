package ua.kpi.comsys.vthreads;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/**
 * Навантажувальний бенчмарк трьох реалізацій {@link FlightHotelAggregator}.
 *
 * <p>Для кожного підходу: прогрів JIT (за замовчуванням 1 000 запитів), потім
 * вимірювана фаза (за замовчуванням 10 000 паралельних запитів). Запити
 * надсилаються з віртуальних потоків, щоб клієнт не обмежував навантаження.
 * Виводяться загальний час, throughput, p50/p95/p99, пік платформних потоків
 * та пік використання heap.
 *
 * @author Sviatoslav Opatsa
 */
public class PerformanceBenchmarkMain {

    private static final int DEFAULT_REQUESTS = 10_000;
    private static final int DEFAULT_WARMUP = 1_000;
    private static final long BYTES_IN_MB = 1024 * 1024;

    private PerformanceBenchmarkMain() {
    }

    /**
     * Запускає бенчмарк усіх трьох підходів.
     *
     * @param args необов'язково: кількість запитів і кількість запитів прогріву
     * @throws IllegalArgumentException якщо аргументи не є додатними цілими
     */
    public static void main(String[] args) {
        int requests = args.length > 0 ? parsePositive(args[0]) : DEFAULT_REQUESTS;
        int warmup = args.length > 1 ? parsePositive(args[1]) : DEFAULT_WARMUP;

        Map<String, Supplier<AbstractFlightHotelAggregator>> scenarios = new LinkedHashMap<>();
        scenarios.put("ThreadPool", ThreadPoolFlightHotelAggregator::new);
        scenarios.put("CompletableFuture", CompletableFutureFlightHotelAggregator::new);
        scenarios.put("VirtualThreads", VirtualThreadFlightHotelAggregator::new);

        System.out.printf("Warm-up: %d, requests: %d%n%n", warmup, requests);
        System.out.printf("%-18s %10s %12s %8s %8s %8s %12s %10s%n",
            "Approach", "Total, s", "Throughput", "p50 ms", "p95 ms", "p99 ms", "Peak threads", "Heap, MB");

        scenarios.forEach((name, factory) -> run(name, factory, warmup, requests));
    }

    private static int parsePositive(String value) {
        try {
            int parsed = Integer.parseInt(value);
            if(parsed > 0) return parsed;
        } catch(NumberFormatException ignored) {
            // обробляється нижче
        }
        throw new IllegalArgumentException("argument must be a positive integer: " + value);
    }

    private static void run(String name, Supplier<AbstractFlightHotelAggregator> factory, int warmup, int requests) {
        ThreadMXBean threads = ManagementFactory.getThreadMXBean();
        try(AbstractFlightHotelAggregator aggregator = factory.get()) {
            // Фаза прогріву: результати не враховуються.
            drive(aggregator, warmup, null);

            System.gc();
            HeapSampler sampler = new HeapSampler();
            sampler.start();
            threads.resetPeakThreadCount();

            long[] latenciesNanos = new long[requests];
            long start = System.nanoTime();
            drive(aggregator, requests, latenciesNanos);
            double totalSeconds = (System.nanoTime() - start) / 1e9;

            int peakThreads = threads.getPeakThreadCount();
            sampler.finish();
            Arrays.sort(latenciesNanos);

            System.out.printf("%-18s %10.1f %9.1f/s %8.1f %8.1f %8.1f %12d %10d%n",
                name, totalSeconds, requests / totalSeconds,
                percentile(latenciesNanos, 50), percentile(latenciesNanos, 95), percentile(latenciesNanos, 99),
                peakThreads, sampler.maxUsedMb());
        }
    }

    /**
     * Надсилає {@code count} запитів паралельно та чекає на завершення всіх.
     *
     * @param latenciesNanos масив для затримок кожного запиту або {@code null} для прогріву
     */
    private static void drive(AbstractFlightHotelAggregator aggregator, int count, long[] latenciesNanos) {
        SearchQuery query = new SearchQuery("KBP", "LHR", LocalDate.now().plusDays(30));
        try(ExecutorService clients = Executors.newVirtualThreadPerTaskExecutor()) {
            for(int i = 0; i < count; i++) {
                int index = i;
                clients.execute(() -> {
                    long begin = System.nanoTime();
                    aggregator.aggregateOffers(query);
                    if(latenciesNanos != null) latenciesNanos[index] = System.nanoTime() - begin;
                });
            }
        }
    }

    /**
     * Перцентиль за методом найближчого рангу.
     *
     * @param sortedNanos відсортовані затримки, нс
     * @param percent     перцентиль у відсотках (0-100)
     * @return значення в мілісекундах
     */
    private static double percentile(long[] sortedNanos, double percent) {
        int index = (int) Math.ceil(percent / 100.0 * sortedNanos.length) - 1;
        return sortedNanos[Math.max(index, 0)] / 1e6;
    }

    /** Використаний heap у МБ за формулою із завдання. */
    private static long usedHeapMb() {
        Runtime runtime = Runtime.getRuntime();
        return (runtime.totalMemory() - runtime.freeMemory()) / BYTES_IN_MB;
    }

    /** Фоновий семплер, що запам'ятовує пік використання heap. */
    private static final class HeapSampler extends Thread {
        private volatile boolean running = true;
        private volatile long maxUsedMb = usedHeapMb();

        HeapSampler() {
            setDaemon(true);
        }

        @Override
        public void run() {
            while(running) {
                maxUsedMb = Math.max(maxUsedMb, usedHeapMb());
                try {
                    Thread.sleep(20);
                } catch(InterruptedException e) {
                    return;
                }
            }
        }

        void finish() {
            running = false;
            maxUsedMb = Math.max(maxUsedMb, usedHeapMb());
        }

        long maxUsedMb() {
            return maxUsedMb;
        }
    }
}
