// ABOUTME: Challenge 3 - the orchestrator: a triage agent that routes to specialists and composes the reply.
package io.temporal.workshop.challenge3;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

@WorkflowInterface
public interface TriageAgentWorkflow {

    /** The orchestrator's Task Queue. */
    String TASK_QUEUE = "c3-orchestrator-tq";

    @WorkflowMethod
    String ask(String question);
}
