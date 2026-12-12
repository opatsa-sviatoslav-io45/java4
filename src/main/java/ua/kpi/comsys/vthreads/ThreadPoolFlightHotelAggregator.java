package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Класична модель: фіксований {@link ThreadPoolExecutor} на платформних потоках ОС.
 *
 * <p>Кожен блокуючий {@code sleep} займає потік пулу, тож за високого
 * навантаження запити чекають у черзі.
 *
 * @author Sviatoslav Opatsa
 */
public class ThreadPoolFlightHotelAggregator extends AbstractFlightHotelAggregator {

    /** Розмір пулу за замовчуванням. */
    public static final int DEFAULT_POOL_SIZE = 10;

    private final ThreadPoolExecutor executor;

    /** Створює агрегатор із пулом на 10 потоків та стандартними провайдерами. */
    public ThreadPoolFlightHotelAggregator() {
        this(DEFAULT_POOL_SIZE, defaultProviders());
    }

    /**
     * Створює агрегатор із пулом заданого розміру.
     *
     * @param poolSize  кількість потоків пулу, більше 0
     * @param providers список провайдерів
     * @throws IllegalArgumentException якщо {@code poolSize} не додатний або список некоректний
     */
    public ThreadPoolFlightHotelAggregator(int poolSize, List<TravelProvider> providers) {
        super(providers);
        if(poolSize <= 0) throw new IllegalArgumentException("poolSize must be positive");
        this.executor = new ThreadPoolExecutor(
            poolSize, poolSize, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>());
    }

    @Override
    protected List<TravelOffer> fetchOffers(SearchQuery query) {
        List<Future<List<TravelOffer>>> futures = providers.stream()
            .map(provider -> executor.submit(() -> provider.search(query)))
            .toList();
        return collectSuccessful(futures);
    }

    @Override
    public void close() {
        executor.shutdown();
    }
}
