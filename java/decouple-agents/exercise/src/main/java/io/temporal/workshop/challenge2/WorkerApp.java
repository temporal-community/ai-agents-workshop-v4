// ABOUTME: Challenge 2 Worker - the weather Activities plus the booking Activity.
// Nothing here knows about the pause: the approval mechanism lives entirely in the Workflow.
package io.temporal.workshop.challenge2;

import io.temporal.client.WorkflowClient;
import io.temporal.springai.plugin.SpringAiPlugin;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import io.temporal.workshop.shared.ModelProvider;
import io.temporal.workshop.shared.TemporalConnection;
import io.temporal.workshop.shared.WeatherActivitiesImpl;

public class WorkerApp {

    public static void main(String[] args) {
        WorkflowClient client =
                TemporalConnection.client(
                        TemporalConnection.serviceStubs(), new SpringAiPlugin(ModelProvider.chatModel()));

        WorkerFactory factory = WorkerFactory.newInstance(client);
        Worker worker = factory.newWorker(TripApprovalWorkflow.TASK_QUEUE);
        worker.registerWorkflowImplementationTypes(TripApprovalWorkflowImpl.class);
        worker.registerActivitiesImplementations(new WeatherActivitiesImpl(), new BookingActivitiesImpl());

        factory.start();
        System.out.println("Challenge 2 Worker polling " + TripApprovalWorkflow.TASK_QUEUE);
    }
}
