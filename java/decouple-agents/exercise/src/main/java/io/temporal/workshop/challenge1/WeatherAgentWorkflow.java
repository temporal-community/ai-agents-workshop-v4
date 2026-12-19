// ABOUTME: Challenge 1 - the Workflow interface for a weather agent: one question in, one answer out.
package io.temporal.workshop.challenge1;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

@WorkflowInterface
public interface WeatherAgentWorkflow {

    /** Task Queue this challenge's Worker polls and its client targets. */
    String TASK_QUEUE = "c1-durable-agent-tq";

    @WorkflowMethod
    String ask(String question);
}
