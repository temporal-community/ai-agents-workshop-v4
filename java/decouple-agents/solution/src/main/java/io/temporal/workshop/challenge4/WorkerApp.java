// ABOUTME: Challenge 4 Workers - orchestrator plus the Java weather specialist.
// No travel Activities and no Nexus handler here: that specialist is a separate Python Worker.
package io.temporal.workshop.challenge4;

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

        Worker orchestrator = factory.newWorker(TriageAgentWorkflow.TASK_QUEUE);
        orchestrator.registerWorkflowImplementationTypes(TriageAgentWorkflowImpl.class);

        Worker specialists = factory.newWorker(WeatherSpecialistWorkflow.TASK_QUEUE);
        specialists.registerWorkflowImplementationTypes(WeatherSpecialistWorkflow.Impl.class);
        specialists.registerActivitiesImplementations(new WeatherActivitiesImpl());

        factory.start();
        System.out.println("Challenge 4 Workers polling " + TriageAgentWorkflow.TASK_QUEUE
                + " and " + WeatherSpecialistWorkflow.TASK_QUEUE);
        System.out.println("The travel specialist runs in python-travel-planner/ - start it separately.");
    }
}
