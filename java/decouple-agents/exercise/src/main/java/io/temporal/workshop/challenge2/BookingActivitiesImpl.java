// ABOUTME: A stand-in reservation system. What matters is that it is an Activity:
// it runs once, its result is recorded in history, and no replay ever books the trip twice.
package io.temporal.workshop.challenge2;

public class BookingActivitiesImpl implements BookingActivities {

    @Override
    public String bookTrip(String destination, String departureDate) {
        String prefix = destination.substring(0, Math.min(3, destination.length())).toUpperCase();
        return """
                {"status": "confirmed", "destination": "%s", "departureDate": "%s", "reference": "TRIP-%s-%s"}"""
                .formatted(destination, departureDate, prefix, departureDate.replace("-", ""));
    }
}
