// ABOUTME: Challenge 4 - the same Java orchestrator, with a Python specialist behind Nexus.
// Compared with challenge 3, only the endpoint the travel tool addresses has changed.
package io.temporal.workshop.challenge4;

import io.temporal.springai.chat.TemporalChatClient;
import io.temporal.springai.model.ActivityChatModel;
import io.temporal.workflow.ChildWorkflowOptions;
import io.temporal.workflow.NexusOperationOptions;
import io.temporal.workflow.NexusServiceOptions;
import io.temporal.workflow.Workflow;
import java.time.Duration;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

public class TriageAgentWorkflowImpl implements TriageAgentWorkflow {

    private static final String INSTRUCTIONS =
            """
            You are a triage assistant. You do not answer domain questions yourself; you
            route them to a specialist and then compose the reply.

            - askWeatherSpecialist: forecasts and current conditions anywhere in the world.
            - askTravelPlanner: destinations, countries, what to know before visiting.

            A question can need both. Call each relevant specialist with the full question
            in plain English, then combine what they say into one short answer.
            """;

    /** Still a Java Child Workflow - unchanged from challenge 3. */
    public static class WeatherSpecialistTool {
        @Tool(description = "Delegate a weather question to the weather specialist. Pass the full question in plain English.")
        public String askWeatherSpecialist(
                @ToolParam(description = "The weather question, in plain English") String question) {
            return Workflow.newChildWorkflowStub(
                            WeatherSpecialistWorkflow.class,
                            ChildWorkflowOptions.newBuilder()
                                    .setWorkflowId("askWeatherSpecialist-" + Workflow.randomUUID())
                                    .setTaskQueue(WeatherSpecialistWorkflow.TASK_QUEUE)
                                    .setWorkflowExecutionTimeout(Duration.ofMinutes(5))
                                    .build())
                    .ask(question);
        }
    }

    @Override
    public String ask(String question) {
        return TemporalChatClient.builder(ActivityChatModel.forDefault())
                .defaultSystem(INSTRUCTIONS)
                .defaultTools(new WeatherSpecialistTool(), travelPlanner())
                .build()
                .prompt().user(question).call().content();
    }

    /** The travel specialist, presented as a tool: one per {@code @Tool} operation on the interface. */
    private static TravelPlannerService travelPlanner() {
        // Identical in shape to challenge 3's travel tool. The handler behind this endpoint is
        // a Python Worker running a Strands Agents SDK planner - the orchestrator cannot tell,
        // and does not need to.
        return Workflow.newNexusServiceStub(
                TravelPlannerService.class,
                NexusServiceOptions.newBuilder()
                        .setEndpoint(TravelPlannerService.ENDPOINT)
                        .setOperationOptions(NexusOperationOptions.newBuilder()
                                .setScheduleToCloseTimeout(Duration.ofMinutes(5))
                                .build())
                        .build());
    }
}
