// ABOUTME: Challenge 2 - a trip-booking agent that stops and waits for a human before it spends money.
// The proposal is a Query; the human's verdict is a Signal.
package io.temporal.workshop.challenge2;

import io.temporal.workflow.QueryMethod;
import io.temporal.workflow.SignalMethod;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

@WorkflowInterface
public interface TripApprovalWorkflow {

    /** Task Queue this challenge's Worker polls and its client targets. */
    String TASK_QUEUE = "c2-human-in-the-loop-tq";

    /** The booking the agent wants to make, shown to the human before anything happens. */
    record Proposal(String destination, String departureDate) {}

    @WorkflowMethod
    String plan(String question);

    /**
     * The agent's pending proposal, or null while it has none. A Query: it reads Workflow
     * state and changes nothing, so the client can ask as often as it likes.
     */
    @QueryMethod
    Proposal pendingProposal();

    /** The human's verdict. A Signal is the right shape: it is a fact, not a question. */
    @SignalMethod
    void approve();
}
