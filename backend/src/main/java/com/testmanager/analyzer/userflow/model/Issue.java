package com.testmanager.analyzer.userflow.model;

/** One validation item (E1~E8 errors, W1~W4 warnings) (step3 8.4). */
public record Issue(String code, Integer originSeq, String field, String message) {

    public static Issue of(String code, Integer originSeq, String field, String message) {
        return new Issue(code, originSeq, field, message);
    }
}
