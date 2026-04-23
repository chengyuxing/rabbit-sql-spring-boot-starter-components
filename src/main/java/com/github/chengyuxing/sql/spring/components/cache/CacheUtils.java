package com.github.chengyuxing.sql.spring.components.cache;

import com.github.chengyuxing.common.util.StringUtils;
import com.github.chengyuxing.sql.XQLFileManager;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.TimeUnit;

public class CacheUtils {
    /**
     * Create cache entry by XQL metadata property {@code -- @cache softTimeout,hardTimeout}, e.g.
     * <blockquote><pre>
     *     -- @cache 1m,5m
     * </pre></blockquote>
     *
     * @param xqlFileManager XQLFileManager
     * @param sqlRef         SQL reference name
     * @return cache entry object
     */
    public static @NotNull CacheEntry createCacheEntryByXQLMetadata(@NotNull XQLFileManager xqlFileManager, @NotNull String sqlRef) {
        CacheEntry entry = new CacheEntry();

        String sqlName = sqlRef.substring(1);

        if (xqlFileManager.contains(sqlName)) {
            XQLFileManager.Sql sql = xqlFileManager.getSqlObject(sqlName);
            Map<String, String> metadata = sql.getMetadata();
            String[] p = metadata.get("cache").split(",");
            entry.setSoftTimeout(TimeUnit.SECONDS.toMillis(Integer.parseInt(p[0])));
            entry.setHardTimeout(TimeUnit.SECONDS.toMillis(Integer.parseInt(p[1])));
        }

        return entry;
    }

    /**
     * Generate unique key for cache.
     *
     * @param sql  SQL name or SQL reference
     * @param args args
     * @return unique key
     */
    public static @NotNull String genUniqueKey(@NotNull String sql, Map<String, ?> args) {
        String argsStr = "";
        if (args != null && !args.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            args.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(e -> sb.append(e.getKey()).append("=").append(e.getValue()));
            argsStr = "@" + StringUtils.hash(sb.toString(), "MD5");
        }
        if (sql.startsWith("&")) {
            return sql + argsStr;
        }
        return StringUtils.hash(sql, "MD5") + argsStr;
    }
}
