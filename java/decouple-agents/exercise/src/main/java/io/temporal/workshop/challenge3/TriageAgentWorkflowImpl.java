// ABOUTME: Challenge 3 - a triage agent whose two tools are other agents, each its own Workflow Execution.
// Weather goes over a Child Workflow; travel goes over Nexus.
package io.temporal.workshop.challenge3;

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

    /**
     * A Child Workflow, presented as a tool. A plain {@code @Tool} object runs on the Workflow
     * thread, so it may start a Child Workflow; the call shows up in this Workflow's history as
     * StartChildWorkflowExecution / ChildWorkflowExecutionCompleted.
     */
    public static class WeatherSpecialistTool {
        @Tool(description = "Delegate a weather question to the weather specialist. Pass the full question in plain English.")
        public String askWeatherSpecialist(
                @ToolParam(description = "The weather question, in plain English") String question) {
            // TODO 6: Run the weather specialist as a Child Workflow and return its answer:
            //
            //     return Workflow.newChildWorkflowStub(
            //                     SpecialistWorkflows.WeatherSpecialistWorkflow.class,
            //                     ChildWorkflowOptions.newBuilder()
            //                             .setWorkflowId("askWeatherSpecialist-" + Workflow.randomUUID())
            //                             .setTaskQueue(SpecialistWorkflows.TASK_QUEUE)
            //                             .setWorkflowExecutionTimeout(Duration.ofMinutes(5))
            //                             .build())
            //             .ask(question);
            //
            // Workflow.randomUUID(), not UUID.randomUUID(): this runs on the Workflow thread, and
            // a replay must produce the same id it produced the first time.
            throw new UnsupportedOperationException("TODO 6: run WeatherSpecialistWorkflow as a Child Workflow.");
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
        // TODO 7: Return a Nexus service stub for the travel planner:
        //
        //     return Workflow.newNexusServiceStub(
        //             TravelPlannerService.class,
        //             NexusServiceOptions.newBuilder()
        //                     .setEndpoint(TravelPlannerService.ENDPOINT)
        //                     .setOperationOptions(NexusOperationOptions.newBuilder()
        //                             .setScheduleToCloseTimeout(Duration.ofMinutes(5))
        //                             .build())
        //                     .build());
        //
        // Compare it with TODO 6. There, the orchestrator names the specialist's Workflow type
        // and Task Queue. Here it names only an endpoint and an operation - not the Workflow
        // type, not the Task Queue, not even the Namespace behind it.
        throw new UnsupportedOperationException("TODO 7: reach the travel specialist over Nexus.");
    }
}
