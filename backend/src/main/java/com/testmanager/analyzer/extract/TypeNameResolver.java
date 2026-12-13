package com.testmanager.analyzer.extract;

import java.util.List;
import java.util.Set;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;

/**
 * Qualifies a type name as written in source without the SymbolSolver: single-type import,
 * nested type, same package, wildcard import, java.lang, then a unique project simple name.
 * Used when resolution fails because a dependency JAR is missing.
 */
public class TypeNameResolver {

    private static final Set<String> JAVA_LANG = Set.of("String", "Object", "Integer", "Long", "Short", "Byte",
            "Double", "Float", "Boolean", "Character", "Number", "Math", "System", "Thread", "Runnable",
            "Exception", "RuntimeException", "Error", "Throwable", "Iterable", "Comparable", "Enum", "Void",
            "StringBuilder", "StringBuffer", "Class", "Record", "CharSequence", "AutoCloseable",
            "IllegalArgumentException", "IllegalStateException", "NullPointerException", "Override");

    private final TypeIndex index;

    public TypeNameResolver(TypeIndex index) {
        this.index = index;
    }

    /** Erase generics and array brackets: "List<Foo>[]" -> "List". */
    public static String rawName(String typeText) {
        if (typeText == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        int depth = 0;
        for (char c : typeText.toCharArray()) {
            if (c == '<') {
                depth++;
            } else if (c == '>') {
                depth--;
            } else if (depth == 0 && c != '[' && c != ']' && !Character.isWhitespace(c)) {
                sb.append(c);
            }
        }
        String s = sb.toString();
        return s.endsWith("...") ? s.substring(0, s.length() - 3) : s;
    }

    public String qualify(String typeText, CompilationUnit cu, String enclosingFqn) {
        String name = rawName(typeText);
        if (name == null || name.isEmpty()) {
            return name;
        }
        if (name.contains(".")) {
            // Outer.Inner written relative to an import or the package
            String first = name.substring(0, name.indexOf('.'));
            String rest = name.substring(name.indexOf('.'));
            if (Character.isUpperCase(first.charAt(0))) {
                String q = qualify(first, cu, enclosingFqn);
                if (q != null && !q.equals(first)) {
                    return q + rest;
                }
            }
            return name;
        }
        if (cu != null) {
            for (ImportDeclaration imp : cu.getImports()) {
                if (!imp.isAsterisk() && !imp.isStatic() && imp.getName().getIdentifier().equals(name)) {
                    return imp.getNameAsString();
                }
            }
        }
        if (enclosingFqn != null) {
            String e = enclosingFqn;
            while (e != null) { // nested types of the enclosing type chain
                if (index.contains(e + "." + name)) {
                    return e + "." + name;
                }
                int i = e.lastIndexOf('.');
                e = i < 0 ? null : e.substring(0, i);
            }
        }
        String pkg = cu == null ? "" : cu.getPackageDeclaration().map(p -> p.getNameAsString()).orElse("");
        if (index.contains(pkg.isEmpty() ? name : pkg + "." + name)) {
            return pkg.isEmpty() ? name : pkg + "." + name;
        }
        if (cu != null) {
            for (ImportDeclaration imp : cu.getImports()) {
                if (imp.isAsterisk() && !imp.isStatic() && index.contains(imp.getNameAsString() + "." + name)) {
                    return imp.getNameAsString() + "." + name;
                }
            }
        }
        if (JAVA_LANG.contains(name)) {
            return "java.lang." + name;
        }
        List<TypeInfo> sameSimple = index.bySimpleName(name);
        if (sameSimple.size() == 1) {
            return sameSimple.get(0).getFqn();
        }
        return name;
    }
}
