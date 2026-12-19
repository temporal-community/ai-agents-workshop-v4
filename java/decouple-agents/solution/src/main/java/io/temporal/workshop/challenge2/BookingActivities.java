// ABOUTME: The one Activity behind challenge 2's approval-gated tool.
// It stands in for a real booking system: the side effect a human wants to see before it happens.
package io.temporal.workshop.challenge2;

import io.temporal.activity.ActivityInterface;

@ActivityInterface
public interface BookingActivities {

    /** Reserve a trip. Runs only after a human has approved the agent's proposal. */
    String bookTrip(String destination, String departureDate);
}
