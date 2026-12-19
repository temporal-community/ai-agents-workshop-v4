// ABOUTME: A fake ChatModel that replays a fixed script of replies, so tests need no LLM.
// Each call returns the next scripted reply: a tool call, or final text.
package io.temporal.workshop;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

public class ScriptedChatModel implements ChatModel {

    private final ConcurrentLinkedQueue<AssistantMessage> script = new ConcurrentLinkedQueue<>();
    private final List<Prompt> prompts = new ArrayList<>();

    public ScriptedChatModel callTool(String toolName, String argumentsJson) {
        script.add(AssistantMessage.builder()
                .content("")
                .toolCalls(List.of(new AssistantMessage.ToolCall(
                        "call-" + script.size(), "function", toolName, argumentsJson)))
                .build());
        return this;
    }

    public ScriptedChatModel answer(String text) {
        script.add(AssistantMessage.builder().content(text).build());
        return this;
    }

    @Override
    public synchronized ChatResponse call(Prompt prompt) {
        prompts.add(prompt);
        AssistantMessage next = script.poll();
        if (next == null) {
            throw new IllegalStateException("ScriptedChatModel ran out of replies after " + prompts.size() + " calls");
        }
        return new ChatResponse(List.of(new Generation(next)));
    }

    public synchronized List<Prompt> prompts() {
        return List.copyOf(prompts);
    }
}
