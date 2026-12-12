package ua.kpi.comsys.vthreads;

import java.util.List;

/**
 * Зовнішній провайдер пропозицій (SkyScanner, Booking, Expedia тощо).
 *
 * @author Sviatoslav Opatsa
 */
@FunctionalInterface
public interface TravelProvider {

    /**
     * Виконує блокуючий пошук пропозицій.
     *
     * @param query коректний пошуковий запит
     * @return список пропозицій провайдера
     * @throws RuntimeException якщо провайдер зазнав збою
     */
    List<TravelOffer> search(SearchQuery query);
}
