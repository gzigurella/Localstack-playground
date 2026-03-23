package com.hr.analytics.salary.infrastructure.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.hr.analytics.salary.domain.model.SalaryStatistics;
import com.hr.analytics.salary.domain.model.SalaryTrend;
import com.hr.analytics.salary.infrastructure.config.AnalyticsProperties;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;

/**
 * Redis cache for salary statistics.
 * Provides caching with TTL support and graceful degradation on failures.
 */
@ApplicationScoped
public class RedisStatisticsCache {

    private static final Logger LOG = LoggerFactory.getLogger(RedisStatisticsCache.class);
    private static final String STATS_PREFIX = "stats:";
    private static final String TREND_PREFIX = "trend:";

    private final AnalyticsProperties properties;
    private final ObjectMapper objectMapper;

    private JedisPool jedisPool;

    @Inject
    public RedisStatisticsCache(AnalyticsProperties properties) {
        this.properties = properties;
        this.objectMapper = createObjectMapper();
    }

    @PostConstruct
    public void init() {
        LOG.info("Initializing Redis connection pool: {}:{}", 
                properties.getRedisHost(), properties.getRedisPort());

        JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMaxTotal(properties.getRedisPoolSize());
        poolConfig.setMaxIdle(properties.getRedisPoolSize() / 2);
        poolConfig.setMinIdle(1);
        poolConfig.setTestOnBorrow(true);
        poolConfig.setTestWhileIdle(true);

        jedisPool = new JedisPool(
                poolConfig,
                properties.getRedisHost(),
                properties.getRedisPort(),
                2000, // timeout
                properties.getRedisPassword()
        );

        LOG.info("Redis connection pool initialized");
    }

    @PreDestroy
    public void destroy() {
        if (jedisPool != null && !jedisPool.isClosed()) {
            LOG.info("Closing Redis connection pool");
            jedisPool.close();
        }
    }

    /**
     * Get statistics from cache.
     *
     * @param key The cache key
     * @return Optional containing statistics if found
     */
    public Optional<SalaryStatistics> get(String key) {
        if (jedisPool == null) {
            LOG.warn("Redis pool not initialized");
            return Optional.empty();
        }

        String fullKey = STATS_PREFIX + key;

        try (Jedis jedis = jedisPool.getResource()) {
            String json = jedis.get(fullKey);
            if (json == null || json.isBlank()) {
                return Optional.empty();
            }

            SalaryStatistics stats = objectMapper.readValue(json, SalaryStatistics.class);
            LOG.debug("Cache hit for key: {}", fullKey);
            return Optional.of(stats);

        } catch (JsonProcessingException e) {
            LOG.error("Failed to deserialize statistics for key: {}", fullKey, e);
            return Optional.empty();
        } catch (Exception e) {
            LOG.warn("Redis get failed for key: {}, error: {}", fullKey, e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Put statistics into cache with default TTL.
     *
     * @param key   The cache key
     * @param stats The statistics to cache
     */
    public void put(String key, SalaryStatistics stats) {
        put(key, stats, properties.getCacheTtl());
    }

    /**
     * Put statistics into cache with custom TTL.
     *
     * @param key   The cache key
     * @param stats The statistics to cache
     * @param ttl   Time to live
     */
    public void put(String key, SalaryStatistics stats, Duration ttl) {
        if (jedisPool == null || stats == null) {
            return;
        }

        String fullKey = STATS_PREFIX + key;

        try (Jedis jedis = jedisPool.getResource()) {
            String json = objectMapper.writeValueAsString(stats);
            jedis.setex(fullKey, (int) ttl.getSeconds(), json);
            LOG.debug("Cached statistics for key: {}, ttl: {}s", fullKey, ttl.getSeconds());

        } catch (JsonProcessingException e) {
            LOG.error("Failed to serialize statistics for key: {}", fullKey, e);
        } catch (Exception e) {
            LOG.warn("Redis put failed for key: {}, error: {}", fullKey, e.getMessage());
        }
    }

    /**
     * Get trend from cache.
     *
     * @param key The cache key
     * @return Optional containing trend if found
     */
    public Optional<SalaryTrend> getTrend(String key) {
        if (jedisPool == null) {
            return Optional.empty();
        }

        String fullKey = TREND_PREFIX + key;

        try (Jedis jedis = jedisPool.getResource()) {
            String json = jedis.get(fullKey);
            if (json == null || json.isBlank()) {
                return Optional.empty();
            }

            SalaryTrend trend = objectMapper.readValue(json, SalaryTrend.class);
            LOG.debug("Cache hit for trend key: {}", fullKey);
            return Optional.of(trend);

        } catch (JsonProcessingException e) {
            LOG.error("Failed to deserialize trend for key: {}", fullKey, e);
            return Optional.empty();
        } catch (Exception e) {
            LOG.warn("Redis get failed for trend key: {}, error: {}", fullKey, e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Put trend into cache.
     *
     * @param key   The cache key
     * @param trend The trend to cache
     */
    public void putTrend(String key, SalaryTrend trend) {
        if (jedisPool == null || trend == null) {
            return;
        }

        String fullKey = TREND_PREFIX + key;
        Duration ttl = properties.getCacheTtl().multipliedBy(3); // Trends cached longer

        try (Jedis jedis = jedisPool.getResource()) {
            String json = objectMapper.writeValueAsString(trend);
            jedis.setex(fullKey, (int) ttl.getSeconds(), json);
            LOG.debug("Cached trend for key: {}, ttl: {}s", fullKey, ttl.getSeconds());

        } catch (JsonProcessingException e) {
            LOG.error("Failed to serialize trend for key: {}", fullKey, e);
        } catch (Exception e) {
            LOG.warn("Redis put failed for trend key: {}, error: {}", fullKey, e.getMessage());
        }
    }

    /**
     * Invalidate a specific cache entry.
     *
     * @param key The cache key to invalidate
     */
    public void invalidate(String key) {
        if (jedisPool == null) {
            return;
        }

        String fullKey = STATS_PREFIX + key;

        try (Jedis jedis = jedisPool.getResource()) {
            jedis.del(fullKey);
            LOG.debug("Invalidated cache key: {}", fullKey);
        } catch (Exception e) {
            LOG.warn("Redis delete failed for key: {}, error: {}", fullKey, e.getMessage());
        }
    }

    /**
     * Invalidate cache entries matching a pattern.
     *
     * @param pattern The pattern to match (e.g., "department:*")
     */
    public void invalidatePattern(String pattern) {
        if (jedisPool == null) {
            return;
        }

        String fullPattern = STATS_PREFIX + pattern;

        try (Jedis jedis = jedisPool.getResource()) {
            ScanParams params = new ScanParams().match(fullPattern).count(100);
            String cursor = "0";
            int deletedCount = 0;

            do {
                ScanResult<String> result = jedis.scan(cursor, params);
                Set<String> keys = Set.copyOf(result.getResult());

                if (!keys.isEmpty()) {
                    jedis.del(keys.toArray(new String[0]));
                    deletedCount += keys.size();
                }

                cursor = result.getCursor();
            } while (!cursor.equals("0"));

            LOG.debug("Invalidated {} cache entries matching pattern: {}", deletedCount, pattern);

        } catch (Exception e) {
            LOG.warn("Redis pattern delete failed for pattern: {}, error: {}", pattern, e.getMessage());
        }
    }

    /**
     * Check if Redis is healthy.
     *
     * @return true if Redis is responding
     */
    public boolean isHealthy() {
        if (jedisPool == null) {
            return false;
        }

        try (Jedis jedis = jedisPool.getResource()) {
            String response = jedis.ping();
            return "PONG".equalsIgnoreCase(response);
        } catch (Exception e) {
            LOG.warn("Redis health check failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Create configured ObjectMapper.
     */
    private ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }
}
