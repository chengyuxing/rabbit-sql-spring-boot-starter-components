package com.github.chengyuxing.sql.spring.components.web;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

public abstract class XQLQueryGateway<T> {
    private final XQLQueryEngine<T> xqlQueryEngine;

    public XQLQueryGateway(XQLQueryEngine<T> xqlQueryEngine) {
        this.xqlQueryEngine = xqlQueryEngine;
    }

    @PostMapping("/{type}/{name}")
    public T query(@PathVariable String type, @PathVariable String name, @RequestBody Map<String, Object> params) {
        return this.xqlQueryEngine.doQuery(type, name, params);
    }
}
