package com.testmanager.analyzer.testgen.naming;

import java.util.UUID;

/** Stable TC keys used to match cases across regenerations (step4 6.4). */
public final class TcKeys {

    private TcKeys() {
    }

    public static String normal() {
        return "N";
    }

    public static String alternate(String path, String op, Object value) {
        return cut("A:" + path + (op == null ? "=" : op) + value);
    }

    public static String inputError(String path, String rule) {
        return cut("E:" + path + ":" + rule);
    }

    public static String processError(String stepPathHash, String kind) {
        String h = stepPathHash == null ? "000000000000" : stepPathHash.substring(0, Math.min(12, stepPathHash.length()));
        return "X:" + h + ":" + kind;
    }

    public static String boundary(String path, String edge) {
        return cut("B:" + path + ":" + edge);
    }

    public static String user() {
        return "U:" + UUID.randomUUID();
    }

    private static String cut(String s) {
        return s.length() > 500 ? s.substring(0, 500) : s;
    }
}
