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
        // The plugin registers the chat-model Activity that ActivityChatModel dispatches to,
        // backed by the real model. It goes on the client; every Worker built from this
        // client inherits it.
        WorkflowClient client =
                TemporalConnection.client(
                        TemporalConnection.serviceStubs(), new SpringAiPlugin(ModelProvider.chatModel()));

        WorkerFactory factory = WorkerFactory.newInstance(client);
        Worker worker = factory.newWorker(WeatherAgentWorkflow.TASK_QUEUE);
        worker.registerWorkflowImplementationTypes(WeatherAgentWorkflowImpl.class);
        worker.registerActivitiesImplementations(new WeatherActivitiesImpl());

        factory.start();
        System.out.println("Challenge 1 Worker polling " + WeatherAgentWorkflow.TASK_QUEUE);
    }
}
