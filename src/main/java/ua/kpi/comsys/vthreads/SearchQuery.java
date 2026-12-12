package ua.kpi.comsys.vthreads;

import java.time.LocalDate;

/**
 * Пошуковий запит до агрегатора тарифів.
 *
 * <p>Record не валідує поля сам: сувора валідація виконується
 * сервісом через {@link SearchQueryValidator}.
 *
 * @param origin      IATA-код пункту відправлення (3 великі літери)
 * @param destination IATA-код пункту призначення (3 великі літери, не дорівнює {@code origin})
 * @param date        дата поїздки: від сьогодні до {@code сьогодні + 1 рік}
 * @author Sviatoslav Opatsa
 */
public record SearchQuery(
    String origin,
    String destination,
    LocalDate date
) {}
