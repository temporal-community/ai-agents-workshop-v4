// ABOUTME: Challenge 4 - the orchestrator from challenge 3, now with a Python specialist behind Nexus.
package io.temporal.workshop.challenge4;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

@WorkflowInterface
public interface TriageAgentWorkflow {

    String TASK_QUEUE = "c4-orchestrator-tq";

    @WorkflowMethod
    String ask(String question);
}
