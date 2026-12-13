package com.testmanager.analyzer.ai.prompt;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.ai.llm.LlmRequest.Message;
import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.common.JsonUtil;

/**
 * One prompt version (design 7.1): system instruction, user templates, output schemas and few-shot
 * pairs. {@code hash} covers every file, so any change gives a different cache key (13.3).
 */
public record PromptSet(String version, String hash, double temperature, double retryTemperature, String system,
                        String methodTemplate, String flowTemplate, Map<String, Object> methodSchema,
                        Map<String, Object> flowSchema, List<Example> methodShots, List<Example> flowShots) {

    public static final String PLACEHOLDER = "{{grounding}}";

    public record Example(Map<String, Object> input, Map<String, Object> output) {
    }

    public enum Pass {
        METHOD, FLOW
    }

    public Map<String, Object> schema(Pass pass) {
        return pass == Pass.METHOD ? methodSchema : flowSchema;
    }

    /** system + few-shot (user/assistant pairs) + the actual user message. */
    public List<Message> messages(Pass pass, String groundingJson) {
        String template = pass == Pass.METHOD ? methodTemplate : flowTemplate;
        List<Message> out = new ArrayList<>();
        out.add(Message.system(system));
        for (Example e : pass == Pass.METHOD ? methodShots : flowShots) {
            out.add(Message.user(template.replace(PLACEHOLDER, JsonUtil.toJson(e.input()))));
            out.add(Message.assistant(JsonUtil.toJson(e.output())));
        }
        out.add(Message.user(template.replace(PLACEHOLDER, groundingJson)));
        return out;
    }

    /**
     * The same set with the system's business context (TB_SYS_DOC BIZ_DESC / GLOSSARY, system_info_manager 6.8)
     * appended to the system message; the hash changes with it so cached annotations of another context are not reused.
     */
    public PromptSet withSystemContext(String context) {
        if (context == null || context.isBlank()) {
            return this;
        }
        return new PromptSet(version, HashUtil.sha256Hex(hash + context).substring(0, 16), temperature, retryTemperature,
                system + SYSTEM_CONTEXT_HEADER + context.strip(), methodTemplate, flowTemplate, methodSchema, flowSchema, methodShots, flowShots);
    }

    public static final String SYSTEM_CONTEXT_HEADER = "\n\n## 시스템 문맥 (참고용, 소스 근거가 우선)\n";

    /** Characters of everything but the grounding (for the token budget). */
    public int overheadChars(Pass pass) {
        int n = 0;
        for (Message m : messages(pass, "")) {
            n += m.content().length();
        }
        return n + JsonUtil.toJson(schema(pass)).length();
    }
}
