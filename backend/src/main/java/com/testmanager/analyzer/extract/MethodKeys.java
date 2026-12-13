package com.testmanager.analyzer.extract;

import java.util.ArrayList;
import java.util.List;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.type.Type;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;

/**
 * METHOD_KEY = pkg.Class#method(paramTypeFqn,...) (design 6.1). Generic arguments are erased and
 * varargs are written as arrays, so the declaration side and the resolved call side produce the same key.
 */
public final class MethodKeys {

    private MethodKeys() {
    }

    public static String key(String typeFqn, String name, List<String> paramTypes) {
        return typeFqn + "#" + name + "(" + String.join(",", paramTypes) + ")";
    }

    /** "java.util.List<java.lang.String>" -> "java.util.List", "X..." -> "X[]". */
    public static String erase(String described) {
        StringBuilder sb = new StringBuilder();
        int depth = 0;
        for (char c : described.toCharArray()) {
            if (c == '<') {
                depth++;
            } else if (c == '>') {
                depth--;
            } else if (depth == 0 && !Character.isWhitespace(c)) {
                sb.append(c);
            }
        }
        String s = sb.toString();
        return s.endsWith("...") ? s.substring(0, s.length() - 3) + "[]" : s;
    }

    /** Key of a resolved method (throws when a parameter type cannot be resolved). */
    public static String keyOf(ResolvedMethodDeclaration r) {
        List<String> params = new ArrayList<>();
        for (int i = 0; i < r.getNumberOfParams(); i++) {
            params.add(erase(r.getParam(i).getType().describe()));
        }
        return key(r.declaringType().getQualifiedName(), r.getName(), params);
    }

    /** Parameter types of a declaration: SymbolSolver per parameter, import-based fallback. */
    public static List<String> declaredParamTypes(MethodDeclaration md, TypeNameResolver names,
                                                  CompilationUnit cu, String enclosingFqn) {
        ResolvedMethodDeclaration r = null;
        try {
            r = md.resolve();
        } catch (Exception | StackOverflowError e) {
            // fall back per parameter
        }
        List<String> out = new ArrayList<>();
        for (int i = 0; i < md.getParameters().size(); i++) {
            String t = null;
            if (r != null) {
                try {
                    t = erase(r.getParam(i).getType().describe());
                } catch (Exception | StackOverflowError e) {
                    t = null;
                }
            }
            out.add(t != null ? t : textual(md.getParameter(i), names, cu, enclosingFqn));
        }
        return out;
    }

    static String textual(Parameter p, TypeNameResolver names, CompilationUnit cu, String enclosingFqn) {
        Type type = p.getType();
        String base = type.getElementType().isPrimitiveType()
                ? type.getElementType().asString()
                : names.qualify(type.getElementType().asString(), cu, enclosingFqn);
        int dims = type.getArrayLevel() + (p.isVarArgs() ? 1 : 0);
        return base + "[]".repeat(dims);
    }
}
