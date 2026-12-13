package com.testmanager.analyzer.extract;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.comments.Comment;
import com.github.javaparser.ast.nodeTypes.NodeWithAnnotations;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.model.TypeFieldFact;

/**
 * DTO field facts for step 4 parameter schemas (step4 5.2.1): instance fields of project classes and
 * records that are not Spring beans, mappers or interfaces. Static fields and injected collaborators
 * are skipped. A new fact table, so the RAW immutability rule is untouched (new RUNs only).
 */
public final class TypeFieldExtractor {

    static final int MAX_FIELDS_PER_TYPE = 200;
    private static final Set<String> COLLECTIONS = Set.of("List", "Set", "Collection", "ArrayList", "LinkedList",
            "HashSet", "LinkedHashSet", "Iterable");
    private static final Pattern GENERIC = Pattern.compile("^[\\w.]+\\s*<\\s*([\\w.]+)\\s*>$");

    private TypeFieldExtractor() {
    }

    public static List<TypeFieldFact> extract(TypeIndex types) {
        List<TypeFieldFact> out = new ArrayList<>();
        for (TypeInfo t : types.all()) {
            if (!candidate(t)) {
                continue;
            }
            String superFqn = t.getSuperTypes().stream().filter(types::contains).findFirst().orElse(null);
            int seq = 0;
            if (t.getDeclaration() instanceof RecordDeclaration rd) {
                for (Parameter p : rd.getParameters()) {
                    if (seq >= MAX_FIELDS_PER_TYPE) {
                        break;
                    }
                    out.add(fact(types, t, ++seq, p.getNameAsString(), p.getType().asString(), p, null,
                            p.getBegin().map(b -> b.line).orElse(null), superFqn));
                }
                continue;
            }
            for (FieldDeclaration fd : t.getDeclaration().getFields()) {
                if (fd.isStatic() || fd.hasModifier(Modifier.Keyword.TRANSIENT)) {
                    continue;
                }
                for (VariableDeclarator v : fd.getVariables()) {
                    if (seq >= MAX_FIELDS_PER_TYPE) {
                        break;
                    }
                    out.add(fact(types, t, ++seq, v.getNameAsString(), v.getType().asString(), fd,
                            fd.getComment().orElse(null), fd.getBegin().map(b -> b.line).orElse(null), superFqn));
                }
            }
        }
        return out;
    }

    static boolean candidate(TypeInfo t) {
        String k = t.getKind();
        return t.getDeclaration() != null && ("CLASS".equals(k) || "RECORD".equals(k)) && !t.isBean() && !t.isMapper()
                && !t.isFeignClient() && !t.isSpringDataRepository() && !t.getAnnotationNames().contains("Configuration");
    }

    private static TypeFieldFact fact(TypeIndex types, TypeInfo t, int seq, String name, String typeText,
                                      NodeWithAnnotations<?> annotated, Comment comment, Integer line, String superFqn) {
        TypeFieldFact f = new TypeFieldFact();
        f.setTypeFqn(t.getFqn());
        f.setFieldSeq(seq);
        f.setFieldName(name);
        f.setFieldType(Texts.cut(typeText, 500));
        FieldInfo fi = t.getFields().get(name);
        String raw = typeText.replaceAll("\\s+", "");
        String base = raw.contains("<") ? raw.substring(0, raw.indexOf('<')) : raw;
        String simpleBase = Texts.simpleName(base);
        f.setFieldTypeFqn(Texts.cut(resolve(types, t, fi != null && fi.qualifiedType() != null ? fi.qualifiedType() : base), 500));
        boolean arr = raw.endsWith("[]") && !"byte[]".equals(raw) && !"char[]".equals(raw);
        if (COLLECTIONS.contains(simpleBase) || arr) {
            f.setCollection(true);
            Matcher m = GENERIC.matcher(typeText.strip());
            String el = arr ? raw.substring(0, raw.length() - 2) : m.matches() ? m.group(1) : null;
            f.setElementTypeFqn(el == null ? null : Texts.cut(resolve(types, t, el), 500));
        }
        if (!annotated.getAnnotations().isEmpty()) {
            f.setAnnotationsJson(JsonUtil.toJson(Annotations.describe(annotated)));
            f.setJsonName(Annotations.find(annotated, "JsonProperty", "SerializedName", "JsonAlias")
                    .map(a -> first(Annotations.attr(a, "value"))).orElse(null));
        }
        if (comment != null) {
            f.setCommentText(Texts.cut(firstSentence(comment.getContent()), 500));
        }
        f.setSuperFqn(superFqn);
        f.setFilePath(t.getFilePath());
        f.setLineNo(line);
        return f;
    }

    /** Project type FQN for a simple or qualified name: same package first, then a unique simple-name match. */
    static String resolve(TypeIndex types, TypeInfo owner, String name) {
        if (name == null) {
            return null;
        }
        String n = name.replaceAll("<.*$", "");
        if (types.contains(n)) {
            return n;
        }
        String samePkg = owner.getPackageName() == null || owner.getPackageName().isEmpty() ? n : owner.getPackageName() + "." + n;
        if (types.contains(samePkg)) {
            return samePkg;
        }
        var bySimple = types.bySimpleName(Texts.simpleName(n));
        if (bySimple.size() == 1) {
            return bySimple.get(0).getFqn();
        }
        return n;
    }

    private static String first(List<String> l) {
        return l.isEmpty() ? null : l.get(0).replaceAll("^\"|\"$", "");
    }

    static String firstSentence(String c) {
        String s = c.replaceAll("(?m)^\\s*\\*\\s?", " ").replaceAll("\\s+", " ").strip();
        int dot = s.indexOf(". ");
        return dot > 0 ? s.substring(0, dot + 1) : s;
    }

}
