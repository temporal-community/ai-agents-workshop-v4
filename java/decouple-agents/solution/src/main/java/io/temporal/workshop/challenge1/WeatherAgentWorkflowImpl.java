// ABOUTME: Challenge 1 - a Spring AI agent whose LLM calls and tool calls are Temporal Activities.
// The agentic loop is Spring AI's; the durability is Temporal's.
package io.temporal.workshop.challenge1;

import io.temporal.activity.ActivityOptions;
import io.temporal.springai.chat.TemporalChatClient;
import io.temporal.springai.model.ActivityChatModel;
import io.temporal.workflow.Workflow;
import io.temporal.workshop.shared.WeatherActivities;
import java.time.Duration;
import org.springframework.ai.chat.client.ChatClient;

public class WeatherAgentWorkflowImpl implements WeatherAgentWorkflow {

    private static final String INSTRUCTIONS =
            """
            You are a helpful weather assistant. Use the provided tools whenever they would
            help you answer accurately - geocode a city before asking for its forecast, and
            fall back to the caller's IP address when the user says "here" or "where I am".
            When you have enough information, answer in plain text.
            """;

    @Override
    public String ask(String question) {
        // An Activity stub, not an implementation. Handed to the chat client as tools, each
        // @Tool method the model calls is scheduled as an Activity and run by the Worker.
        WeatherActivities weather =
                Workflow.newActivityStub(
                        WeatherActivities.class,
                        ActivityOptions.newBuilder().setStartToCloseTimeout(Duration.ofSeconds(30)).build());

        // ActivityChatModel stands in for the real model. Same ChatClient, same loop - but
        // every model call is dispatched to the chat-model Activity the plugin registered,
        // so a Worker crash mid-conversation costs at most the one step that was in flight.
        ChatClient agent =
                TemporalChatClient.builder(ActivityChatModel.forDefault())
                        .defaultSystem(INSTRUCTIONS)
                        .defaultTools(weather)
                        .build();

        // Ordinary Spring AI code from here on. Nothing below knows about Temporal.
        return agent.prompt().user(question).call().content();
    }
}
