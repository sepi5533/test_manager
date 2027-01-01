package com.testmanager.analyzer.testgen.fact;

import java.util.HashSet;
import java.util.Set;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.TextBlockLiteralExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.stmt.ThrowStmt;

/**
 * Recognizes helper methods that only read one value out of a row by its key, such as {@code text(row, "USER_NM")}.
 * They are called once per column and say nothing about the process, so the scenario text leaves them out. Judged by the
 * source, never by the name. Anything that could be business logic is not such a method: a boolean result (a decision), a
 * text constant (a code or message), a throw (a check) or the use of a field (a mapper or service).
 */
public final class ValueReaders {

    private static final Set<String> VALUE_TYPES = Set.of("String", "Object", "int", "long", "double", "float", "Integer", "Long", "Double",
            "Float", "Number", "BigDecimal", "BigInteger", "Date", "Timestamp", "LocalDate", "LocalDateTime");

    private ValueReaders() {
    }

    public static boolean is(String snippet) {
        if (snippet == null || snippet.isBlank()) {
            return false;
        }
        MethodDeclaration m = new JavaParser(new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21))
                .parseMethodDeclaration(snippet).getResult().orElse(null);
        if (m == null || m.getBody().isEmpty() || m.getParameters().size() != 2 || !VALUE_TYPES.contains(simple(m.getTypeAsString()))) {
            return false;
        }
        String rowType = simple(m.getParameter(0).getTypeAsString());
        if (!(rowType.endsWith("Map") || rowType.equals("ResultSet") || rowType.equals("JsonNode"))
                || !"String".equals(simple(m.getParameter(1).getTypeAsString()))) {
            return false;
        }
        var body = m.getBody().get();
        String row = m.getParameter(0).getNameAsString();
        String key = m.getParameter(1).getNameAsString();
        if (!uses(body.findAll(NameExpr.class), row) || !uses(body.findAll(NameExpr.class), key)
                || !body.findAll(ThrowStmt.class).isEmpty() || !body.findAll(ThisExpr.class).isEmpty()
                || !body.findAll(TextBlockLiteralExpr.class).isEmpty()
                || body.findAll(StringLiteralExpr.class).stream().anyMatch(s -> s.asString().chars().anyMatch(Character::isLetterOrDigit))
                || body.findAll(AssignExpr.class).stream().anyMatch(a -> a.getTarget() instanceof FieldAccessExpr)) {
            return false;
        }
        Set<String> local = new HashSet<>();
        m.findAll(Parameter.class).forEach(p -> local.add(p.getNameAsString()));
        body.findAll(VariableDeclarator.class).forEach(v -> local.add(v.getNameAsString()));
        // a lower-case name that is not declared here is a field of the class
        if (body.findAll(NameExpr.class).stream().map(NameExpr::getNameAsString)
                .anyMatch(n -> !local.contains(n) && !Character.isUpperCase(n.charAt(0)))) {
            return false;
        }
        for (MethodCallExpr c : body.findAll(MethodCallExpr.class)) {
            boolean onRow = c.getScope().filter(s -> s.isNameExpr() && s.asNameExpr().getNameAsString().equals(row)).isPresent();
            if (onRow && c.getNameAsString().matches("(put|remove|clear|replace|compute|merge|update).*")) {
                return false;
            }
            // an own method is fine only when it reads the same row by the same key: number(row, key) → text(row, key)
            if (c.getScope().isEmpty() && !(named(c, row) && named(c, key))) {
                return false;
            }
        }
        return true;
    }

    private static boolean named(MethodCallExpr c, String name) {
        return c.getArguments().stream().filter(Expression::isNameExpr).anyMatch(a -> a.asNameExpr().getNameAsString().equals(name));
    }

    private static boolean uses(java.util.List<NameExpr> names, String name) {
        return names.stream().anyMatch(n -> n.getNameAsString().equals(name));
    }

    private static String simple(String type) {
        String t = type.replaceAll("<.*>", "").strip();
        return t.substring(t.lastIndexOf('.') + 1);
    }
}
