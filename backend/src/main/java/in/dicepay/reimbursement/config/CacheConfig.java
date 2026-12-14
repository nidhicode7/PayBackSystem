package in.dicepay.reimbursement.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * Configures Caffeine-based caching for read-heavy operations such as
 * dashboard summaries, analytics, trends, and category breakdowns.
 *
 * <p>Cache entries expire 60 seconds after write (TTL) and the maximum
 * size is capped at 256 entries to bound memory usage.
 *
 * <p>Named caches used throughout the application:
 * <ul>
 *   <li>{@code reportSummary} — dashboard KPI summary</li>
 *   <li>{@code reportAnalytics} — comprehensive analytics</li>
 *   <li>{@code reportTrends} — monthly trend data</li>
 *   <li>{@code reportCategoryBreakdown} — per-category breakdown</li>
 *   <li>{@code reportTopClaimants} — top claimant rankings</li>
 * </ul>
 */
@Configuration
@EnableCaching
public class CacheConfig {

    private static final Logger log = LoggerFactory.getLogger(CacheConfig.class);

    /**
     * Creates a {@link CaffeineCacheManager} with a 60-second TTL and
     * 256 max entries.
     *
     * @return configured Caffeine cache manager
     */
    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager(
                "reportSummary",
                "reportAnalytics",
                "reportTrends",
                "reportCategoryBreakdown",
                "reportTopClaimants"
        );
        Caffeine<Object, Object> caffeineSpec = Objects.requireNonNull(
                Caffeine.newBuilder()
                        .expireAfterWrite(60, TimeUnit.SECONDS)
                        .maximumSize(256)
                        .recordStats());
        manager.setCaffeine(caffeineSpec);
        log.info("Caffeine cache manager initialized — TTL=60s, maxSize=256");
        return manager;
    }
}
