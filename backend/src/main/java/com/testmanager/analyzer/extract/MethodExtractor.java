package com.testmanager.analyzer.extract;

import java.util.List;
import java.util.Optional;
import java.util.function.LongSupplier;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.printer.DefaultPrettyPrinter;
import com.github.javaparser.printer.configuration.DefaultConfigurationOption;
import com.github.javaparser.printer.configuration.DefaultPrinterConfiguration;
import com.github.javaparser.printer.configuration.DefaultPrinterConfiguration.ConfigOption;
import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.ParamFact;
import com.testmanager.analyzer.source.SourceFile;

/** MethodExtractor + ParamExtractor + AnnotationReader of design 4.3. */
public class MethodExtractor {

    private static final Pattern ACCESSOR = Pattern.compile("^(get|set|is)[A-Z].*");

    /** Pretty printer without comments: BODY_HASH ignores comments and formatting (design 4.3). */
    private static final DefaultPrettyPrinter NO_COMMENTS = new DefaultPrettyPrinter(new DefaultPrinterConfiguration()
            .removeOption(new DefaultConfigurationOption(ConfigOption.PRINT_COMMENTS))
            .removeOption(new DefaultConfigurationOption(ConfigOption.PRINT_JAVADOC)));

    private final TypeNameResolver names;
    private final EntryPointDetector entries;
    private final LongSupplier ids;
    private final int snippetMaxChars;

    public MethodExtractor(TypeNameResolver names, EntryPointDetector entries, LongSupplier ids, int snippetMaxChars) {
        this.names = names;
        this.entries = entries;
        this.ids = ids;
        this.snippetMaxChars = snippetMaxChars;
    }

    public MethodFact extract(TypeInfo type, MethodDeclaration md, SourceFile file) {
        // the declaring file (an inherited copy keeps the imports of its supertype)
        CompilationUnit cu = md.findCompilationUnit().orElse(type.getCompilationUnit());
        MethodFact m = new MethodFact();
        m.setMethodId(ids.getAsLong());
        m.setClassFqn(type.getFqn());
        m.setMethodName(md.getNameAsString());
        m.setParamCount(md.getParameters().size());

        List<String> paramTypes = MethodKeys.declaredParamTypes(md, names, cu, type.getFqn());
        String key = MethodKeys.key(type.getFqn(), md.getNameAsString(), paramTypes);
        m.setMethodKey(Texts.cutBytes(key, 4000));
        m.setMethodKeyHash(HashUtil.sha256Hex(key));
        m.setSignature(Texts.cut(md.getDeclarationAsString(true, true, true), 1000));
        m.setReturnType(Texts.cut(md.getType().asString(), 500));
        m.setClassKind(type.getKind());
        m.setStereotype(type.getStereotype());
        m.setModifiers(md.getModifiers().stream().map(Modifier::toString).map(String::trim)
                .collect(Collectors.joining(" ")));
        m.setAbstractMethod(md.getBody().isEmpty());
        m.setFilePath(file.relPath());
        m.setBeginLine(md.getBegin().map(p -> p.line).orElse(0));
        m.setEndLine(md.getEnd().map(p -> p.line).orElse(0));
        m.setAnnotationsJson(md.getAnnotations().isEmpty() ? null : JsonUtil.toJson(Annotations.describe(md)));
        m.setJavadoc(md.getJavadoc().map(j -> Texts.cut(j.getDescription().toText().trim(), 4000)).orElse(null));
        m.setBodyHash(HashUtil.sha256Hex(NO_COMMENTS.print(md.clone())));
        m.setCodeSnippet(snippet(file.content(), m.getBeginLine(), m.getEndLine()));
        m.setTrivialAccessor(!type.isBean() && ACCESSOR.matcher(m.getMethodName()).matches()
                && m.getParamCount() <= 1
                && md.getBody().map(b -> b.getStatements().size() <= 1).orElse(false));

        for (int i = 0; i < md.getParameters().size(); i++) {
            m.getParams().add(param(m, md.getParameter(i), i + 1, paramTypes.get(i)));
        }
        entries.detect(type, md, m);
        m.setRunCondition(runCondition(type, md));
        return m;
    }

    /** "@Profile(customer-a)" and "@ConditionalOn…(name=x, havingValue=true)" of the class and of the method, joined with "; ". */
    static String runCondition(TypeInfo type, MethodDeclaration md) {
        java.util.stream.Stream<AnnotationExpr> own = md.getAnnotations().stream();
        java.util.stream.Stream<AnnotationExpr> cls = type.getDeclaration() == null ? java.util.stream.Stream.empty()
                : type.getDeclaration().getAnnotations().stream();
        String s = java.util.stream.Stream.concat(cls, own)
                .filter(a -> Annotations.simpleName(a).equals("Profile") || Annotations.simpleName(a).startsWith("ConditionalOn"))
                .map(a -> "@" + Annotations.simpleName(a) + "(" + Annotations.attributes(a).entrySet().stream()
                        .map(e -> ("value".equals(e.getKey()) ? "" : e.getKey() + "=") + String.join(",", e.getValue()))
                        .collect(Collectors.joining(", ")) + ")")
                .distinct().collect(Collectors.joining("; "));
        return s.isEmpty() ? null : Texts.cut(s, 500);
    }

    private ParamFact param(MethodFact m, Parameter p, int seq, String typeFqn) {
        ParamFact f = new ParamFact();
        f.setMethodId(m.getMethodId());
        f.setParamSeq(seq);
        f.setParamName(p.getNameAsString());
        f.setParamType(Texts.cut(p.getType().asString() + (p.isVarArgs() ? "..." : ""), 500));
        f.setParamTypeFqn(Texts.cut(typeFqn, 500));
        f.setAnnotationsJson(p.getAnnotations().isEmpty() ? null : JsonUtil.toJson(Annotations.describe(p)));

        String source = "NONE";
        String sourceName = null;
        boolean required = false;
        Optional<AnnotationExpr> a;
        if ((a = Annotations.find(p, "RequestBody")).isPresent()) {
            source = "BODY";
            required = !Annotations.attr(a.get(), "required").contains("false");
        } else if ((a = Annotations.find(p, "PathVariable")).isPresent()) {
            source = "PATH";
            sourceName = first(Annotations.attr(a.get(), "value", "name"));
            required = !Annotations.attr(a.get(), "required").contains("false");
        } else if ((a = Annotations.find(p, "RequestParam")).isPresent()) {
            source = "QUERY";
            sourceName = first(Annotations.attr(a.get(), "value", "name"));
            required = !Annotations.attr(a.get(), "required").contains("false")
                    && Annotations.attr(a.get(), "defaultValue").isEmpty();
        } else if ((a = Annotations.find(p, "RequestHeader")).isPresent()) {
            source = "HEADER";
            sourceName = first(Annotations.attr(a.get(), "value", "name"));
            required = !Annotations.attr(a.get(), "required").contains("false");
        } else if ((a = Annotations.find(p, "ModelAttribute")).isPresent()) {
            source = "MODEL";
        } else if ((a = Annotations.find(p, "Param")).isPresent()) {
            source = "MYBATIS_PARAM";
            sourceName = first(Annotations.attr(a.get(), "value"));
        }
        if (Annotations.has(p, "NotNull", "NotBlank", "NotEmpty")) {
            required = true;
        }
        f.setInputSource(source);
        f.setSourceName(sourceName == null ? null : Texts.cut(sourceName, 200));
        f.setRequired(required);
        return f;
    }

    private static String first(List<String> v) {
        return v.isEmpty() ? null : v.get(0);
    }

    private String snippet(String content, int begin, int end) {
        if (begin <= 0 || end < begin) {
            return null;
        }
        String[] lines = content.split("\r?\n", -1);
        StringBuilder sb = new StringBuilder();
        for (int i = begin - 1; i < Math.min(end, lines.length); i++) {
            sb.append(lines[i]).append('\n');
        }
        return Texts.cut(sb.toString(), snippetMaxChars);
    }
}
