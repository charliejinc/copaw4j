package io.copaw4j.core.service.provider.builtin;

import io.copaw4j.core.model.provider.ModelInfo;
import io.copaw4j.core.model.provider.ProviderInfo;
import io.copaw4j.core.service.provider.AbstractProvider;
import io.copaw4j.core.service.provider.Provider;

import java.util.Arrays;
import java.util.List;

/**
 * Factory for all built-in providers.
 */
public class BuiltinProviders {

    public static List<Provider> getAll() {
        return Arrays.asList(
                createCoPawLocal(),
                createDashScope(),
                createOpenAI(),
                createDeepSeek(),
                createAnthropic(),
                createGemini(),
                createOllama(),
                createLMStudio(),
                createModelScope(),
                createAzureOpenAI(),
                createKimiCn(),
                createKimiIntl(),
                createMinimax(),
                createMinimaxCn()
        );
    }

    private static Provider createCoPawLocal() {
        return new AbstractProvider(
                "copaw-local", "CoPaw Local", "", "", "", "OpenAIChatModel",
                List.of(), null
        ) {
            @Override
            public ProviderInfo getInfo() {
                return ProviderInfo.builder()
                        .id(id).name(name).baseUrl(baseUrl).apiKey("").chatModel(chatModel)
                        .models(List.of()).extraModels(List.of()).isCustom(false).isLocal(true)
                        .supportModelDiscovery(false).supportConnectionCheck(false)
                        .freezeUrl(false).requireApiKey(false).build();
            }
        };
    }

    private static Provider createDashScope() {
        return new AbstractProvider(
                "dashscope", "DashScope", "https://dashscope.aliyuncs.com/compatible-mode/v1",
                "", "sk-", "OpenAIChatModel",
                Arrays.asList(
                        ModelInfo.builder().id("qwen3-max").name("Qwen3 Max").supportsImage(false).supportsVideo(false).probeSource("documentation").build(),
                        ModelInfo.builder().id("qwen3-235b-a22b-thinking-2507").name("Qwen3 235B A22B Thinking").supportsImage(false).supportsVideo(false).probeSource("documentation").build(),
                        ModelInfo.builder().id("qwen-plus").name("Qwen Plus").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("qwen-plus-2024-11-15").name("Qwen Plus 2024-11-15").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("qwen-turbo").name("Qwen Turbo").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("qwen-max").name("Qwen Max").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("qwen-long").name("Qwen Long").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("qwen-vl-max").name("Qwen VL Max").supportsImage(true).supportsVideo(false).probeSource("documentation").build(),
                        ModelInfo.builder().id("qwen-vl-plus").name("Qwen VL Plus").supportsImage(true).supportsVideo(false).probeSource("documentation").build(),
                        ModelInfo.builder().id("qwen2.5-coder-32b-instruct").name("Qwen2.5 Coder 32B Instruct").supportsImage(false).supportsVideo(false).probeSource("documentation").build(),
                        ModelInfo.builder().id("qwen2.5-72b-instruct").name("Qwen2.5 72B Instruct").supportsImage(false).supportsVideo(false).probeSource("documentation").build()
                ),
                null
        ) {
            { freezeUrl = true; }

            @Override
            public ProviderInfo getInfo() {
                return ProviderInfo.builder()
                        .id(id).name(name).baseUrl(baseUrl).apiKey(maskApiKey())
                        .apiKeyPrefix(apiKeyPrefix).chatModel(chatModel).models(models)
                        .extraModels(extraModels).isCustom(false).isLocal(false)
                        .supportModelDiscovery(false).supportConnectionCheck(true)
                        .freezeUrl(true).requireApiKey(true).generateKwargs(generateKwargs).build();
            }
        };
    }

    private static Provider createOpenAI() {
        return new AbstractProvider(
                "openai", "OpenAI", "https://api.openai.com/v1", "", "sk-", "OpenAIChatModel",
                Arrays.asList(
                        ModelInfo.builder().id("gpt-4o").name("GPT-4o").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("gpt-4o-mini").name("GPT-4o Mini").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("gpt-4.1").name("GPT-4.1").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("gpt-4.1-mini").name("GPT-4.1 Mini").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("gpt-4.1-nano").name("GPT-4.1 Nano").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("o3").name("o3").supportsImage(true).supportsVideo(false).probeSource("documentation").build(),
                        ModelInfo.builder().id("o4-mini").name("o4-mini").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("gpt-5").name("GPT-5").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("gpt-5-mini").name("GPT-5 Mini").supportsImage(true).supportsVideo(true).probeSource("documentation").build()
                ),
                null
        ) {
            { freezeUrl = true; }

            @Override
            public ProviderInfo getInfo() {
                return ProviderInfo.builder()
                        .id(id).name(name).baseUrl(baseUrl).apiKey(maskApiKey())
                        .apiKeyPrefix(apiKeyPrefix).chatModel(chatModel).models(models)
                        .extraModels(extraModels).isCustom(false).isLocal(false)
                        .supportModelDiscovery(true).supportConnectionCheck(true)
                        .freezeUrl(true).requireApiKey(true).generateKwargs(generateKwargs).build();
            }
        };
    }

    private static Provider createDeepSeek() {
        return new AbstractProvider(
                "deepseek", "DeepSeek", "https://api.deepseek.com", "", "sk-", "OpenAIChatModel",
                Arrays.asList(
                        ModelInfo.builder().id("deepseek-chat").name("DeepSeek Chat").supportsImage(false).supportsVideo(false).probeSource("documentation").build(),
                        ModelInfo.builder().id("deepseek-reasoner").name("DeepSeek Reasoner").supportsImage(false).supportsVideo(false).probeSource("documentation").build()
                ),
                null
        ) {
            { freezeUrl = true; }

            @Override
            public ProviderInfo getInfo() {
                return ProviderInfo.builder()
                        .id(id).name(name).baseUrl(baseUrl).apiKey(maskApiKey())
                        .apiKeyPrefix(apiKeyPrefix).chatModel(chatModel).models(models)
                        .extraModels(extraModels).isCustom(false).isLocal(false)
                        .supportModelDiscovery(false).supportConnectionCheck(true)
                        .freezeUrl(true).requireApiKey(true).generateKwargs(generateKwargs).build();
            }
        };
    }

    private static Provider createAnthropic() {
        return new AbstractProvider(
                "anthropic", "Anthropic", "https://api.anthropic.com", "", "sk-ant-", "AnthropicChatModel",
                Arrays.asList(
                        ModelInfo.builder().id("claude-sonnet-4-20250514").name("Claude Sonnet 4").supportsImage(true).supportsVideo(false).probeSource("documentation").build(),
                        ModelInfo.builder().id("claude-3-5-sonnet-20241022").name("Claude 3.5 Sonnet").supportsImage(true).supportsVideo(false).probeSource("documentation").build(),
                        ModelInfo.builder().id("claude-3-5-haiku-20241022").name("Claude 3.5 Haiku").supportsImage(true).supportsVideo(false).probeSource("documentation").build(),
                        ModelInfo.builder().id("claude-3-opus-20240229").name("Claude 3 Opus").supportsImage(true).supportsVideo(false).probeSource("documentation").build(),
                        ModelInfo.builder().id("claude-3-haiku-20240307").name("Claude 3 Haiku").supportsImage(true).supportsVideo(false).probeSource("documentation").build()
                ),
                null
        ) {
            { freezeUrl = true; }

            @Override
            public ProviderInfo getInfo() {
                return ProviderInfo.builder()
                        .id(id).name(name).baseUrl(baseUrl).apiKey(maskApiKey())
                        .apiKeyPrefix(apiKeyPrefix).chatModel(chatModel).models(models)
                        .extraModels(extraModels).isCustom(false).isLocal(false)
                        .supportModelDiscovery(false).supportConnectionCheck(true)
                        .freezeUrl(true).requireApiKey(true).generateKwargs(generateKwargs).build();
            }
        };
    }

    private static Provider createGemini() {
        return new AbstractProvider(
                "gemini", "Google Gemini", "https://generativelanguage.googleapis.com", "", "", "GeminiChatModel",
                Arrays.asList(
                        ModelInfo.builder().id("gemini-2.5-pro").name("Gemini 2.5 Pro").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("gemini-2.5-flash").name("Gemini 2.5 Flash").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("gemini-2.0-flash").name("Gemini 2.0 Flash").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("gemini-1.5-pro").name("Gemini 1.5 Pro").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("gemini-1.5-flash").name("Gemini 1.5 Flash").supportsImage(true).supportsVideo(true).probeSource("documentation").build()
                ),
                null
        ) {
            { freezeUrl = true; supportModelDiscovery = true; }

            @Override
            public ProviderInfo getInfo() {
                return ProviderInfo.builder()
                        .id(id).name(name).baseUrl(baseUrl).apiKey(maskApiKey())
                        .apiKeyPrefix(apiKeyPrefix).chatModel(chatModel).models(models)
                        .extraModels(extraModels).isCustom(false).isLocal(false)
                        .supportModelDiscovery(true).supportConnectionCheck(true)
                        .freezeUrl(true).requireApiKey(false).generateKwargs(generateKwargs).build();
            }
        };
    }

    private static Provider createOllama() {
        return new AbstractProvider(
                "ollama", "Ollama", "http://localhost:11434/v1", "", "", "OpenAIChatModel",
                List.of(),
                new java.util.HashMap<>(java.util.Map.of("max_tokens", Integer.MAX_VALUE))
        ) {
            { requireApiKey = false; supportModelDiscovery = true; supportConnectionCheck = false; }

            @Override
            public ProviderInfo getInfo() {
                return ProviderInfo.builder()
                        .id(id).name(name).baseUrl(baseUrl).apiKey("")
                        .apiKeyPrefix("").chatModel(chatModel).models(models)
                        .extraModels(extraModels).isCustom(false).isLocal(true)
                        .supportModelDiscovery(true).supportConnectionCheck(false)
                        .freezeUrl(false).requireApiKey(false).generateKwargs(generateKwargs).build();
            }
        };
    }

    private static Provider createLMStudio() {
        return new AbstractProvider(
                "lmstudio", "LM Studio", "http://localhost:1234/v1", "", "", "OpenAIChatModel",
                List.of(),
                new java.util.HashMap<>(java.util.Map.of("max_tokens", Integer.MAX_VALUE))
        ) {
            { requireApiKey = false; supportModelDiscovery = true; supportConnectionCheck = false; }

            @Override
            public ProviderInfo getInfo() {
                return ProviderInfo.builder()
                        .id(id).name(name).baseUrl(baseUrl).apiKey("")
                        .apiKeyPrefix("").chatModel(chatModel).models(models)
                        .extraModels(extraModels).isCustom(false).isLocal(true)
                        .supportModelDiscovery(true).supportConnectionCheck(false)
                        .freezeUrl(false).requireApiKey(false).generateKwargs(generateKwargs).build();
            }
        };
    }

    private static Provider createModelScope() {
        return new AbstractProvider(
                "modelscope", "ModelScope", "https://api-inference.modelscope.cn/v1", "", "ms-", "OpenAIChatModel",
                Arrays.asList(
                        ModelInfo.builder().id("Qwen/Qwen3.5-122B-A10B").name("Qwen3.5-122B-A10B").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("ZhipuAI/GLM-5").name("GLM-5").supportsImage(false).supportsVideo(false).probeSource("documentation").build()
                ),
                null
        ) {
            { freezeUrl = true; }

            @Override
            public ProviderInfo getInfo() {
                return ProviderInfo.builder()
                        .id(id).name(name).baseUrl(baseUrl).apiKey(maskApiKey())
                        .apiKeyPrefix(apiKeyPrefix).chatModel(chatModel).models(models)
                        .extraModels(extraModels).isCustom(false).isLocal(false)
                        .supportModelDiscovery(false).supportConnectionCheck(true)
                        .freezeUrl(true).requireApiKey(true).generateKwargs(generateKwargs).build();
            }
        };
    }

    private static Provider createAzureOpenAI() {
        return new AbstractProvider(
                "azure-openai", "Azure OpenAI", "", "", "", "OpenAIChatModel",
                Arrays.asList(
                        ModelInfo.builder().id("gpt-4o").name("GPT-4o").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("gpt-4o-mini").name("GPT-4o Mini").supportsImage(true).supportsVideo(true).probeSource("documentation").build()
                ),
                null
        ) {
            { supportModelDiscovery = true; }

            @Override
            public ProviderInfo getInfo() {
                return ProviderInfo.builder()
                        .id(id).name(name).baseUrl(baseUrl).apiKey(maskApiKey())
                        .apiKeyPrefix(apiKeyPrefix).chatModel(chatModel).models(models)
                        .extraModels(extraModels).isCustom(false).isLocal(false)
                        .supportModelDiscovery(true).supportConnectionCheck(true)
                        .freezeUrl(false).requireApiKey(true).generateKwargs(generateKwargs).build();
            }
        };
    }

    private static Provider createKimiCn() {
        return new AbstractProvider(
                "kimi-cn", "Kimi (China)", "https://api.moonshot.cn/v1", "", "", "OpenAIChatModel",
                Arrays.asList(
                        ModelInfo.builder().id("kimi-k2.5").name("Kimi K2.5").supportsImage(true).supportsVideo(true).probeSource("documentation").build(),
                        ModelInfo.builder().id("moonshot-v1-8k").name("Moonshot V1 8K").supportsImage(false).supportsVideo(false).probeSource("documentation").build(),
                        ModelInfo.builder().id("moonshot-v1-32k").name("Moonshot V1 32K").supportsImage(false).supportsVideo(false).probeSource("documentation").build()
                ),
                null
        ) {
            { freezeUrl = true; }

            @Override
            public ProviderInfo getInfo() {
                return ProviderInfo.builder()
                        .id(id).name(name).baseUrl(baseUrl).apiKey(maskApiKey())
                        .apiKeyPrefix(apiKeyPrefix).chatModel(chatModel).models(models)
                        .extraModels(extraModels).isCustom(false).isLocal(false)
                        .supportModelDiscovery(false).supportConnectionCheck(true)
                        .freezeUrl(true).requireApiKey(true).generateKwargs(generateKwargs).build();
            }
        };
    }

    private static Provider createKimiIntl() {
        return new AbstractProvider(
                "kimi-intl", "Kimi (International)", "https://api.moonshot.ai/v1", "", "", "OpenAIChatModel",
                Arrays.asList(
                        ModelInfo.builder().id("kimi-k2.5").name("Kimi K2.5").supportsImage(true).supportsVideo(true).probeSource("documentation").build()
                ),
                null
        ) {
            { freezeUrl = true; }

            @Override
            public ProviderInfo getInfo() {
                return ProviderInfo.builder()
                        .id(id).name(name).baseUrl(baseUrl).apiKey(maskApiKey())
                        .apiKeyPrefix(apiKeyPrefix).chatModel(chatModel).models(models)
                        .extraModels(extraModels).isCustom(false).isLocal(false)
                        .supportModelDiscovery(false).supportConnectionCheck(true)
                        .freezeUrl(true).requireApiKey(true).generateKwargs(generateKwargs).build();
            }
        };
    }

    private static Provider createMinimax() {
        return new AbstractProvider(
                "minimax", "MiniMax (International)", "https://api.minimax.io/anthropic", "", "", "AnthropicChatModel",
                Arrays.asList(
                        ModelInfo.builder().id("MiniMax-M2.5").name("MiniMax M2.5").supportsImage(false).supportsVideo(false).probeSource("documentation").build(),
                        ModelInfo.builder().id("MiniMax-M2.7").name("MiniMax M2.7").supportsImage(false).supportsVideo(false).probeSource("documentation").build()
                ),
                null
        ) {
            { freezeUrl = true; }

            @Override
            public ProviderInfo getInfo() {
                return ProviderInfo.builder()
                        .id(id).name(name).baseUrl(baseUrl).apiKey(maskApiKey())
                        .apiKeyPrefix(apiKeyPrefix).chatModel(chatModel).models(models)
                        .extraModels(extraModels).isCustom(false).isLocal(false)
                        .supportModelDiscovery(false).supportConnectionCheck(true)
                        .freezeUrl(true).requireApiKey(true).generateKwargs(generateKwargs).build();
            }
        };
    }

    private static Provider createMinimaxCn() {
        return new AbstractProvider(
                "minimax-cn", "MiniMax (China)", "https://api.minimaxi.com/anthropic", "", "", "AnthropicChatModel",
                Arrays.asList(
                        ModelInfo.builder().id("MiniMax-M2.5").name("MiniMax M2.5").supportsImage(false).supportsVideo(false).probeSource("documentation").build(),
                        ModelInfo.builder().id("MiniMax-M2.7").name("MiniMax M2.7").supportsImage(false).supportsVideo(false).probeSource("documentation").build()
                ),
                null
        ) {
            { freezeUrl = true; supportConnectionCheck = false; }

            @Override
            public ProviderInfo getInfo() {
                return ProviderInfo.builder()
                        .id(id).name(name).baseUrl(baseUrl).apiKey(maskApiKey())
                        .apiKeyPrefix(apiKeyPrefix).chatModel(chatModel).models(models)
                        .extraModels(extraModels).isCustom(false).isLocal(false)
                        .supportModelDiscovery(false).supportConnectionCheck(false)
                        .freezeUrl(true).requireApiKey(true).generateKwargs(generateKwargs).build();
            }
        };
    }
}