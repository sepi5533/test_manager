package com.testmanager.analyzer.frontend.js;

import org.mozilla.javascript.CompilerEnvirons;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ErrorReporter;
import org.mozilla.javascript.EvaluatorException;
import org.mozilla.javascript.Parser;
import org.mozilla.javascript.ast.AstRoot;

/**
 * Mozilla Rhino parser in IDE mode (design 5.5): ES6 syntax, error recovery on, no evaluation.
 * Legacy jQuery screens are ES5 so recovery rarely kicks in; a block that cannot be parsed at all
 * returns {@code null} and the caller falls back to {@link JsRegexScanner}.
 */
public final class RhinoJsParser {

    private RhinoJsParser() {
    }

    public record Parsed(AstRoot root, int errors) {
    }

    public static Parsed parse(String code, String name) {
        CompilerEnvirons env = new CompilerEnvirons();
        env.setLanguageVersion(Context.VERSION_ES6);
        env.setRecordingComments(false);
        env.setRecordingLocalJsDocComments(false);
        env.setRecoverFromErrors(true);
        env.setIdeMode(true);
        env.setStrictMode(false);
        env.setWarnTrailingComma(false);
        int[] errors = {0};
        ErrorReporter reporter = new ErrorReporter() {
            @Override
            public void warning(String message, String sourceName, int line, String lineSource, int lineOffset) {
            }

            @Override
            public void error(String message, String sourceName, int line, String lineSource, int lineOffset) {
                errors[0]++;
            }

            @Override
            public EvaluatorException runtimeError(String message, String sourceName, int line, String lineSource,
                                                   int lineOffset) {
                errors[0]++;
                return new EvaluatorException(message, sourceName, line, lineSource, lineOffset);
            }
        };
        env.setErrorReporter(reporter);
        try {
            AstRoot root = new Parser(env, reporter).parse(code, name, 1);
            return new Parsed(root, errors[0]);
        } catch (RuntimeException | StackOverflowError e) {
            return new Parsed(null, errors[0] + 1);
        }
    }
}
