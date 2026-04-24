package com.github.chengyuxing.sql.spring.components;

import com.github.chengyuxing.sql.BakiDao;
import com.github.chengyuxing.sql.XQLFileManager;
import com.github.chengyuxing.sql.plugins.QueryExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * XQL based generic query engine for the sql-is-business model.
 *
 * @param <T> result type
 */
public abstract class XQLQueryEngine<T> {
    private static final Logger log = LoggerFactory.getLogger(XQLQueryEngine.class);

    private static final String[] COUNT_QUERY_SUFFIX = new String[]{"Count", "-count", "_count"};
    private final BakiDao baki;
    private final XQLFileManager xqlFileManager;

    public XQLQueryEngine(BakiDao baki) {
        this.baki = baki;
        this.xqlFileManager = baki.getXqlFileManager();
    }

    /**
     * Global query params will be prepended to your params of each request.
     *
     * @return global params
     */
    protected abstract Map<String, Object> globalParams();

    /**
     * Do something for the query result and wrapped to the another type.
     * <p>
     * Result types:{@code List<DataRow>}, {@code DataRow}, {@code PagedResource<DataRow>}
     *
     * @param result query result
     * @return new result
     */
    protected abstract T postProcess(Object result);

    /**
     * Validates the sql and params, throws the exception to reject the query request, e.g.
     *
     * <ul>
     *     <li>SQL name must be starts with {@code query, get} ...</li>
     *     <li>Params {@code page} and {@code size} of the page query must in the limited range</li>
     * </ul>
     *
     * @param sql    sql
     * @param params params
     */
    protected abstract void validate(String sql, Map<String, Object> params);

    /**
     * Execute query by the type.
     *
     * @param sql  SQL name
     * @param type query type
     * @param args args
     * @return query result
     */
    protected Object execute(String sql, QueryType type, Map<String, Object> args) {
        QueryExecutor qe = baki.query("&" + sql).args(args);
        switch (type) {
            case list:
                return qe.rows();
            case first:
                return qe.findFirstRow();
            case page:
                String countQuery = null;
                for (String suffix : COUNT_QUERY_SUFFIX) {
                    String name = sql + suffix;
                    if (xqlFileManager.contains(name)) {
                        countQuery = "&" + name;
                        log.debug("Count query {} of {} detected.", name, sql);
                        break;
                    }
                }
                return qe.pageable().count(countQuery).collect();
            default:
                throw new UnsupportedOperationException(type.name());
        }
    }

    /**
     * Core query operator.
     *
     * @param type   query type
     * @param sql    SQL name
     * @param params params
     * @return query result
     */
    public T doQuery(QueryType type, String sql, Map<String, Object> params) {
        validate(sql, params);

        Map<String, Object> args = new HashMap<>(globalParams());
        args.putAll(params);

        Object result = execute(sql, type, args);

        return postProcess(result);
    }

    public enum QueryType {
        list, first, page
    }
}
