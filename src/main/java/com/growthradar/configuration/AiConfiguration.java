package com.growthradar.configuration;

import com.growthradar.configuration.properties.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.anthropic.api.AnthropicApi;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaOptions;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.lang.Nullable;

/**
 * Manually wires a {@link ChatClient} for the AI provider selected via {@code app.ai.provider}.
 *
 * <p>Supported providers: {@code openai}, {@code anthropic}, {@code ollama}.
 * Returns {@code null} (no bean) when provider is {@code none} — Spring then injects
 * {@code null} into {@link com.growthradar.audit.WebsiteAuditAnalyzer}, which falls
 * back to heuristic scoring automatically.
 */
@Slf4j
@Configuration
public class AiConfiguration {

    /**
     * Returns the configured {@link ChatClient}, or {@code null} if no LLM is configured.
     * Inject with {@code @Autowired(required = false)} to handle the null case.
     */
    @Bean(name = "auditChatClient")
    @Nullable
    public ChatClient auditChatClient(AppProperties props) {
        AppProperties.Ai ai = props.ai();
        if (ai == null) return null;

        String provider = ai.provider() != null ? ai.provider().toLowerCase() : "none";

        return switch (provider) {
            case "openai"    -> buildOpenAi(ai);
            case "anthropic" -> buildAnthropic(ai);
            case "ollama"    -> buildOllama(ai);
            default -> {
                log.info("[AI] No LLM provider configured (app.ai.provider={}). Heuristic scoring active.", provider);
                yield null;
            }
        };
    }

    @Nullable
    private ChatClient buildOpenAi(AppProperties.Ai ai) {
        if (ai.openAiApiKey() == null || ai.openAiApiKey().isBlank()) {
            log.warn("[AI] Provider=openai but OPENAI_API_KEY is not set. Falling back to heuristic.");
            return null;
        }
        OpenAiApi openAiApi = OpenAiApi.builder()
                .apiKey(ai.openAiApiKey())
                .build();
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model("gpt-4o-mini")
                .temperature(0.2)
                .build();
        ChatModel model = OpenAiChatModel.builder()
                .openAiApi(openAiApi)
                .defaultOptions(options)
                .build();
        log.info("[AI] OpenAI ChatClient initialised (model: gpt-4o-mini)");
        return ChatClient.builder(model).build();
    }

    @Nullable
    private ChatClient buildAnthropic(AppProperties.Ai ai) {
        if (ai.anthropicApiKey() == null || ai.anthropicApiKey().isBlank()) {
            log.warn("[AI] Provider=anthropic but ANTHROPIC_API_KEY is not set. Falling back to heuristic.");
            return null;
        }
        AnthropicApi anthropicApi = AnthropicApi.builder()
                .apiKey(ai.anthropicApiKey())
                .build();
        AnthropicChatOptions options = AnthropicChatOptions.builder()
                .model("claude-3-haiku-20240307")
                .maxTokens(1024)
                .build();
        ChatModel model = AnthropicChatModel.builder()
                .anthropicApi(anthropicApi)
                .defaultOptions(options)
                .build();
        log.info("[AI] Anthropic ChatClient initialised (model: claude-3-haiku-20240307)");
        return ChatClient.builder(model).build();
    }

    @Nullable
    private ChatClient buildOllama(AppProperties.Ai ai) {
        String baseUrl = ai.ollamaBaseUrl() != null ? ai.ollamaBaseUrl() : "http://localhost:11434";
        String modelName = ai.ollamaModel() != null ? ai.ollamaModel() : "llama3.2";
        OllamaApi ollamaApi = OllamaApi.builder()
                .baseUrl(baseUrl)
                .build();
        OllamaOptions options = OllamaOptions.builder()
                .model(modelName)
                .build();
        ChatModel chatModel = OllamaChatModel.builder()
                .ollamaApi(ollamaApi)
                .defaultOptions(options)
                .build();
        log.info("[AI] Ollama ChatClient initialised (base-url: {}, model: {})", baseUrl, modelName);
        return ChatClient.builder(chatModel).build();
    }
}
