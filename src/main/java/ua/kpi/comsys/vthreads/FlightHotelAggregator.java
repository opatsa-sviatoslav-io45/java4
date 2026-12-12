package ua.kpi.comsys.vthreads;

/**
 * Сервіс агрегації тарифів авіаперельотів та готелів.
 *
 * @author Sviatoslav Opatsa
 */
public interface FlightHotelAggregator {

    /**
     * Опитує провайдерів паралельно та об'єднує успішні відповіді.
     *
     * @param query пошуковий запит
     * @return результат агрегації
     * @throws IllegalArgumentException якщо {@code query} дорівнює {@code null}
     *                                  або містить некоректні поля
     */
    AggregatedResult aggregateOffers(SearchQuery query);
}
