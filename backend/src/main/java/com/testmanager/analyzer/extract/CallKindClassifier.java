package com.testmanager.analyzer.extract;

import java.util.Set;

import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.model.CallKind;
import com.testmanager.analyzer.model.MethodFact;

/** Business boundary classification of a call (design 4.4: MAPPER/JPA_REPO/JDBC/HTTP/MQ_SEND). */
public class CallKindClassifier {

    static final Set<String> JDBC = Set.of("JdbcTemplate", "NamedParameterJdbcTemplate", "JdbcClient",
            "SimpleJdbcInsert", "SimpleJdbcCall", "JdbcOperations", "NamedParameterJdbcOperations");
    static final Set<String> HTTP = Set.of("RestTemplate", "RestOperations", "WebClient", "RestClient",
            "HttpClient", "CloseableHttpClient", "OkHttpClient", "HttpURLConnection");
    static final Set<String> MQ = Set.of("KafkaTemplate", "KafkaOperations", "RabbitTemplate", "AmqpTemplate",
            "RabbitOperations", "JmsTemplate", "JmsOperations", "StreamBridge");
    static final Set<String> SQL_SESSION = Set.of("SqlSession", "SqlSessionTemplate");

    private final TypeIndex types;

    public CallKindClassifier(TypeIndex types) {
        this.types = types;
    }

    public CallKind classify(MethodFact callee, TypeInfo scopeProjectType, String typeName) {
        if (callee != null) {
            TypeInfo t = types.get(callee.getClassFqn());
            CallKind k = byProjectType(t);
            if (k != null) {
                return k;
            }
            return callee.isTrivialAccessor() ? CallKind.ACCESSOR : CallKind.INTERNAL;
        }
        if (scopeProjectType != null) {
            CallKind k = byProjectType(scopeProjectType);
            if (k != null) {
                return k;
            }
        }
        if (typeName != null && !types.contains(typeName)) {
            return byExternalName(typeName);
        }
        return CallKind.UNKNOWN;
    }

    static CallKind byExternalName(String typeName) {
        String simple = Texts.simpleName(typeName);
        if (JDBC.contains(simple)) {
            return CallKind.JDBC;
        }
        if (HTTP.contains(simple)) {
            return CallKind.HTTP;
        }
        if (MQ.contains(simple)) {
            return CallKind.MQ_SEND;
        }
        if (SQL_SESSION.contains(simple)) {
            return CallKind.MAPPER;
        }
        return CallKind.EXTERNAL;
    }

    private static CallKind byProjectType(TypeInfo t) {
        if (t == null) {
            return null;
        }
        if (t.isMapper()) {
            return CallKind.MAPPER;
        }
        if (t.isSpringDataRepository()) {
            return CallKind.JPA_REPO;
        }
        if (t.isFeignClient()) {
            return CallKind.HTTP;
        }
        return null;
    }
}
