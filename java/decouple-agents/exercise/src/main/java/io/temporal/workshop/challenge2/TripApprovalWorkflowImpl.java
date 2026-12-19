// ABOUTME: Challenge 2 - the agent proposes an irreversible action and stops until a human approves.
// The pause is a Workflow.await inside a tool; the approval is a Signal; the booking is an Activity.
package io.temporal.workshop.challenge2;

import io.temporal.activity.ActivityOptions;
import io.temporal.springai.chat.TemporalChatClient;
import io.temporal.springai.model.ActivityChatModel;
import io.temporal.workflow.Workflow;
import io.temporal.workshop.shared.WeatherActivities;
import java.time.Duration;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

public class TripApprovalWorkflowImpl implements TripApprovalWorkflow {

    private static final String INSTRUCTIONS =
            """
            You are a travel assistant. Use the weather tools to check conditions at the
            destination, then call bookTrip to reserve the trip. Never claim a trip is
            booked unless the bookTrip tool has returned a confirmation.
            Answer in plain text.
            """;

    private static final ActivityOptions TOOL_OPTIONS =
            ActivityOptions.newBuilder().setStartToCloseTimeout(Duration.ofSeconds(30)).build();

    private final BookingActivities booking = Workflow.newActivityStub(BookingActivities.class, TOOL_OPTIONS);

    private Proposal proposal;
    private boolean approved;

    /**
     * A plain object with a {@code @Tool} method - not an Activity stub. The Temporal Spring AI
     * integration runs a plain tool directly on the Workflow thread, which is exactly what lets
     * it wait for a human: {@code Workflow.await} is a durable pause, not a sleeping thread.
     */
    public class ApprovalGatedBooking {

        @Tool(description = "Reserve a trip. Spends the user's money, so a human must approve it first.")
        public String bookTrip(
                @ToolParam(description = "City to travel to.") String destination,
                @ToolParam(description = "Departure date as YYYY-MM-DD.") String departureDate) {
            proposal = new Proposal(destination, departureDate);

            // TODO 4: Nothing here waits for the human. Park the Workflow until one approves -
            // add this on the line below, before the booking:
            //
            //     Workflow.await(() -> approved);
            //
            // Workflow.await is not a sleeping thread. The Workflow Task completes, the Worker
            // moves on to other work, and the state lives on the Temporal server. Nothing polls
            // and nothing is paid for; the Worker could be replaced entirely and the run would
            // still resume when the Signal lands - mid-tool-call, with the conversation intact.

            // The side effect is an Activity, so it runs once and is recorded.
            return booking.bookTrip(destination, departureDate);
        }
    }

    @Override
    public String plan(String question) {
        WeatherActivities weather = Workflow.newActivityStub(WeatherActivities.class, TOOL_OPTIONS);

        ChatClient agent =
                TemporalChatClient.builder(ActivityChatModel.forDefault())
                        .defaultSystem(INSTRUCTIONS)
                        .defaultTools(weather, new ApprovalGatedBooking())
                        .build();

        return agent.prompt().user(question).call().content();
    }

    @Override
    public Proposal pendingProposal() {
        return approved ? null : proposal;
    }

    @Override
    public void approve() {
        approved = true;
    }
}
