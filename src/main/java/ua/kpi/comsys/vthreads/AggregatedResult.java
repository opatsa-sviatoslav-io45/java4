package ua.kpi.comsys.vthreads;

import java.util.List;

/**
 * Підсумок агрегації пропозицій від усіх успішних провайдерів.
 *
 * @param traceId         ідентифікатор транзакції формату {@code TRACE-FLIGHT-<UUID>}
 * @param query           оригінальний запит
 * @param offers          об'єднаний список пропозицій (порожній, якщо всі провайдери зазнали збою)
 * @param executionTimeMs час виконання агрегації в мілісекундах
 * @author Sviatoslav Opatsa
 */
public record AggregatedResult(
    String traceId,
    SearchQuery query,
    List<TravelOffer> offers,
    long executionTimeMs
) {}
