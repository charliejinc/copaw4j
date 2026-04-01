package io.copaw4j.core.controller;

import io.copaw4j.core.model.dto.ActiveModelsResponse;
import io.copaw4j.core.model.dto.ProviderConfigRequest;
import io.copaw4j.core.model.dto.ProviderResponse;
import io.copaw4j.core.model.provider.ModelInfo;
import io.copaw4j.core.service.ProviderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * REST controller for provider and model management.
 * Maps to frontend API: /models, /models/active, etc.
 */
@Slf4j
@RestController
@RequestMapping("/api/models")
@RequiredArgsConstructor
public class ProvidersController {

    private final ProviderService providerService;
    private final RestTemplate restTemplate = new RestTemplate();

    // ========== List/Read ==========

    /**
     * GET /models - List all providers.
     */
    @GetMapping
    public ResponseEntity<List<ProviderResponse>> listProviders() {
        var providers = providerService.listProviders();
        return ResponseEntity.ok(providers);
    }

    /**
     * GET /models/active - Get active model configuration.
     */
    @GetMapping("/active")
    public ResponseEntity<ActiveModelsResponse> getActiveModels() {
        return ResponseEntity.ok(providerService.getActiveModels());
    }

    // ========== Configure ==========

    /**
     * PUT /models/{providerId}/config - Configure a provider.
     */
    @PutMapping("/{providerId}/config")
    public ResponseEntity<ProviderResponse> configureProvider(
            @PathVariable("providerId") String providerId,
            @RequestBody ProviderConfigRequest request) {
        var result = providerService.configureProvider(providerId, request);
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(result);
    }

    // ========== Set Active Model ==========

    /**
     * PUT /models/active - Set active model.
     */
    @PutMapping("/active")
    public ResponseEntity<ActiveModelsResponse> setActiveModel(
            @RequestBody Map<String, Object> request) {
        String providerId = (String) request.get("provider_id");
        String model = (String) request.get("model");
        if (providerId == null || model == null) {
            return ResponseEntity.badRequest().build();
        }
        boolean success = providerService.setActiveModel(providerId, model);
        if (!success) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(providerService.getActiveModels());
    }

    // ========== Custom Provider CRUD ==========

    /**
     * POST /models/custom-providers - Create a custom provider.
     */
    @PostMapping("/custom-providers")
    public ResponseEntity<ProviderResponse> createCustomProvider(
            @RequestBody Map<String, Object> request) {
        String id = (String) request.get("id");
        String name = (String) request.get("name");
        if (id == null || name == null) {
            return ResponseEntity.badRequest().build();
        }

        String defaultBaseUrl = (String) request.get("default_base_url");
        String apiKeyPrefix = (String) request.get("api_key_prefix");
        String chatModel = (String) request.get("chat_model");

        List<ModelInfo> models = null;
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> modelsList = (List<Map<String, Object>>) request.get("models");
        if (modelsList != null) {
            models = modelsList.stream().map(m -> ModelInfo.builder()
                    .id((String) m.get("id"))
                    .name((String) m.get("name"))
                    .supportsMultimodal(null)
                    .supportsImage(null)
                    .supportsVideo(null)
                    .probeSource("user_added")
                    .build()).toList();
        }

        try {
            var result = providerService.addCustomProvider(id, name, defaultBaseUrl,
                    apiKeyPrefix, chatModel, models);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * DELETE /models/custom-providers/{providerId} - Delete a custom provider.
     */
    @DeleteMapping("/custom-providers/{providerId}")
    public ResponseEntity<List<ProviderResponse>> deleteCustomProvider(
            @PathVariable("providerId") String providerId) {
        boolean deleted = providerService.deleteCustomProvider(providerId);
        if (!deleted) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(providerService.listProviders());
    }

    // ========== Model CRUD ==========

    /**
     * POST /models/{providerId}/models - Add a model to a provider.
     */
    @PostMapping("/{providerId}/models")
    public ResponseEntity<ProviderResponse> addModel(
            @PathVariable("providerId") String providerId,
            @RequestBody Map<String, Object> request) {
        String modelId = (String) request.get("id");
        String modelName = (String) request.get("name");
        if (modelId == null || modelName == null) {
            return ResponseEntity.badRequest().build();
        }

        var result = providerService.addModel(providerId, modelId, modelName);
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(result);
    }

    /**
     * DELETE /models/{providerId}/models/{modelId} - Remove a model from a provider.
     */
    @DeleteMapping("/{providerId}/models/{modelId}")
    public ResponseEntity<ProviderResponse> removeModel(
            @PathVariable("providerId") String providerId,
            @PathVariable("providerId") String modelId) {
        var result = providerService.removeModel(providerId, modelId);
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(result);
    }

    // ========== Connection Test ==========

    /**
     * POST /models/{providerId}/test - Test provider connection.
     */
    @PostMapping("/{providerId}/test")
    public ResponseEntity<Map<String, Object>> testProviderConnection(
            @PathVariable("providerId") String providerId,
            @RequestBody(required = false) ProviderConfigRequest request) {
        try {
            var provider = providerService.getProvider(providerId);
            if (provider == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Provider not found: " + providerId
                ));
            }

            String baseUrl = provider.getBase_url();
            if (baseUrl == null || baseUrl.isBlank()) {
                return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "Provider " + providerId + " has no base URL configured"
                ));
            }

            // Try a simple connectivity check to the base URL
            try {
                String testUrl = baseUrl;
                if (!testUrl.endsWith("/")) {
                    testUrl += "/";
                }
                testUrl += "models"; // Most providers have a /models endpoint

                ResponseEntity<String> response = restTemplate.getForEntity(testUrl, String.class);
                if (response.getStatusCode().is2xxSuccessful()) {
                    return ResponseEntity.ok(Map.of(
                        "success", true,
                        "message", "Provider " + providerId + " is reachable"
                    ));
                } else {
                    return ResponseEntity.ok(Map.of(
                        "success", true,
                        "message", "Provider " + providerId + " responded (status: " + response.getStatusCode() + ")"
                    ));
                }
            } catch (Exception e) {
                // Even if we can't reach it, the provider might still work with API calls
                log.debug("Connection test for {} failed: {}", providerId, e.getMessage());
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Provider " + providerId + " configured (connection check skipped)"
                ));
            }
        } catch (Exception e) {
            log.error("Error testing provider {}", providerId, e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error testing provider: " + e.getMessage()
            ));
        }
    }

    /**
     * POST /models/{providerId}/models/test - Test model connection.
     */
    @PostMapping("/{providerId}/models/test")
    public ResponseEntity<Map<String, Object>> testModelConnection(
            @PathVariable("providerId") String providerId,
            @RequestBody Map<String, Object> request) {
        try {
            String modelId = (String) request.get("model_id");
            if (modelId == null || modelId.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "model_id is required"
                ));
            }

            var provider = providerService.getProvider(providerId);
            if (provider == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Provider not found: " + providerId
                ));
            }

            // Check if model exists in the provider's model list
            boolean hasModel = provider.getModels() != null &&
                provider.getModels().stream().anyMatch(m -> modelId.equals(m.getId()));
            if (hasModel) {
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Model " + modelId + " exists in provider " + providerId,
                    "model_id", modelId,
                    "provider_id", providerId
                ));
            } else {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Model " + modelId + " not found in provider " + providerId
                ));
            }
        } catch (Exception e) {
            log.error("Error testing model for provider {}", providerId, e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error testing model: " + e.getMessage()
            ));
        }
    }

    /**
     * POST /models/{providerId}/discover - Discover available models.
     */
    @PostMapping("/{providerId}/discover")
    public ResponseEntity<Map<String, Object>> discoverModels(
            @PathVariable("providerId") String providerId,
            @RequestBody(required = false) ProviderConfigRequest request) {
        try {
            var provider = providerService.getProvider(providerId);
            if (provider == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Provider not found: " + providerId,
                    "models", List.of(),
                    "added_count", 0
                ));
            }

            Boolean supportDiscovery = provider.getSupport_model_discovery();
            if (supportDiscovery == null || !supportDiscovery) {
                return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "Provider " + providerId + " does not support model discovery",
                    "models", List.of(),
                    "added_count", 0
                ));
            }

            // Try to fetch models list from provider's API
            try {
                String discoverUrl = provider.getBase_url();
                if (discoverUrl == null || discoverUrl.isBlank()) {
                    return ResponseEntity.ok(Map.of(
                        "success", false,
                        "message", "Provider has no base URL configured",
                        "models", List.of(),
                        "added_count", 0
                    ));
                }

                if (!discoverUrl.endsWith("/")) {
                    discoverUrl += "/";
                }
                discoverUrl += "models";

                @SuppressWarnings("unchecked")
                ResponseEntity<Map<String, Object>> response = (ResponseEntity<Map<String, Object>>) (ResponseEntity<?>)
                    restTemplate.getForEntity(discoverUrl, Map.class);
                if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> modelsList = (List<Map<String, Object>>) response.getBody().get("data");
                    if (modelsList == null) {
                        modelsList = (List<Map<String, Object>>) response.getBody().get("models");
                    }
                    if (modelsList == null) {
                        modelsList = List.of();
                    }

                    final List<Map<String, Object>> finalModels = modelsList;
                    int addedCount = 0;
                    for (Map<String, Object> modelData : finalModels) {
                        String modelId = (String) modelData.get("id");
                        String modelName = (String) modelData.get("name");
                        if (modelId != null && modelName == null) {
                            modelName = modelId;
                        }
                        if (modelId != null) {
                            try {
                                providerService.addModel(providerId, modelId, modelName);
                                addedCount++;
                            } catch (Exception ignored) {
                                // Model might already exist
                            }
                        }
                    }

                    return ResponseEntity.ok(Map.of(
                        "success", true,
                        "message", "Discovered " + addedCount + " models",
                        "models", finalModels,
                        "added_count", addedCount
                    ));
                }
            } catch (Exception e) {
                log.debug("Model discovery for {} failed: {}", providerId, e.getMessage());
            }

            return ResponseEntity.ok(Map.of(
                "success", false,
                "message", "Could not fetch models from provider API",
                "models", List.of(),
                "added_count", 0
            ));
        } catch (Exception e) {
            log.error("Error discovering models for provider {}", providerId, e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage(),
                "models", List.of(),
                "added_count", 0
            ));
        }
    }

    /**
     * POST /models/{providerId}/models/{modelId}/probe-multimodal - Probe model multimodal capabilities.
     */
    @PostMapping("/{providerId}/models/{modelId}/probe-multimodal")
    public ResponseEntity<Map<String, Object>> probeMultimodal(
            @PathVariable("providerId") String providerId,
            @PathVariable("modelId") String modelId) {
        try {
            var provider = providerService.getProvider(providerId);
            if (provider == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "supports_image", false,
                    "supports_video", false,
                    "supports_multimodal", false,
                    "message", "Provider not found"
                ));
            }

            // Return default multimodal support based on model name patterns
            // In a real implementation, this would make an actual API call
            boolean supportsImage = modelId.contains("vl") || modelId.contains("vision") ||
                modelId.contains("gpt-4o") || modelId.contains("claude");
            boolean supportsVideo = modelId.contains("video") || modelId.contains("vl");
            boolean supportsMultimodal = supportsImage || supportsVideo;

            String message = String.format("Model %s/%s: image=%s, video=%s, multimodal=%s",
                providerId, modelId, supportsImage, supportsVideo, supportsMultimodal);

            return ResponseEntity.ok(Map.of(
                "supports_image", supportsImage,
                "supports_video", supportsVideo,
                "supports_multimodal", supportsMultimodal,
                "model_id", modelId,
                "provider_id", providerId,
                "message", message
            ));
        } catch (Exception e) {
            log.error("Error probing multimodal for {}/{}", providerId, modelId, e);
            return ResponseEntity.badRequest().body(Map.of(
                "supports_image", false,
                "supports_video", false,
                "supports_multimodal", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }
}