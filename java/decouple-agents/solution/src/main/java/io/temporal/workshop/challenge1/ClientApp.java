// ABOUTME: Challenge 1 starter - runs one WeatherAgentWorkflow and prints the answer.
package io.temporal.workshop.challenge1;

import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.workshop.shared.TemporalConnection;
import java.util.UUID;

public class ClientApp {

    public static void main(String[] args) {
        String question = args.length > 0 ? args[0] : "What is the weather in Barcelona?";

        WorkflowServiceStubs service = TemporalConnection.serviceStubs();
        // No plugin here: the client only starts the Workflow. The model lives in the Worker.
        WorkflowClient client = TemporalConnection.client(service);

        WeatherAgentWorkflow workflow =
                client.newWorkflowStub(
                        WeatherAgentWorkflow.class,
                        WorkflowOptions.newBuilder()
                                .setTaskQueue(WeatherAgentWorkflow.TASK_QUEUE)
                                .setWorkflowId("c1-weather-agent-" + UUID.randomUUID().toString().substring(0, 8))
                                .build());

        System.out.println(workflow.ask(question));
        service.shutdown();
    }
}
