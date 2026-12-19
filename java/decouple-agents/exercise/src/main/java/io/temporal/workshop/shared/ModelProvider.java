// ABOUTME: Builds the OpenAI-compatible Spring AI ChatModel from environment variables.
// Runs in Worker processes only - Workflow code never touches a real model; it calls an Activity.
package io.temporal.workshop.shared;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;

public final class ModelProvider {

    private ModelProvider() {}

    /** Model the Worker asks the gateway for. Read here, in a Worker process, never in a Workflow. */
    public static String modelName() {
        String model = System.getenv("OPENAI_MODEL");
        return model == null || model.isBlank() ? "gpt-6-luna" : model;
    }

    /**
     * The real model. The Temporal Spring AI plugin wraps it in an Activity, so every
     * LLM call a Workflow makes is executed here, in the Worker, and recorded in history.
     *
     * <p>Credentials come from the environment and nothing else - the lab injects them at
     * runtime through an OpenAI-compatible broker, so never hardcode a key and never commit one.
     */
    public static ChatModel chatModel() {
        String apiKey = System.getenv("OPENAI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "OPENAI_API_KEY is not set. The lab injects it at runtime; export it before starting.");
        }

        OpenAiChatOptions options =
                OpenAiChatOptions.builder()
                        .apiKey(apiKey)
                        // Optional: when unset the client talks to api.openai.com.
                        .baseUrl(System.getenv("OPENAI_BASE_URL"))
                        .model(modelName())
                        // gpt-6-luna takes tools on Chat Completions only without reasoning.
                        .reasoningEffort("none")
                        // Let Temporal own retries. A retry inside the HTTP client is invisible
                        // to Temporal; a retry of the Activity shows up in the Temporal UI.
                        .maxRetries(0)
                        .build();

        return OpenAiChatModel.builder().options(options).build();
    }
}
