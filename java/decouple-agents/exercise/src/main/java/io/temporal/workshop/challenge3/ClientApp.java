// ABOUTME: Challenge 3 starter - registers the Nexus endpoint, then runs one triage conversation.
package io.temporal.workshop.challenge3;

import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.workshop.shared.NexusEndpoints;
import io.temporal.workshop.shared.TemporalConnection;
import java.util.UUID;

public class ClientApp {

    public static void main(String[] args) {
        String question = args.length > 0
                ? args[0]
                : "What's the weather in Monaco, and what should I know about visiting?";

        WorkflowServiceStubs service = TemporalConnection.serviceStubs();
        NexusEndpoints.ensure(service, TravelPlannerService.ENDPOINT, SpecialistWorkflows.TASK_QUEUE);

        WorkflowClient client = TemporalConnection.client(service);
        TriageAgentWorkflow workflow = client.newWorkflowStub(
                TriageAgentWorkflow.class,
                WorkflowOptions.newBuilder()
                        .setTaskQueue(TriageAgentWorkflow.TASK_QUEUE)
                        .setWorkflowId("c3-triage-" + UUID.randomUUID().toString().substring(0, 8))
                        .build());

        System.out.println(workflow.ask(question));
        service.shutdown();
    }
}
