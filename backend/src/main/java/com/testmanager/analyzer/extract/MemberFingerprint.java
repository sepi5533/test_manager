package com.testmanager.analyzer.extract;

import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.AnnotationMemberDeclaration;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.CompactConstructorDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.InitializerDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.printer.DefaultPrettyPrinter;
import com.github.javaparser.printer.configuration.DefaultConfigurationOption;
import com.github.javaparser.printer.configuration.DefaultPrinterConfiguration;
import com.github.javaparser.printer.configuration.DefaultPrinterConfiguration.ConfigOption;
import com.testmanager.analyzer.common.HashUtil;

/**
 * The members of every Java file outside the method bodies, each with a short hash (impact analysis, member level): the next
 * RUN compares them to tell which record component, field, constant, enum constant, constructor, type header or import
 * changed, instead of "something in this file outside the methods". Comments and formatting are ignored. Methods are left
 * out: their bodies have their own hash (TB_SRC_METHOD.BODY_HASH).
 *
 * <p>Key: KIND|type FQN|name. TYPE header (annotations, modifiers, extends / implements); COMP record component; SHAPE the
 * record's component types in order (its canonical constructor); FIELD field (constant included); ENUM enum constant; CTOR
 * constructor by parameter types; INIT initializer block; AMEM annotation member; OTHER anything else; IMPORT|file|name.
 */
public final class MemberFingerprint {

    private static final DefaultPrettyPrinter NO_COMMENTS = new DefaultPrettyPrinter(new DefaultPrinterConfiguration()
            .removeOption(new DefaultConfigurationOption(ConfigOption.PRINT_COMMENTS))
            .removeOption(new DefaultConfigurationOption(ConfigOption.PRINT_JAVADOC)));

    private MemberFingerprint() {
    }

    /** File path (relative to the source root) → member key → short hash. */
    public static Map<String, Map<String, String>> of(TypeIndex types) {
        Map<String, Map<String, String>> out = new TreeMap<>();
        Map<String, CompilationUnit> units = new TreeMap<>();
        for (TypeInfo t : types.all()) {
            if (t.getDeclaration() == null || t.getFilePath() == null) {
                continue;
            }
            Map<String, String> keys = out.computeIfAbsent(t.getFilePath(), k -> new TreeMap<>());
            type(t.getFqn(), t.getDeclaration(), keys);
            if (t.getCompilationUnit() != null) {
                units.putIfAbsent(t.getFilePath(), t.getCompilationUnit());
            }
        }
        units.forEach((file, cu) -> {
            Map<String, String> keys = out.get(file);
            for (ImportDeclaration imp : cu.getImports()) {
                keys.put("IMPORT|" + file + "|" + (imp.isStatic() ? "static " : "") + imp.getNameAsString() + (imp.isAsterisk() ? ".*" : ""), "1");
            }
        });
        return out;
    }

    static void type(String fqn, TypeDeclaration<?> td, Map<String, String> keys) {
        keys.put("TYPE|" + fqn + "|", hash(header(td)));
        if (td instanceof RecordDeclaration r) {
            for (Parameter p : r.getParameters()) {
                keys.put("COMP|" + fqn + "|" + p.getNameAsString(), hash(print(p)));
            }
            keys.put("SHAPE|" + fqn + "|", hash(r.getParameters().stream().map(p -> p.getType().asString()).collect(Collectors.joining(","))));
        }
        if (td instanceof EnumDeclaration e) {
            e.getEntries().forEach(c -> keys.put("ENUM|" + fqn + "|" + c.getNameAsString(), hash(print(c))));
        }
        int init = 0;
        int other = 0;
        for (BodyDeclaration<?> m : td.getMembers()) {
            if (m instanceof MethodDeclaration || m instanceof TypeDeclaration) {
                continue; // methods: body hash; nested types: their own entries
            }
            if (m instanceof FieldDeclaration fd) {
                String mods = fd.getModifiers().toString() + fd.getAnnotations().stream().map(MemberFingerprint::print).collect(Collectors.joining(" "));
                for (VariableDeclarator v : fd.getVariables()) {
                    keys.put("FIELD|" + fqn + "|" + v.getNameAsString(), hash(mods + " " + print(v)));
                }
            } else if (m instanceof ConstructorDeclaration c) {
                keys.put("CTOR|" + fqn + "|(" + c.getParameters().stream().map(p -> p.getType().asString()).collect(Collectors.joining(",")) + ")",
                        hash(print(c)));
            } else if (m instanceof CompactConstructorDeclaration c) {
                keys.put("CTOR|" + fqn + "|(compact)", hash(print(c)));
            } else if (m instanceof InitializerDeclaration i) {
                keys.put("INIT|" + fqn + "|" + (i.isStatic() ? "static#" : "#") + (++init), hash(print(i)));
            } else if (m instanceof AnnotationMemberDeclaration a) {
                keys.put("AMEM|" + fqn + "|" + a.getNameAsString(), hash(print(a)));
            } else {
                keys.put("OTHER|" + fqn + "|#" + (++other), hash(print(m)));
            }
        }
    }

    /** Annotations, modifiers, kind, name, type parameters and supertypes: the declaration without its members. */
    static String header(TypeDeclaration<?> td) {
        StringBuilder sb = new StringBuilder();
        td.getAnnotations().forEach(a -> sb.append(print(a)).append(' '));
        sb.append(td.getModifiers()).append(' ').append(td.getClass().getSimpleName()).append(' ').append(td.getNameAsString());
        if (td instanceof ClassOrInterfaceDeclaration c) {
            sb.append(list(c.getTypeParameters())).append(" extends ").append(list(c.getExtendedTypes()))
                    .append(" implements ").append(list(c.getImplementedTypes())).append(c.isInterface() ? " interface" : "");
        } else if (td instanceof RecordDeclaration r) {
            sb.append(list(r.getTypeParameters())).append(" implements ").append(list(r.getImplementedTypes()));
        } else if (td instanceof EnumDeclaration e) {
            sb.append(" implements ").append(list(e.getImplementedTypes()));
        }
        return sb.toString();
    }

    private static String list(NodeList<? extends Node> nodes) {
        return nodes.stream().map(MemberFingerprint::print).collect(Collectors.joining(","));
    }

    private static String print(Node n) {
        return NO_COMMENTS.print(n);
    }

    private static String hash(String s) {
        return HashUtil.sha256Hex(s).substring(0, 12);
    }
}
