package ua.kpi.comsys.vthreads;

import java.time.LocalDate;
import java.util.regex.Pattern;

/**
 * Сувора валідація {@link SearchQuery}.
 *
 * @author Sviatoslav Opatsa
 */
public final class SearchQueryValidator {

    /** IATA-код: рівно 3 великі латинські літери. */
    private static final Pattern IATA = Pattern.compile("^[A-Z]{3}$");

    private SearchQueryValidator() {
    }

    /**
     * Перевіряє запит за правилами матриці валідації.
     *
     * <p>Дата вважається коректною, якщо вона в діапазоні від
     * {@code LocalDate.now()} до {@code LocalDate.now().plusYears(1)} включно.
     *
     * @param query запит для перевірки
     * @throws IllegalArgumentException якщо {@code query} дорівнює {@code null},
     *                                  IATA-код некоректний, {@code destination} збігається
     *                                  з {@code origin} або дата поза допустимим діапазоном
     */
    public static void validate(SearchQuery query) {
        if(query == null) throw new IllegalArgumentException("query can't be null");
        if(query.origin() == null || !IATA.matcher(query.origin()).matches()) {
            throw new IllegalArgumentException("origin must be a 3-letter uppercase IATA code");
        }
        if(query.destination() == null || !IATA.matcher(query.destination()).matches()) {
            throw new IllegalArgumentException("destination must be a 3-letter uppercase IATA code");
        }
        if(query.origin().equals(query.destination())) {
            throw new IllegalArgumentException("destination must differ from origin");
        }
        if(query.date() == null) throw new IllegalArgumentException("date can't be null");

        LocalDate today = LocalDate.now();
        if(query.date().isBefore(today) || query.date().isAfter(today.plusYears(1))) {
            throw new IllegalArgumentException("date must be within the next year");
        }
    }
}
