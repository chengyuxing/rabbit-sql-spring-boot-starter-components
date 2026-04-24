package com.github.chengyuxing.sql.spring.components.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import com.github.chengyuxing.common.DataRow;
import com.github.chengyuxing.sql.plugins.QueryCacheManager;
import org.checkerframework.checker.index.qual.NonNegative;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A simple implementation of a memory version of the query cache manager.
 */
public abstract class AbstractMemoryQueryCacheManager implements QueryCacheManager {
    private final ExecutorService refreshPool = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "Rabbit-SQL Query Cache Refresh Thread");
        thread.setDaemon(true);
        return thread;
    });
    private final Map<String, Object> locks = new ConcurrentHashMap<>();
    private final Cache<String, CacheEntry> cache = Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfter(new Expiry<String, CacheEntry>() {
                @Override
                public long expireAfterCreate(@NotNull String key, @NotNull CacheEntry value, long currentTime) {
                    return TimeUnit.MILLISECONDS.toNanos(value.hardExpireAt);
                }

                @Override
                public long expireAfterUpdate(@NotNull String key, @NotNull CacheEntry value, long currentTime, @NonNegative long currentDuration) {
                    return currentDuration;
                }

                @Override
                public long expireAfterRead(@NotNull String key, @NotNull CacheEntry value, long currentTime, @NonNegative long currentDuration) {
                    return currentDuration;
                }
            })
            .build();

    /**
     * Create cache entry object.
     *
     * @param sql SQL or reference
     * @return cache entry object
     */
    protected abstract @NotNull CacheEntry createCacheEntry(String sql);

    protected Cache<String, CacheEntry> getCache() {
        return cache;
    }

    @Override
    public @NotNull Stream<DataRow> get(@NotNull String sql, Map<String, ?> args, @NotNull RawQueryProvider provider) {
        String key = CacheUtils.genUniqueKey(sql, args);
        long now = System.currentTimeMillis();
        CacheEntry entry = cache.getIfPresent(key);
        if (entry == null || now >= entry.hardExpireAt) {
            List<DataRow> result = new ArrayList<>();
            return provider.query()
                    .peek(result::add)
                    .onClose(() -> saveEntry(sql, key, result));
        }
        if (now < entry.softExpireAt) {
            return entry.value.stream();
        }
        asyncRefresh(sql, args, provider);
        return entry.value.stream();
    }

    protected void asyncRefresh(@NotNull String sql, Map<String, ?> args, @NotNull RawQueryProvider provider) {
        String key = CacheUtils.genUniqueKey(sql, args);
        String lockKey = "rabbit-sql-lock:" + key;
        Object lock = locks.computeIfAbsent(key, k -> new Object());
        if (!locks.replace(key, lock, lock)) {
            return;
        }
        refreshPool.execute(() -> {
            // Double check to prevent breakdown
            CacheEntry entry = cache.getIfPresent(key);
            // If the cache has not yet expired, then cancel the query request
            if (entry != null && System.currentTimeMillis() < entry.softExpireAt) {
                return;
            }
            try (Stream<DataRow> s = provider.query()) {
                List<DataRow> result = s.collect(Collectors.toList());
                saveEntry(sql, key, result);
            } finally {
                // release the lock
                locks.remove(key);
            }
        });
    }

    protected void saveEntry(@NotNull String sql, @NotNull String key, List<DataRow> value) {
        CacheEntry entry = createCacheEntry(sql);
        entry.value = value;
        cache.put(key, entry);
    }
}
