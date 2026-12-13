package com.testmanager.analyzer.frontend.menu;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.source.CharsetDetector;

/**
 * Menu CSV (design 4, MENU_SOURCE=FILE): the 표1 column layout or TB_FE_MENU column names, UTF-8
 * (BOM allowed) or MS949, comma or tab separated, quoted fields with commas and line breaks.
 */
public class FileMenuSource implements MenuSource {

    private final Path file;
    private final Charset fallback;

    public FileMenuSource(Path file, Charset fallback) {
        this.file = file;
        this.fallback = fallback;
    }

    @Override
    public String kind() {
        return "FILE";
    }

    @Override
    public List<MenuFact> load(IssueCollector issues) {
        List<MenuFact> out = new ArrayList<>();
        if (file == null || !Files.isRegularFile(file)) {
            issues.warn(ErrorCode.SRC_001, "메뉴 파일 없음: " + file, null, null, null);
            return out;
        }
        try {
            String text = CharsetDetector.decode(Files.readAllBytes(file), fallback).text();
            return parse(text, file.getFileName().toString());
        } catch (IOException e) {
            issues.error(ErrorCode.SRC_001, "메뉴 파일 읽기 실패: " + e.getMessage(), null, null, null);
            return out;
        }
    }

    /** Parses CSV text (also used by the upload API to validate before storing). */
    public static List<MenuFact> parse(String text, String ref) {
        List<List<String>> rows = csv(text.replace("﻿", ""));
        List<MenuFact> out = new ArrayList<>();
        if (rows.isEmpty()) {
            return out;
        }
        List<String> header = rows.get(0);
        List<String> cols = header.stream().map(MenuColumns::column).toList();
        for (int i = 1; i < rows.size(); i++) {
            List<String> r = rows.get(i);
            Map<String, String> m = new LinkedHashMap<>();
            for (int c = 0; c < cols.size() && c < r.size(); c++) {
                if (cols.get(c) != null) {
                    m.putIfAbsent(cols.get(c), r.get(c));
                }
            }
            MenuFact f = MenuColumns.toMenu(m, "FILE", ref);
            if (f != null) {
                if (f.getSourceRowNo() == null) {
                    f.setSourceRowNo(i); // original order = data row number
                }
                out.add(f);
            }
        }
        return MenuTree.complete(out);
    }

    public static List<List<String>> csv(String text) {
        char sep = text.lines().findFirst().map(l -> l.chars().filter(ch -> ch == '\t').count()
                > l.chars().filter(ch -> ch == ',').count() ? '\t' : ',').orElse(',');
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    cell.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == sep) {
                row.add(cell.toString().trim());
                cell.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                row.add(cell.toString().trim());
                cell.setLength(0);
                if (row.stream().anyMatch(s -> !s.isEmpty())) {
                    rows.add(row);
                }
                row = new ArrayList<>();
            } else {
                cell.append(c);
            }
        }
        row.add(cell.toString().trim());
        if (row.stream().anyMatch(s -> !s.isEmpty())) {
            rows.add(row);
        }
        return rows;
    }
}
