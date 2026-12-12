package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Асинхронна модель: ланцюжки {@link CompletableFuture} із комбінуванням
 * через {@link CompletableFuture#allOf(CompletableFuture[])}.
 *
 * <p>Завдання виконуються на власному фіксованому пулі, а не на
 * {@code ForkJoinPool.commonPool()}, бо блокуючий {@code sleep} швидко
 * вичерпав би його потоки.
 *
 * @author Sviatoslav Opatsa
 */
public class CompletableFutureFlightHotelAggregator extends AbstractFlightHotelAggregator {

    /** Розмір пулу за замовчуванням. */
    public static final int DEFAULT_POOL_SIZE = 10;

    private final ThreadPoolExecutor executor;

    /** Створює агрегатор із пулом на 10 потоків та стандартними провайдерами. */
    public CompletableFutureFlightHotelAggregator() {
        this(DEFAULT_POOL_SIZE, defaultProviders());
    }

    /**
     * Створює агрегатор із пулом заданого розміру.
     *
     * @param poolSize  кількість потоків пулу, більше 0
     * @param providers список провайдерів
     * @throws IllegalArgumentException якщо {@code poolSize} не додатний або список некоректний
     */
    public CompletableFutureFlightHotelAggregator(int poolSize, List<TravelProvider> providers) {
        super(providers);
        if(poolSize <= 0) throw new IllegalArgumentException("poolSize must be positive");
        this.executor = new ThreadPoolExecutor(
            poolSize, poolSize, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>());
    }

    @Override
    protected List<TravelOffer> fetchOffers(SearchQuery query) {
        List<CompletableFuture<List<TravelOffer>>> futures = providers.stream()
            .map(provider -> CompletableFuture
                .supplyAsync(() -> provider.search(query), executor)
                // Збій провайдера перетворюється на порожній список.
                .exceptionally(error -> List.<TravelOffer>of()))
            .toList();

        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
            .thenApply(done -> futures.stream()
                .flatMap(future -> future.join().stream())
                .toList())
            .join();
    }

    @Override
    public void close() {
        executor.shutdown();
    }
}
