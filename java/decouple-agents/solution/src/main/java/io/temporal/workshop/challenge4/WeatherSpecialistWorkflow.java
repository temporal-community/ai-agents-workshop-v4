// ABOUTME: Challenge 4's weather specialist - still a Java Child Workflow, unchanged from challenge 3.
package io.temporal.workshop.challenge4;

import io.temporal.activity.ActivityOptions;
import io.temporal.springai.chat.TemporalChatClient;
import io.temporal.springai.model.ActivityChatModel;
import io.temporal.workflow.Workflow;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;
import io.temporal.workshop.shared.WeatherActivities;
import java.time.Duration;

@WorkflowInterface
public interface WeatherSpecialistWorkflow {

    /** The Java specialists' Task Queue. */
    String TASK_QUEUE = "c4-specialists-tq";

    @WorkflowMethod
    String ask(String question);

    class Impl implements WeatherSpecialistWorkflow {
        @Override
        public String ask(String question) {
            return TemporalChatClient.builder(ActivityChatModel.forDefault())
                    .defaultSystem("""
                            You are a weather forecasting specialist. Geocode a city before asking for its
                            forecast, and use the caller's IP address when the user means "here".
                            Answer concisely, in plain text.
                            """)
                    .defaultTools(Workflow.newActivityStub(
                            WeatherActivities.class,
                            ActivityOptions.newBuilder().setStartToCloseTimeout(Duration.ofSeconds(30)).build()))
                    .build()
                    .prompt().user(question).call().content();
        }
    }
}
