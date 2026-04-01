package io.copaw4j.core.service;

import io.agentscope.core.model.*;
import io.copaw4j.core.model.ModelConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LLM Model Provider for CoPaw4J.
 * Creates and manages Model instances based on CoPaw configuration.
 *
 * <p>Supported providers:
 * <ul>
 *   <li>openai - OpenAI GPT models</li>
 *   <li>dashscope - Alibaba DashScope (Qwen)</li>
 *   <li>gemini - Google Gemini</li>
 *   <li>anthropic - Anthropic Claude</li>
 *   <li>ollama - Ollama local models</li>
 * </ul>
 */
@Slf4j
@Service
public class ModelProviderService {

    private final Map<String, Model> modelCache = new ConcurrentHashMap<>();

    /**
     * Create a Model instance based on configuration.
     *
     * @param provider The provider type (openai, dashscope, gemini, etc.)
     * @param modelName The model name
     * @param apiKey The API key
     * @param baseUrl The base URL (optional, for custom endpoints)
     * @return Model instance
     */
    public Model createModel(String provider, String modelName, String apiKey, String baseUrl) {
        String cacheKey = provider + ":" + modelName + ":" + (baseUrl != null ? baseUrl : "default");

        return modelCache.computeIfAbsent(cacheKey, k -> {
            log.info("Creating model: provider={}, model={}, baseUrl={}", provider, modelName, baseUrl);
            return buildModel(provider, modelName, apiKey, baseUrl);
        });
    }

    /**
     * Create a Model instance from ModelConfig.
     *
     * @param config The model configuration
     * @return Model instance
     */
    public Model createModel(ModelConfig config) {
        if (config == null) {
            return createDefaultModel();
        }
        return createModel(config.getProvider(), config.getModel(), config.getApiKey(), config.getBaseUrl());
    }

    /**
     * Create a Model instance with GenerateOptions.
     *
     * @param provider The provider type
     * @param modelName The model name
     * @param apiKey The API key
     * @param baseUrl The base URL (optional)
     * @param options Generation options (temperature, maxTokens, etc.)
     * @return Model instance with options
     */
    public Model createModel(String provider, String modelName, String apiKey, String baseUrl, GenerateOptions options) {
        Model model = createModel(provider, modelName, apiKey, baseUrl);
        // Note: The options are typically applied during the call(), not baked into the model
        return model;
    }

    /**
     * Get cached model or create new one.
     *
     * @param agentId The agent ID
     * @param config The model configuration
     * @return Model instance
     */
    public Model getOrCreateModel(String agentId, ModelConfig config) {
        String cacheKey = agentId + ":" + (config != null ? config.getProvider() + ":" + config.getModel() : "default");
        return modelCache.computeIfAbsent(cacheKey, k -> createModel(config != null ? config : createDefaultConfig()));
    }

    /**
     * Clear model cache.
     */
    public void clearCache() {
        modelCache.clear();
        log.info("Model cache cleared");
    }

    /**
     * Remove specific model from cache.
     *
     * @param agentId The agent ID
     */
    public void removeModel(String agentId) {
        modelCache.entrySet().removeIf(e -> e.getKey().startsWith(agentId + ":"));
        log.info("Removed models for agent: {}", agentId);
    }

    private Model buildModel(String provider, String modelName, String apiKey, String baseUrl) {
        if (provider == null) {
            provider = "openai";
        }

        switch (provider.toLowerCase()) {
            case "openai":
                return createOpenAIModel(modelName, apiKey, baseUrl);
            case "dashscope":
            case "qwen":
                return createDashScopeModel(modelName, apiKey);
            case "gemini":
                return createGeminiModel(modelName, apiKey, baseUrl);
            case "anthropic":
                return createAnthropicModel(modelName, apiKey);
            case "ollama":
                return createOllamaModel(modelName, baseUrl);
            case "deepseek":
                return createDeepSeekModel(modelName, apiKey, baseUrl);
            case "glm":
                return createGLMModel(modelName, apiKey, baseUrl);
            default:
                log.warn("Unknown provider '{}', defaulting to OpenAI", provider);
                return createOpenAIModel(modelName != null ? modelName : "gpt-4o-mini", apiKey, baseUrl);
        }
    }

    private Model createOpenAIModel(String modelName, String apiKey, String baseUrl) {
        OpenAIChatModel.Builder builder = OpenAIChatModel.builder()
                .apiKey(getEffectiveApiKey(apiKey, "OPENAI_API_KEY"))
                .modelName(modelName != null ? modelName : "gpt-4o-mini");

        if (baseUrl != null && !baseUrl.isEmpty()) {
            builder.baseUrl(baseUrl);
        }

        return builder.build();
    }

    private Model createDashScopeModel(String modelName, String apiKey) {
        return DashScopeChatModel.builder()
                .apiKey(getEffectiveApiKey(apiKey, "DASHSCOPE_API_KEY"))
                .modelName(modelName != null ? modelName : "qwen-plus")
                .build();
    }

    private Model createGeminiModel(String modelName, String apiKey, String baseUrl) {
        GeminiChatModel.Builder builder = GeminiChatModel.builder()
                .apiKey(getEffectiveApiKey(apiKey, "GEMINI_API_KEY"))
                .modelName(modelName != null ? modelName : "gemini-2.0-flash");

        return builder.build();
    }

    private Model createAnthropicModel(String modelName, String apiKey) {
        return AnthropicChatModel.builder()
                .apiKey(getEffectiveApiKey(apiKey, "ANTHROPIC_API_KEY"))
                .modelName(modelName != null ? modelName : "claude-sonnet-4-20250514")
                .build();
    }

    private Model createOllamaModel(String modelName, String baseUrl) {
        return OllamaChatModel.builder()
                .modelName(modelName != null ? modelName : "llama3")
                .baseUrl(baseUrl != null ? baseUrl : "http://localhost:11434")
                .build();
    }

    private Model createDeepSeekModel(String modelName, String apiKey, String baseUrl) {
        // DeepSeek is compatible with OpenAI API
        OpenAIChatModel.Builder builder = OpenAIChatModel.builder()
                .apiKey(getEffectiveApiKey(apiKey, "DEEPSEEK_API_KEY"))
                .modelName(modelName != null ? modelName : "deepseek-chat")
                .baseUrl(baseUrl != null ? baseUrl : "https://api.deepseek.com");

        return builder.build();
    }

    private Model createGLMModel(String modelName, String apiKey, String baseUrl) {
        // GLM is compatible with OpenAI API
        OpenAIChatModel.Builder builder = OpenAIChatModel.builder()
                .apiKey(getEffectiveApiKey(apiKey, "ZHIPUAI_API_KEY"))
                .modelName(modelName != null ? modelName : "glm-4")
                .baseUrl(baseUrl != null ? baseUrl : "https://open.bigmodel.cn/api/paas/v4");

        return builder.build();
    }

    /**
     * Get effective API key - use provided key if non-empty, otherwise fallback to environment variable.
     */
    private String getEffectiveApiKey(String providedKey, String envVarName) {
        if (providedKey != null && !providedKey.isEmpty()) {
            return providedKey;
        }
        String envKey = System.getenv(envVarName);
        return envKey != null ? envKey : "";
    }

    private Model createDefaultModel() {
        log.info("Creating default model (OpenAI gpt-4o-mini)");
        return createOpenAIModel("gpt-4o-mini", System.getenv("OPENAI_API_KEY"), null);
    }

    private ModelConfig createDefaultConfig() {
        ModelConfig config = new ModelConfig();
        config.setProvider("openai");
        config.setModel("gpt-4o-mini");
        return config;
    }
}