package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Сучасна модель: віртуальний потік на кожен виклик провайдера
 * ({@link Executors#newVirtualThreadPerTaskExecutor()}).
 *
 * <p>Блокуючий {@code sleep} лише паркує віртуальний потік і не займає
 * платформний потік ОС, тому кількість одночасних викликів не обмежена пулом.
 *
 * @author Sviatoslav Opatsa
 */
public class VirtualThreadFlightHotelAggregator extends AbstractFlightHotelAggregator {

    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    /** Створює агрегатор зі стандартними провайдерами. */
    public VirtualThreadFlightHotelAggregator() {
        super(defaultProviders());
    }

    /**
     * Створює агрегатор із заданими провайдерами.
     *
     * @param providers список провайдерів
     * @throws IllegalArgumentException якщо список дорівнює {@code null} або порожній
     */
    public VirtualThreadFlightHotelAggregator(List<TravelProvider> providers) {
        super(providers);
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
        executor.close();
    }
}
