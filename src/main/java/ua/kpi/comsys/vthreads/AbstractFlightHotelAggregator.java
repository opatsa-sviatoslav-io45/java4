package ua.kpi.comsys.vthreads;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

/**
 * Спільна частина трьох реалізацій агрегатора: валідація, вимірювання часу
 * та формування {@link AggregatedResult}. Підклас визначає лише модель
 * конкурентності в {@link #fetchOffers(SearchQuery)}.
 *
 * @author Sviatoslav Opatsa
 */
public abstract class AbstractFlightHotelAggregator implements FlightHotelAggregator, AutoCloseable {

    /** Провайдери, яких опитує агрегатор (незмінний список). */
    protected final List<TravelProvider> providers;

    /**
     * Зберігає незмінну копію списку провайдерів.
     *
     * @param providers непорожній список провайдерів
     * @throws IllegalArgumentException якщо {@code providers} дорівнює {@code null} або порожній
     */
    protected AbstractFlightHotelAggregator(List<TravelProvider> providers) {
        if(providers == null) throw new IllegalArgumentException("providers can't be null");
        if(providers.isEmpty()) throw new IllegalArgumentException("providers can't be empty");
        this.providers = List.copyOf(providers);
    }

    /**
     * Створює трьох імітованих провайдерів: SkyScanner, Booking та Expedia.
     *
     * @return список провайдерів із параметрами за замовчуванням
     */
    protected static List<TravelProvider> defaultProviders() {
        return List.of(
            new SimulatedTravelProvider("SkyScanner"),
            new SimulatedTravelProvider("Booking"),
            new SimulatedTravelProvider("Expedia"));
    }

    /**
     * {@inheritDoc}
     *
     * <p>Провайдери, що завершилися збоєм, ігноруються.
     */
    @Override
    public final AggregatedResult aggregateOffers(SearchQuery query) {
        SearchQueryValidator.validate(query);
        long start = System.nanoTime();
        List<TravelOffer> offers = fetchOffers(query);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        return new AggregatedResult("TRACE-FLIGHT-" + UUID.randomUUID(), query, List.copyOf(offers), elapsedMs);
    }

    /**
     * Паралельно опитує всіх провайдерів та об'єднує успішні відповіді.
     *
     * @param query коректний запит
     * @return об'єднаний список пропозицій успішних провайдерів
     */
    protected abstract List<TravelOffer> fetchOffers(SearchQuery query);

    /**
     * Очікує на завершення завдань і збирає результати успішних.
     *
     * @param futures завдання, по одному на провайдера
     * @return об'єднаний список пропозицій
     * @throws IllegalStateException якщо потік перервано під час очікування
     */
    protected static List<TravelOffer> collectSuccessful(List<Future<List<TravelOffer>>> futures) {
        List<TravelOffer> offers = new ArrayList<>();
        for(Future<List<TravelOffer>> future : futures) {
            try {
                offers.addAll(future.get());
            } catch(ExecutionException e) {
                // Збій провайдера: його результат ігнорується.
            } catch(InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Aggregation interrupted", e);
            }
        }
        return offers;
    }

    /** Звільняє ресурси (пул потоків). */
    @Override
    public abstract void close();
}
