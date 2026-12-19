// ABOUTME: Challenge 2 starter - starts a trip request, shows the agent's proposal, approves it from the keyboard.
// `--approve <workflowId>` releases a run that is already parked, from a fresh terminal.
package io.temporal.workshop.challenge2;

import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.temporal.client.WorkflowStub;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.workshop.shared.TemporalConnection;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ClientApp {

    public static void main(String[] args) throws Exception {
        boolean approveExisting = args.length >= 2 && args[0].equals("--approve");
        String question = args.length > 0 && !approveExisting ? args[0] : "Book me a trip to Barcelona on 2026-09-15.";

        WorkflowServiceStubs service = TemporalConnection.serviceStubs();
        WorkflowClient client = TemporalConnection.client(service);

        String workflowId = approveExisting ? args[1] : "c2-approval-" + UUID.randomUUID().toString().substring(0, 8);
        TripApprovalWorkflow workflow;
        if (approveExisting) {
            workflow = client.newWorkflowStub(TripApprovalWorkflow.class, workflowId);
        } else {
            workflow = client.newWorkflowStub(
                    TripApprovalWorkflow.class,
                    WorkflowOptions.newBuilder()
                            .setTaskQueue(TripApprovalWorkflow.TASK_QUEUE)
                            .setWorkflowId(workflowId)
                            .build());
            WorkflowClient.start(workflow::plan, question);
        }
        System.out.println("Workflow: " + workflowId);

        CompletableFuture<String> result = WorkflowStub.fromTyped(workflow).getResultAsync(String.class);

        // Ask the Workflow, by Query, whether the agent is waiting on a human. Stop asking if
        // it finishes first - the agent may answer without proposing a booking at all.
        TripApprovalWorkflow.Proposal proposal = null;
        while (proposal == null && !result.isDone()) {
            Thread.sleep(1000);
            proposal = workflow.pendingProposal();
        }

        if (proposal != null && !approve(workflow, proposal, workflowId)) {
            service.shutdown();
            return;
        }

        System.out.println(result.get());
        service.shutdown();
    }

    private static boolean approve(TripApprovalWorkflow workflow, TripApprovalWorkflow.Proposal proposal, String workflowId)
            throws IOException {
        System.out.println();
        System.out.println("The agent wants to book " + proposal.destination() + " on " + proposal.departureDate() + ".");
        System.out.println("Until you answer, the Workflow is parked: open http://localhost:8233 and note it is");
        System.out.println("Running while no Worker holds it.");
        System.out.println();
        System.out.print("Approve the booking? [y/N] ");
        System.out.flush();

        String reply = new BufferedReader(new InputStreamReader(System.in)).readLine();
        if (reply == null || !reply.trim().toLowerCase().startsWith("y")) {
            System.out.println("Not approved. The Workflow stays parked; release it later with:");
            System.out.println("  ./run c2:client --approve " + workflowId);
            return false;
        }

        // TODO 5: Deliver the verdict, then report it:
        //
        //     workflow.approve();
        //     System.out.println("Approved. Resuming the agent run...");
        //     return true;
        //
        // A Signal, not an Update: the human is stating a fact, not asking a question, and does
        // not need to wait for the agent to finish reacting to it.
        throw new UnsupportedOperationException("TODO 5: send the approve Signal to release the parked run.");
    }
}
