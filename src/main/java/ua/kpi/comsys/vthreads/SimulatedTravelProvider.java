package ua.kpi.comsys.vthreads;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Імітація провайдера: блокуючий мережевий I/O через {@link Thread#sleep(long)}
 * та випадкові збої.
 *
 * <p>За замовчуванням затримка становить 200-800 мс, а ймовірність збою 15%.
 * Збій імітується вже після затримки, як справжній таймаут.
 *
 * @author Sviatoslav Opatsa
 */
public class SimulatedTravelProvider implements TravelProvider {

    /** Мінімальна затримка за замовчуванням, мс. */
    public static final long DEFAULT_MIN_DELAY_MS = 200;
    /** Максимальна затримка за замовчуванням, мс. */
    public static final long DEFAULT_MAX_DELAY_MS = 800;
    /** Ймовірність збою за замовчуванням. */
    public static final double DEFAULT_FAILURE_PROBABILITY = 0.15;

    private final String name;
    private final long minDelayMs;
    private final long maxDelayMs;
    private final double failureProbability;

    /**
     * Створює провайдера з параметрами за замовчуванням.
     *
     * @param name назва провайдера
     * @throws IllegalArgumentException якщо {@code name} дорівнює {@code null} або порожня
     */
    public SimulatedTravelProvider(String name) {
        this(name, DEFAULT_MIN_DELAY_MS, DEFAULT_MAX_DELAY_MS, DEFAULT_FAILURE_PROBABILITY);
    }

    /**
     * Створює провайдера з налаштовуваними параметрами (зручно для тестів).
     *
     * @param name               назва провайдера
     * @param minDelayMs         мінімальна затримка, мс, не менше 0
     * @param maxDelayMs         максимальна затримка, мс, не менше {@code minDelayMs}
     * @param failureProbability ймовірність збою в діапазоні [0.0, 1.0]
     * @throws IllegalArgumentException якщо будь-який параметр некоректний
     */
    public SimulatedTravelProvider(String name, long minDelayMs, long maxDelayMs, double failureProbability) {
        if(name == null || name.isBlank()) throw new IllegalArgumentException("name can't be null or blank");
        if(minDelayMs < 0 || maxDelayMs < minDelayMs) throw new IllegalArgumentException("invalid delay range");
        if(failureProbability < 0.0 || failureProbability > 1.0) {
            throw new IllegalArgumentException("failureProbability must be in [0.0, 1.0]");
        }
        this.name = name;
        this.minDelayMs = minDelayMs;
        this.maxDelayMs = maxDelayMs;
        this.failureProbability = failureProbability;
    }

    /**
     * Імітує запит: затримка, можливий збій, генерація 1-3 пропозицій.
     *
     * @param query пошуковий запит
     * @return згенеровані пропозиції з ціною в [50.00, 2500.00] та рейтингом в [1.0, 5.0]
     * @throws RuntimeException {@code "Provider timeout"} з ймовірністю збою
     * @throws IllegalStateException якщо потік перервано під час очікування
     */
    @Override
    public List<TravelOffer> search(SearchQuery query) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        try {
            Thread.sleep(random.nextLong(minDelayMs, maxDelayMs + 1));
        } catch(InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Provider interrupted", e);
        }
        if(random.nextDouble() < failureProbability) {
            throw new RuntimeException("Provider timeout");
        }

        int count = random.nextInt(1, 4);
        List<TravelOffer> offers = new ArrayList<>(count);
        for(int i = 0; i < count; i++) {
            // Ціна в центах: 5000..250000 -> 50.00..2500.00
            BigDecimal price = BigDecimal.valueOf(random.nextLong(5_000, 250_001), 2);
            // Рейтинг з одним знаком після коми в [1.0, 5.0]
            double rating = random.nextInt(10, 51) / 10.0;
            String details = query.origin() + " -> " + query.destination() + " on " + query.date();
            offers.add(new TravelOffer(name, price, rating, details));
        }
        return offers;
    }
}
