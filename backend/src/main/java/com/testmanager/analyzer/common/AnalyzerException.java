package com.testmanager.analyzer.common;

/** Failure that carries a design error code (6.3). */
public class AnalyzerException extends RuntimeException {

    private final ErrorCode errorCode;

    public AnalyzerException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public AnalyzerException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
