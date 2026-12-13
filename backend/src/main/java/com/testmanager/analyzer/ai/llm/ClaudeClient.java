package com.testmanager.analyzer.ai.llm;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.JsonValue;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.BadRequestException;
import com.anthropic.errors.NoCredentialsException;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.models.beta.messages.BetaJsonOutputFormat;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.MessageCreateParams;
import com.anthropic.models.models.ModelInfo;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * External AI: Anthropic Messages API through the official Java SDK. The answer schema goes to
 * {@code output_config.format}; when the API refuses a schema it does not support, this client drops the
 * format and relies on the prompt (the caller validates every answer against the schema anyway).
 * Temperature and seed are not sent (current models reject sampling parameters). The SDK retries
 * 429 / 5xx / connection errors itself, so failures reach {@link LlmCaller} as not retryable.
 */
public class ClaudeClient implements LlmClient {

    private final AnthropicClient client;
    private final AnalyzerProperties.Claude cfg;
    private volatile boolean useFormat = true;

    public ClaudeClient(AnalyzerProperties.Claude cfg) {
        this.cfg = cfg;
        AnthropicOkHttpClient.Builder b = AnthropicOkHttpClient.builder().fromEnv()
                .timeout(Duration.ofSeconds(Math.max(30, cfg.getTimeoutSeconds())));
        if (cfg.getApiKey() != null && !cfg.getApiKey().isBlank()) {
            b.apiKey(cfg.getApiKey().strip());
        }
        if (cfg.getBaseUrl() != null && !cfg.getBaseUrl().isBlank()) {
            b.baseUrl(cfg.getBaseUrl().strip());
        }
        try {
            this.client = b.build();
        } catch (NoCredentialsException e) {
            throw LlmException.request("Claude API 키 없음 (화면에서 키 입력 또는 ANTHROPIC_API_KEY · ant auth login)");
        }
    }

    @Override
    public String engine() {
        return "claude";
    }

    @Override
    public LlmResponse chat(LlmRequest r) {
        long t0 = System.currentTimeMillis();
        BetaMessage res;
        try {
            res = send(r, useFormat);
        } catch (BadRequestException e) {
            if (!useFormat || r.schema() == null || !schemaProblem(e)) {
                throw failure(e);
            }
            useFormat = false;
            try {
                res = send(r, false);
            } catch (RuntimeException e2) {
                throw failure(e2);
            }
        } catch (RuntimeException e) {
            throw failure(e);
        }
        BetaStopReason stop = res.stopReason().orElse(null);
        if (BetaStopReason.REFUSAL.equals(stop)) {
            throw LlmException.request("Claude가 요청을 거절함 (stop_reason=refusal)");
        }
        StringBuilder text = new StringBuilder();
        res.content().forEach(block -> block.text().ifPresent(t -> text.append(t.text())));
        return new LlmResponse(text.toString(), (int) res.usage().inputTokens(), (int) res.usage().outputTokens(),
                BetaStopReason.MAX_TOKENS.equals(stop), System.currentTimeMillis() - t0);
    }

    private BetaMessage send(LlmRequest r, boolean withFormat) {
        String model = r.model() == null || r.model().isBlank() ? cfg.getModel() : r.model();
        MessageCreateParams.Builder p = MessageCreateParams.builder()
                .model(model)
                .maxTokens(Math.max(r.maxTokens(), cfg.getMaxTokens()));
        List<String> system = new ArrayList<>();
        for (LlmRequest.Message m : r.messages()) {
            switch (m.role()) {
                case "system" -> system.add(m.content());
                case "assistant" -> p.addAssistantMessage(m.content());
                default -> p.addUserMessage(m.content());
            }
        }
        if (!system.isEmpty()) {
            p.system(String.join("\n\n", system));
        }
        BetaOutputConfig.Builder oc = BetaOutputConfig.builder().effort(effort(cfg.getEffort()));
        if (withFormat && r.schema() != null) {
            BetaJsonOutputFormat.Schema.Builder sb = BetaJsonOutputFormat.Schema.builder();
            for (Map.Entry<String, Object> e : r.schema().entrySet()) {
                sb.putAdditionalProperty(e.getKey(), JsonValue.from(e.getValue()));
            }
            oc.format(BetaJsonOutputFormat.builder().schema(sb.build()).build());
        }
        p.outputConfig(oc.build());
        if (supportsFallbacks(model)) {
            // a refused request is retried server-side on a model chosen by refusal category
            p.addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01).fallbacksDefault();
        }
        return client.beta().messages().create(p.build());
    }

    @Override
    public Health health() {
        try {
            List<String> ids = new ArrayList<>();
            for (ModelInfo m : client.models().list().data()) {
                ids.add(m.id());
            }
            return new Health(true, ids, null);
        } catch (RuntimeException e) {
            return new Health(false, List.of(), failure(e).getMessage());
        }
    }

    static boolean supportsFallbacks(String model) {
        String m = model.toLowerCase(Locale.ROOT);
        return m.startsWith("claude-fable-5-2") || m.startsWith("claude-fable-5-1") || m.startsWith("claude-opus-5")
                || m.startsWith("claude-sonnet-5-5");
    }

    static BetaOutputConfig.Effort effort(String s) {
        return switch (s == null ? "" : s.strip().toLowerCase(Locale.ROOT)) {
            case "low" -> BetaOutputConfig.Effort.LOW;
            case "high" -> BetaOutputConfig.Effort.HIGH;
            default -> BetaOutputConfig.Effort.MEDIUM;
        };
    }

    private static boolean schemaProblem(BadRequestException e) {
        String m = String.valueOf(e.getMessage()).toLowerCase(Locale.ROOT);
        return m.contains("schema") || m.contains("output_config") || m.contains("format");
    }

    /** Status and the API's short message only — never the request (it carries source code). */
    private static LlmException failure(RuntimeException e) {
        if (e instanceof LlmException le) {
            return le;
        }
        if (e instanceof AnthropicServiceException se && se.statusCode() == 401) {
            return new LlmException(ErrorCode.AI_006, "Claude 인증 실패 (HTTP 401): API 자격 증명이 없거나 잘못됨 — "
                    + "화면에 Claude Console API 키를 입력하거나, 백엔드를 실행하는 PC에서 ant auth login 후 다시 시도하세요", false, false, null);
        }
        if (e instanceof AnthropicServiceException se && String.valueOf(se.getMessage()).contains("credit balance")) {
            return new LlmException(ErrorCode.AI_006, "Claude 크레딧 부족: Claude Console > Billing 에서 크레딧을 충전하세요", false, false, null);
        }
        if (e instanceof AnthropicServiceException se) {
            return new LlmException(se.statusCode() >= 500 || se.statusCode() == 429 ? ErrorCode.AI_001 : ErrorCode.AI_006,
                    "Claude HTTP " + se.statusCode() + " " + Texts.cut(String.valueOf(se.getMessage()), 200), false, false, null);
        }
        if (e instanceof AnthropicIoException) {
            return new LlmException(ErrorCode.AI_001, "Claude 연결 실패: " + Texts.cut(String.valueOf(e.getMessage()), 200), false, false, null);
        }
        return new LlmException(ErrorCode.AI_006, "Claude 호출 오류: " + e.getClass().getSimpleName() + " "
                + Texts.cut(String.valueOf(e.getMessage()), 200), false, false, null);
    }
}
