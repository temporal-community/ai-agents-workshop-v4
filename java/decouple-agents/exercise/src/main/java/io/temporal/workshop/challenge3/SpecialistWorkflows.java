// ABOUTME: Challenge 3's two specialist agents - each its own Workflow, on its own Task Queue.
// Weather is reached as a Child Workflow; travel is reached over Nexus.
package io.temporal.workshop.challenge3;

import io.temporal.activity.ActivityOptions;
import io.temporal.springai.chat.TemporalChatClient;
import io.temporal.springai.model.ActivityChatModel;
import io.temporal.workflow.Workflow;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;
import io.temporal.workshop.shared.TravelActivities;
import io.temporal.workshop.shared.WeatherActivities;
import java.time.Duration;

public final class SpecialistWorkflows {

    private SpecialistWorkflows() {}

    /** The specialists' Task Queue - a different team, a different deployment. */
    public static final String TASK_QUEUE = "c3-specialists-tq";

    private static final ActivityOptions TOOL_OPTIONS =
            ActivityOptions.newBuilder().setStartToCloseTimeout(Duration.ofSeconds(30)).build();

    @WorkflowInterface
    public interface WeatherSpecialistWorkflow {
        @WorkflowMethod
        String ask(String question);
    }

    @WorkflowInterface
    public interface TravelSpecialistWorkflow {
        @WorkflowMethod
        TravelPlannerService.AskResponse ask(TravelPlannerService.AskRequest request);
    }

    /** Specialist 1. Reached as a Child Workflow: same cluster, parent/child semantics. */
    public static class WeatherSpecialistWorkflowImpl implements WeatherSpecialistWorkflow {
        @Override
        public String ask(String question) {
            return TemporalChatClient.builder(ActivityChatModel.forDefault())
                    .defaultSystem("""
                            You are a weather forecasting specialist. Geocode a city before asking for its
                            forecast, and use the caller's IP address when the user means "here".
                            Answer concisely, in plain text.
                            """)
                    .defaultTools(Workflow.newActivityStub(WeatherActivities.class, TOOL_OPTIONS))
                    .build()
                    .prompt().user(question).call().content();
        }
    }

    /** Specialist 2. Reached over Nexus, so its Workflow type is invisible to the caller. */
    public static class TravelSpecialistWorkflowImpl implements TravelSpecialistWorkflow {
        @Override
        public TravelPlannerService.AskResponse ask(TravelPlannerService.AskRequest request) {
            String answer = TemporalChatClient.builder(ActivityChatModel.forDefault())
                    .defaultSystem("""
                            You are a travel planning specialist. Explain destinations: what the place is,
                            and the country background a visitor needs - language, currency, region.
                            If no specific destination is named, say so rather than guessing.
                            Answer concisely, in plain text.
                            """)
                    .defaultTools(Workflow.newActivityStub(TravelActivities.class, TOOL_OPTIONS))
                    .build()
                    .prompt().user(request.question()).call().content();
            return new TravelPlannerService.AskResponse(answer);
        }
    }
}
