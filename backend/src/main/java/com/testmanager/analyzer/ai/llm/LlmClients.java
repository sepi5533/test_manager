package com.testmanager.analyzer.ai.llm;

import java.net.URI;
import java.time.Duration;
import java.util.Locale;

import com.testmanager.analyzer.config.AnalyzerProperties;

/** Builds the configured engine client after checking the host allow list (design 16장). */
public final class LlmClients {

    private LlmClients() {
    }

    public static LlmClient create(AnalyzerProperties.Ai ai) {
        if ("claude".equalsIgnoreCase(ai.getEngine())) {
            // external AI chosen explicitly on the Test Manager screen: no internal-host allow list
            return new ClaudeClient(ai.getClaude());
        }
        checkHost(ai);
        Duration connect = Duration.ofSeconds(ai.getTimeout().getConnectSeconds());
        return switch (ai.getEngine().toLowerCase(Locale.ROOT)) {
            case "ollama" -> new OllamaClient(ai.getBaseUrl(), connect);
            case "openai", "vllm" -> new OpenAiCompatClient(ai.getBaseUrl(), connect);
            default -> throw LlmException.request("analyzer.ai.engine 값이 잘못됨: " + ai.getEngine());
        };
    }

    /** base-url host must be in analyzer.ai.allowed-hosts (empty list: no check). */
    public static void checkHost(AnalyzerProperties.Ai ai) {
        String host;
        try {
            host = URI.create(ai.getBaseUrl()).getHost();
        } catch (IllegalArgumentException e) {
            throw LlmException.request("analyzer.ai.base-url 형식 오류");
        }
        if (host == null) {
            throw LlmException.request("analyzer.ai.base-url 형식 오류");
        }
        if (!ai.getAllowedHosts().isEmpty()
                && ai.getAllowedHosts().stream().noneMatch(h -> h.equalsIgnoreCase(host))) {
            throw LlmException.request("analyzer.ai.base-url 호스트 " + host + " 가 analyzer.ai.allowed-hosts에 없음");
        }
    }
}
