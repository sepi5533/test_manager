package com.testmanager.analyzer.sql;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Minimal XML element with source lines. Children are XNode or String (text/CDATA). */
public final class XNode {
    final String name;
    final Map<String, String> attrs = new LinkedHashMap<>();
    final List<Object> children = new ArrayList<>();
    int beginLine;
    int endLine;

    XNode(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    public String attr(String key) {
        return attrs.get(key);
    }

    /** Children in document order: XNode or String (text / CDATA). */
    public List<Object> children() {
        return java.util.Collections.unmodifiableList(children);
    }

    public Map<String, String> attrs() {
        return java.util.Collections.unmodifiableMap(attrs);
    }

    public List<XNode> elements() {
        List<XNode> list = new ArrayList<>();
        for (Object c : children) {
            if (c instanceof XNode x) {
                list.add(x);
            }
        }
        return list;
    }

    public int beginLine() {
        return beginLine;
    }

    public int endLine() {
        return endLine;
    }
}
