package com.testmanager.analyzer.ai.llm;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;

/**
 * JSON over the JDK HttpClient. Request and response bodies (source code) never reach the log
 * (design 16장); error messages carry only the status and a short engine message.
 */
abstract class HttpLlmClient implements LlmClient {

    protected final String baseUrl;
    protected final HttpClient http;

    protected HttpLlmClient(String baseUrl, Duration connectTimeout) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.http = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .proxy(HttpClient.Builder.NO_PROXY) // internal endpoint only, never through a proxy
                .version(HttpClient.Version.HTTP_1_1)
                .build();
    }

    protected Map<String, Object> post(String path, Map<String, Object> body, Duration timeout) {
        HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JsonUtil.toJson(body), StandardCharsets.UTF_8))
                .build();
        return send(req);
    }

    protected Map<String, Object> get(String path, Duration timeout) {
        return send(HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(timeout).GET().build());
    }

    private Map<String, Object> send(HttpRequest req) {
        HttpResponse<String> res;
        try {
            res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpTimeoutException e) {
            throw LlmException.transport("sLLM 응답 시간 초과 (" + req.uri().getPath() + ")", e);
        } catch (IOException e) {
            throw LlmException.transport("sLLM 연결 실패: " + e.getClass().getSimpleName(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw LlmException.transport("sLLM 호출 중단", e);
        }
        int status = res.statusCode();
        if (status >= 500) {
            throw LlmException.transport("sLLM HTTP " + status + " " + engineMessage(res.body()), null);
        }
        if (status >= 400) {
            throw LlmException.request("sLLM HTTP " + status + " " + engineMessage(res.body()));
        }
        try {
            return JsonUtil.toMap(res.body());
        } catch (RuntimeException e) {
            throw LlmException.transport("sLLM 응답이 JSON이 아님", e);
        }
    }

    /** The engine's own error text (e.g. "model not found"), never the request. */
    private static String engineMessage(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }
        try {
            Object err = JsonUtil.toMap(body).get("error");
            if (err instanceof Map<?, ?> m) {
                err = m.get("message");
            }
            return err == null ? "" : Texts.cut(String.valueOf(err), 200);
        } catch (RuntimeException e) {
            return "";
        }
    }

    protected static Integer intOf(Object v) {
        return v instanceof Number n ? n.intValue() : null;
    }

    @SuppressWarnings("unchecked")
    protected static Map<String, Object> mapOf(Object v) {
        return v instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }
}
