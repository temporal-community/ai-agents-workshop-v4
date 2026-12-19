// ABOUTME: Challenge 4 starter - points the Nexus endpoint at the Python Worker, then runs one conversation.
package io.temporal.workshop.challenge4;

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
                : "What should I know about visiting Monaco, and what is the weather there?";

        WorkflowServiceStubs service = TemporalConnection.serviceStubs();
        routeTravelPlannerToPython(service);

        WorkflowClient client = TemporalConnection.client(service);
        TriageAgentWorkflow workflow = client.newWorkflowStub(
                TriageAgentWorkflow.class,
                WorkflowOptions.newBuilder()
                        .setTaskQueue(TriageAgentWorkflow.TASK_QUEUE)
                        .setWorkflowId("c4-triage-" + UUID.randomUUID().toString().substring(0, 8))
                        .build());

        System.out.println(workflow.ask(question));
        service.shutdown();
    }

    private static void routeTravelPlannerToPython(WorkflowServiceStubs service) {
        // TODO 11: Route the endpoint to the Python Worker:
        //
        //     NexusEndpoints.ensure(service, TravelPlannerService.ENDPOINT, TravelPlannerService.PYTHON_TASK_QUEUE);
        //
        // This one line is the only place the Java side learns the Python Worker exists. The
        // orchestrator addresses c4-travel-planner; the server decides where that goes.
        throw new UnsupportedOperationException(
                "TODO 11: point " + TravelPlannerService.ENDPOINT + " at " + TravelPlannerService.PYTHON_TASK_QUEUE);
    }
}
