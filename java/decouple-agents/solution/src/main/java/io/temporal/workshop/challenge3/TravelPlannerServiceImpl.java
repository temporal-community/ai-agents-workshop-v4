// ABOUTME: The travel specialist's Nexus Operation handler - the callee side of the contract.
// Registered on the specialist Worker; challenge 4 replaces it with a Python Worker.
package io.temporal.workshop.challenge3;

import io.nexusrpc.handler.OperationHandler;
import io.nexusrpc.handler.OperationImpl;
import io.nexusrpc.handler.ServiceImpl;
import io.temporal.client.WorkflowOptions;
import io.temporal.nexus.Nexus;
import io.temporal.nexus.WorkflowRunOperation;
import java.util.UUID;

@ServiceImpl(service = TravelPlannerService.class)
public class TravelPlannerServiceImpl {

    /**
     * A Workflow-run Operation: the Operation completes when the Workflow it started completes,
     * however long that takes. The caller's Workflow sees one NexusOperationScheduled /
     * NexusOperationCompleted pair.
     */
    @OperationImpl
    public OperationHandler<TravelPlannerService.AskRequest, TravelPlannerService.AskResponse> askTravelPlanner() {
        return WorkflowRunOperation.fromWorkflowMethod(
                (context, details, request) ->
                        Nexus.getOperationContext()
                                .getWorkflowClient()
                                .newWorkflowStub(
                                        SpecialistWorkflows.TravelSpecialistWorkflow.class,
                                        // This runs in the handler, outside any Workflow, so an
                                        // ordinary random UUID is fine. The Task Queue defaults
                                        // to the one this Operation was handled on.
                                        WorkflowOptions.newBuilder()
                                                .setWorkflowId("travel-specialist-" + UUID.randomUUID())
                                                .build())
                                ::ask);
    }
}
