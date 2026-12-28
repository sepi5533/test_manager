package com.testmanager.analyzer.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.userflow.HitlException;

/** RFC 9457 Problem Details with the design error code in "code" (design 9). */
@RestControllerAdvice(basePackages = "com.testmanager.analyzer.api")
public class GlobalExceptionHandler {

    @ExceptionHandler(AnalyzerException.class)
    public ProblemDetail analyzer(AnalyzerException e) {
        HttpStatus status = switch (e.getErrorCode()) {
            case API_001, TGEN_008 -> HttpStatus.BAD_REQUEST;
            case API_002 -> HttpStatus.CONFLICT;
            case API_003, TGEN_009, WORK_001 -> HttpStatus.SERVICE_UNAVAILABLE;
            case WORK_002, ONT_001, ONT_003 -> HttpStatus.FORBIDDEN;
            case WORK_003 -> HttpStatus.UNPROCESSABLE_ENTITY;
            case API_004, HITL_008, TGEN_002, EXEC_001 -> HttpStatus.NOT_FOUND;
            case EXEC_003, DEF_001, DEF_005, ONT_002 -> HttpStatus.CONFLICT;
            case EXEC_002, EXEC_004, DEF_002 -> HttpStatus.UNPROCESSABLE_ENTITY;
            case HITL_002, HITL_003, HITL_004, HITL_006, HITL_007, TGEN_003, TGEN_006, TGEN_007 -> HttpStatus.CONFLICT;
            case HITL_001, HITL_005, TGEN_001, TGEN_004, TGEN_005 -> HttpStatus.UNPROCESSABLE_ENTITY;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        ProblemDetail p = problem(status, e.getErrorCode(), e.getMessage());
        if (e instanceof HitlException h) {
            h.properties().forEach(p::setProperty);
        }
        return p;
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HandlerMethodValidationException.class})
    public ProblemDetail invalid(Exception e) {
        String detail = e instanceof MethodArgumentNotValidException m
                ? m.getBindingResult().getFieldErrors().stream()
                        .map(f -> f.getField() + ": " + f.getDefaultMessage()).reduce((a, b) -> a + "; " + b).orElse("invalid")
                : "invalid request parameter";
        return problem(HttpStatus.BAD_REQUEST, ErrorCode.API_001, detail);
    }

    private static ProblemDetail problem(HttpStatus status, ErrorCode code, String detail) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(status, detail);
        p.setTitle(code.description());
        p.setProperty("code", code.code());
        return p;
    }
}
