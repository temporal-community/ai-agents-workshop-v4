// ABOUTME: Proves challenge 2's pause with no LLM: the agent's bookTrip tool parks the Workflow,
// the Query shows the proposal, and only the approve Signal lets the booking Activity run.
package io.temporal.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowClientOptions;
import io.temporal.client.WorkflowOptions;
import io.temporal.client.WorkflowStub;
import io.temporal.springai.plugin.SpringAiPlugin;
import io.temporal.testing.TestEnvironmentOptions;
import io.temporal.testing.TestWorkflowEnvironment;
import io.temporal.worker.Worker;
import io.temporal.workshop.challenge2.BookingActivities;
import io.temporal.workshop.challenge2.TripApprovalWorkflow;
import io.temporal.workshop.challenge2.TripApprovalWorkflowImpl;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;

class Challenge2Test {

    @Test
    void bookingWaitsForTheApproveSignal() throws Exception {
        ScriptedChatModel model = new ScriptedChatModel()
                .callTool("bookTrip", "{\"destination\":\"Barcelona\",\"departureDate\":\"2026-09-15\"}")
                .answer("Booked: TRIP-BAR-20260915.");

        TestWorkflowEnvironment env = TestWorkflowEnvironment.newInstance(
                TestEnvironmentOptions.newBuilder()
                        .setWorkflowClientOptions(WorkflowClientOptions.newBuilder()
                                .setPlugins(new SpringAiPlugin(model))
                                .build())
                        .build());
        try {
            List<String> bookings = new CopyOnWriteArrayList<>();
            Worker worker = env.newWorker(TripApprovalWorkflow.TASK_QUEUE);
            worker.registerWorkflowImplementationTypes(TripApprovalWorkflowImpl.class);
            worker.registerActivitiesImplementations(new Challenge1Test.FakeWeather(), (BookingActivities) (d, date) -> {
                bookings.add(d + "@" + date);
                return "{\"status\":\"confirmed\"}";
            });
            env.start();

            TripApprovalWorkflow workflow = env.getWorkflowClient().newWorkflowStub(
                    TripApprovalWorkflow.class,
                    WorkflowOptions.newBuilder().setTaskQueue(TripApprovalWorkflow.TASK_QUEUE).build());
            WorkflowClient.start(workflow::plan, "Book me a trip to Barcelona on 2026-09-15.");
            CompletableFuture<String> result = WorkflowStub.fromTyped(workflow).getResultAsync(String.class);

            // Parked on the human: a proposal is visible and nothing has been booked.
            TripApprovalWorkflow.Proposal proposal = null;
            for (int i = 0; i < 50 && proposal == null; i++) {
                Thread.sleep(100);
                proposal = workflow.pendingProposal();
            }
            assertEquals(new TripApprovalWorkflow.Proposal("Barcelona", "2026-09-15"), proposal);
            env.sleep(Duration.ofHours(1)); // a human's lunch break; time-skipping makes it free
            assertFalse(result.isDone());
            assertTrue(bookings.isEmpty());

            workflow.approve();

            assertEquals("Booked: TRIP-BAR-20260915.", result.get());
            assertEquals(List.of("Barcelona@2026-09-15"), bookings);
            assertNull(workflow.pendingProposal());
        } finally {
            env.close();
        }
    }
}
