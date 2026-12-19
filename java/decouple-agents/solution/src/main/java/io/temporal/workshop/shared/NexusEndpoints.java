// ABOUTME: Creates a Nexus endpoint if it does not exist yet - an operator action, done here for convenience.
// Equivalent to `temporal operator nexus endpoint create --name ... --target-task-queue ...`.
package io.temporal.workshop.shared;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.temporal.api.nexus.v1.EndpointSpec;
import io.temporal.api.nexus.v1.EndpointTarget;
import io.temporal.api.operatorservice.v1.CreateNexusEndpointRequest;
import io.temporal.serviceclient.OperatorServiceStubs;
import io.temporal.serviceclient.OperatorServiceStubsOptions;
import io.temporal.serviceclient.WorkflowServiceStubs;

public final class NexusEndpoints {

    private NexusEndpoints() {}

    /**
     * An endpoint is server-side routing: a name the caller uses, resolved to a Namespace and
     * Task Queue. The caller never learns the Task Queue; only this registration does.
     */
    public static void ensure(WorkflowServiceStubs service, String endpoint, String targetTaskQueue) {
        OperatorServiceStubs operator = OperatorServiceStubs.newServiceStubs(
                OperatorServiceStubsOptions.newBuilder()
                        .setChannel(service.getRawChannel())
                        .validateAndBuildWithDefaults());
        try {
            operator.blockingStub().createNexusEndpoint(CreateNexusEndpointRequest.newBuilder()
                    .setSpec(EndpointSpec.newBuilder()
                            .setName(endpoint)
                            .setTarget(EndpointTarget.newBuilder()
                                    .setWorker(EndpointTarget.Worker.newBuilder()
                                            .setNamespace(TemporalConnection.namespace())
                                            .setTaskQueue(targetTaskQueue))))
                    .build());
            System.out.println("Created Nexus endpoint " + endpoint + " -> " + targetTaskQueue);
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() != Status.Code.ALREADY_EXISTS) {
                throw e;
            }
        } finally {
            operator.shutdown();
        }
    }
}
