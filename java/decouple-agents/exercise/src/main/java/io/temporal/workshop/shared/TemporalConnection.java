// ABOUTME: One place that knows how to reach the Temporal server, for every Worker and client.
// Address and Namespace come from the environment so the same code runs in the lab and on a laptop.
package io.temporal.workshop.shared;

import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowClientOptions;
import io.temporal.client.WorkflowClientPlugin;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;

public final class TemporalConnection {

    private TemporalConnection() {}

    public static String namespace() {
        String namespace = System.getenv("TEMPORAL_NAMESPACE");
        return namespace == null || namespace.isBlank() ? "default" : namespace;
    }

    public static WorkflowServiceStubs serviceStubs() {
        String address = System.getenv("TEMPORAL_ADDRESS");
        return WorkflowServiceStubs.newServiceStubs(
                WorkflowServiceStubsOptions.newBuilder()
                        .setTarget(address == null || address.isBlank() ? "localhost:7233" : address)
                        .build());
    }

    /**
     * A client, optionally carrying plugins. A plugin registered on the client is also
     * applied to every WorkerFactory built from it, so Workers register plugins here once.
     */
    public static WorkflowClient client(WorkflowServiceStubs service, WorkflowClientPlugin... plugins) {
        return WorkflowClient.newInstance(
                service,
                WorkflowClientOptions.newBuilder()
                        .setNamespace(namespace())
                        .setPlugins(plugins)
                        .build());
    }
}
