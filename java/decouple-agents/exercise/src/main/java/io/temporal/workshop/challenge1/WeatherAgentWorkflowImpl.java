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

        // TODO 2: Create the agent and ask it `question`. Return the agent's answer.
        //
        // In plain Spring AI you would start from ChatClient.builder(chatModel). Here, start
        // from TemporalChatClient.builder(...) and pass it ActivityChatModel.forDefault() as the
        // model. A Workflow cannot call a real model itself - that is network I/O, and Workflow
        // code must replay identically - so ActivityChatModel sends every model call to an
        // Activity instead.
        //
        // The rest is ordinary Spring AI:
        //   - defaultSystem(...) takes the system prompt: INSTRUCTIONS, above
        //   - defaultTools(...) takes the tools: the `weather` stub, above
        //   - prompt().user(...).call().content() asks one question and returns the text
        //
        // Because `weather` is an Activity stub, every tool call the model makes is an
        // Activity too.
        throw new UnsupportedOperationException(
                "TODO 2: create the agent with TemporalChatClient and ActivityChatModel.");
    }
}
