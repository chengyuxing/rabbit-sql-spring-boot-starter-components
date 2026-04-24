package com.github.chengyuxing.sql.spring.components.cache;

import com.github.chengyuxing.common.util.StringUtils;
import com.github.chengyuxing.sql.XQLFileManager;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.TimeUnit;

public class CacheUtils {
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
