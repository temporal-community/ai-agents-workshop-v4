// ABOUTME: Proves challenge 3's routing with no LLM: the triage agent's two tools start a Child
// Workflow and a Nexus Operation, each a separate specialist Workflow on the specialist Task Queue.
package io.temporal.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.temporal.api.enums.v1.EventType;
import io.temporal.api.history.v1.HistoryEvent;
import io.temporal.client.WorkflowClientOptions;
import io.temporal.client.WorkflowOptions;
import io.temporal.client.WorkflowStub;
import io.temporal.springai.plugin.SpringAiPlugin;
import io.temporal.testing.TestEnvironmentOptions;
import io.temporal.testing.TestWorkflowEnvironment;
import io.temporal.worker.Worker;
import io.temporal.workshop.challenge3.SpecialistWorkflows;
import io.temporal.workshop.challenge3.TravelPlannerService;
import io.temporal.workshop.challenge3.TravelPlannerServiceImpl;
import io.temporal.workshop.challenge3.TriageAgentWorkflow;
import io.temporal.workshop.challenge3.TriageAgentWorkflowImpl;
import io.temporal.workshop.shared.TravelActivities;
import java.util.List;
import org.junit.jupiter.api.Test;

class Challenge3Test {

    @Test
    void triageDelegatesOverChildWorkflowAndNexus() {
        // One scripted model serves all three agents. Tools run one at a time, so the order is fixed:
        ScriptedChatModel model = new ScriptedChatModel()
                .callTool("askWeatherSpecialist", "{\"question\":\"What's the weather in Monaco?\"}") // triage
                .answer("Sunny, 70F.")                                                              // weather specialist
                .callTool("askTravelPlanner", "{\"request\":{\"question\":\"What should I know about Monaco?\"}}") // triage
                .answer("Monaco uses the euro.")                                                    // travel specialist
                .answer("Sunny, 70F, and bring euros.");                                            // triage

        TestWorkflowEnvironment env = TestWorkflowEnvironment.newInstance(
                TestEnvironmentOptions.newBuilder()
                        .setWorkflowClientOptions(WorkflowClientOptions.newBuilder()
                                .setPlugins(new SpringAiPlugin(model))
                                .build())
                        .build());
        try {
            Worker orchestrator = env.newWorker(TriageAgentWorkflow.TASK_QUEUE);
            orchestrator.registerWorkflowImplementationTypes(TriageAgentWorkflowImpl.class);

            Worker specialists = env.newWorker(SpecialistWorkflows.TASK_QUEUE);
            specialists.registerWorkflowImplementationTypes(
                    SpecialistWorkflows.WeatherSpecialistWorkflowImpl.class,
                    SpecialistWorkflows.TravelSpecialistWorkflowImpl.class);
            specialists.registerActivitiesImplementations(new Challenge1Test.FakeWeather(), new TravelActivities() {
                @Override public String getWikipediaSummary(String topic) { return "{}"; }
                @Override public String getCountryInfo(String country) { return "{}"; }
            });
            specialists.registerNexusServiceImplementation(new TravelPlannerServiceImpl());
            env.createNexusEndpoint(TravelPlannerService.ENDPOINT, SpecialistWorkflows.TASK_QUEUE);
            env.start();

            TriageAgentWorkflow workflow = env.getWorkflowClient().newWorkflowStub(
                    TriageAgentWorkflow.class,
                    WorkflowOptions.newBuilder().setTaskQueue(TriageAgentWorkflow.TASK_QUEUE).build());

            assertEquals("Sunny, 70F, and bring euros.",
                    workflow.ask("What's the weather in Monaco, and what should I know about visiting?"));

            String workflowId = WorkflowStub.fromTyped(workflow).getExecution().getWorkflowId();
            List<EventType> types = env.getWorkflowClient().fetchHistory(workflowId).getEvents().stream()
                    .map(HistoryEvent::getEventType)
                    .toList();
            assertTrue(types.contains(EventType.EVENT_TYPE_CHILD_WORKFLOW_EXECUTION_COMPLETED));
            assertTrue(types.contains(EventType.EVENT_TYPE_NEXUS_OPERATION_COMPLETED));

            // The Nexus answer crossed back into the orchestrator's conversation.
            assertTrue(model.prompts().get(4).getInstructions().toString().contains("Monaco uses the euro."));
        } finally {
            env.close();
        }
    }
}
