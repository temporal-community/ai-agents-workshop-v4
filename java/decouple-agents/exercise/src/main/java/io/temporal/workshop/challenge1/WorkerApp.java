// ABOUTME: Challenge 1 Worker - hosts the agent Workflow and the four weather Activities.
// Registering SpringAiPlugin here is what gives the Workflow's model calls somewhere to run.
package io.temporal.workshop.challenge1;

import io.temporal.client.WorkflowClient;
import io.temporal.springai.plugin.SpringAiPlugin;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import io.temporal.workshop.shared.ModelProvider;
import io.temporal.workshop.shared.TemporalConnection;
import io.temporal.workshop.shared.WeatherActivitiesImpl;

public class WorkerApp {

    public static void main(String[] args) {
        // TODO 3: Register the Temporal Spring AI plugin on this client.
        //
        // TemporalConnection.client(...) takes plugins after the service stubs. Add a
        // SpringAiPlugin, and give it the real model: ModelProvider.chatModel().
        //
        // ActivityChatModel (TODO 2) sends model calls to an Activity named CallChatModel. This
        // plugin registers that Activity on the Worker and backs it with the real model. It goes
        // on the client, and every Worker built from this client picks it up. Leave it out and
        // the Workflow fails with `Activity Type "CallChatModel" is not registered with a worker`.
        WorkflowClient client = TemporalConnection.client(TemporalConnection.serviceStubs());

        WorkerFactory factory = WorkerFactory.newInstance(client);
        Worker worker = factory.newWorker(WeatherAgentWorkflow.TASK_QUEUE);
        worker.registerWorkflowImplementationTypes(WeatherAgentWorkflowImpl.class);
        worker.registerActivitiesImplementations(new WeatherActivitiesImpl());

        factory.start();
        System.out.println("Challenge 1 Worker polling " + WeatherAgentWorkflow.TASK_QUEUE);
    }
}
