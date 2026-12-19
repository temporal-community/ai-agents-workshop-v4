// ABOUTME: The weather agent's tools, declared once with two annotations each.
// @Tool is what the model sees; @ActivityInterface makes every call a durable Temporal Activity.
package io.temporal.workshop.shared;

import io.temporal.activity.ActivityInterface;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/**
 * Pass an Activity stub of this interface to {@code TemporalChatClient.defaultTools(...)} and
 * each {@code @Tool} method becomes a tool the model can call. When it does, the Workflow does
 * not run the code: it schedules the Activity, and the Worker runs it. The call is recorded in
 * history, retried on failure, and replayed from history rather than re-executed.
 */
@ActivityInterface
public interface WeatherActivities {

    @Tool(description = "Get the public IP address of the machine running the agent. Use it to work out where 'here' is.")
    String getIpAddress();

    @Tool(description = "Get city, region, country, latitude and longitude for an IP address.")
    String getLocationInfo(@ToolParam(description = "An IPv4 or IPv6 address") String ipAddress);

    @Tool(description = "Get the latitude and longitude for a city name.")
    String getCoordinates(@ToolParam(description = "The city name to look up") String city);

    @Tool(description = "Get the current temperature in Fahrenheit, weather code and wind speed for a latitude/longitude pair.")
    String getWeather(
            @ToolParam(description = "Latitude of the location") double latitude,
            @ToolParam(description = "Longitude of the location") double longitude);
}
