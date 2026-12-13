package com.testmanager.analyzer.userflow;

import java.util.Objects;

import com.testmanager.analyzer.common.HashUtil;

/** Small value helpers shared by the userflow services. */
final class Uf {

    private Uf() {
    }

    /** blank → null, otherwise stripped */
    static String norm(String s) {
        if (s == null) {
            return null;
        }
        String t = s.strip();
        return t.isEmpty() ? null : t;
    }

    static boolean same(String a, String b) {
        return Objects.equals(norm(a), norm(b));
    }

    static String yn(String s) {
        return "Y".equalsIgnoreCase(s == null ? null : s.strip()) ? "Y" : "N";
    }

    static String hashOrNull(String s) {
        return s == null ? null : HashUtil.sha256Hex(s);
    }

    static int num(Object o) {
        return ((Number) o).intValue();
    }

    static Integer numOrNull(Object o) {
        return o == null ? null : ((Number) o).intValue();
    }

    static Long longOrNull(Object o) {
        return o == null ? null : ((Number) o).longValue();
    }

    static String cut(String s, int max) {
        if (s == null || s.length() <= max) {
            return s;
        }
        return s.substring(0, max);
    }
}
