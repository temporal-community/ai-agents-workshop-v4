// ABOUTME: Proves challenge 1's plumbing with no LLM: a scripted model asks for a tool,
// and the tool call runs as a Temporal Activity whose result reaches the model.
package io.temporal.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.temporal.api.enums.v1.EventType;
import io.temporal.client.WorkflowClientOptions;
import io.temporal.client.WorkflowOptions;
import io.temporal.client.WorkflowStub;
import io.temporal.springai.plugin.SpringAiPlugin;
import io.temporal.testing.TestEnvironmentOptions;
import io.temporal.testing.TestWorkflowEnvironment;
import io.temporal.worker.Worker;
import io.temporal.workshop.challenge1.WeatherAgentWorkflow;
import io.temporal.workshop.challenge1.WeatherAgentWorkflowImpl;
import io.temporal.workshop.shared.WeatherActivities;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;

class Challenge1Test {

    static class FakeWeather implements WeatherActivities {
        final List<String> calls = new CopyOnWriteArrayList<>();

        @Override public String getIpAddress() { calls.add("ip"); return "203.0.113.7"; }
        @Override public String getLocationInfo(String ip) { calls.add("location:" + ip); return "{}"; }
        @Override public String getCoordinates(String city) { calls.add("coords:" + city); return "{\"lat\":41.4,\"lon\":2.2}"; }
        @Override public String getWeather(double lat, double lon) { calls.add("weather:" + lat + "," + lon); return "{\"temp\":72}"; }
    }

    @Test
    void toolCallsRunAsActivitiesAndFeedTheModel() {
        ScriptedChatModel model = new ScriptedChatModel()
                .callTool("getCoordinates", "{\"city\":\"Barcelona\"}")
                .callTool("getWeather", "{\"latitude\":41.4,\"longitude\":2.2}")
                .answer("It is 72F in Barcelona.");

        TestWorkflowEnvironment env = TestWorkflowEnvironment.newInstance(
                TestEnvironmentOptions.newBuilder()
                        .setWorkflowClientOptions(WorkflowClientOptions.newBuilder()
                                .setPlugins(new SpringAiPlugin(model))
                                .build())
                        .build());
        try {
            FakeWeather weather = new FakeWeather();
            Worker worker = env.newWorker(WeatherAgentWorkflow.TASK_QUEUE);
            worker.registerWorkflowImplementationTypes(WeatherAgentWorkflowImpl.class);
            worker.registerActivitiesImplementations(weather);
            env.start();

            WeatherAgentWorkflow workflow = env.getWorkflowClient().newWorkflowStub(
                    WeatherAgentWorkflow.class,
                    WorkflowOptions.newBuilder().setTaskQueue(WeatherAgentWorkflow.TASK_QUEUE).build());

            assertEquals("It is 72F in Barcelona.", workflow.ask("What is the weather in Barcelona?"));
            assertEquals(List.of("coords:Barcelona", "weather:41.4,2.2"), weather.calls);

            // Three model turns, two tool calls: five Activities in history, all scheduled
            // by the Workflow rather than run inline.
            String workflowId = WorkflowStub.fromTyped(workflow).getExecution().getWorkflowId();
            long scheduled = env.getWorkflowClient().fetchHistory(workflowId).getEvents().stream()
                    .filter(e -> e.getEventType() == EventType.EVENT_TYPE_ACTIVITY_TASK_SCHEDULED)
                    .count();
            assertEquals(5, scheduled);

            // The tool result reached the model on its next turn.
            assertTrue(model.prompts().get(1).getInstructions().toString().contains("41.4"));
        } finally {
            env.close();
        }
    }
}
