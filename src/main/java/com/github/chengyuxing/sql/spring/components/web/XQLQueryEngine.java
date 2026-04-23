package com.github.chengyuxing.sql.spring.components.web;

import com.github.chengyuxing.sql.Baki;
import com.github.chengyuxing.sql.plugins.QueryExecutor;

import java.util.HashMap;
import java.util.Map;

public abstract class XQLQueryEngine<T> {
    private final Baki baki;

    public XQLQueryEngine(Baki baki) {
        this.baki = baki;
    }

    protected abstract Map<String, Object> globalParams();

    protected abstract T postProcess(Object result);

    protected abstract void validate(String sql, Map<String, Object> params);

    protected Object execute(String type, QueryExecutor qe) {
        switch (type) {
            case "list":
                return qe.rows();
            case "first":
                return qe.findFirstRow();
            case "page":
                // FIXME 这里应该可以加个判断是否存在 count 查询语句
                return qe.pageable().collect();
            default:
                throw new UnsupportedOperationException(type);
        }
    }

    public T doQuery(String type, String sql, Map<String, Object> params) {
        validate(sql, params);

        Map<String, Object> args = new HashMap<>(globalParams());
        args.putAll(params);

        QueryExecutor qe = baki.query("&" + sql).args(args);

        Object result = execute(type, qe);

        return postProcess(result);
    }
}
