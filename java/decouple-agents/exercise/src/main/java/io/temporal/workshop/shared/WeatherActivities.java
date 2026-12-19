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

    // TODO 1: The agent can find out where the caller is, but it cannot look up a city or a
    // forecast: the two methods below are Activities the model cannot see. Annotate each one
    // like the two above - @Tool on the method, @ToolParam on every argument:
    //
    //   getCoordinates  "Get the latitude and longitude for a city name."
    //                   city: "The city name to look up"
    //   getWeather      "Get the current temperature in Fahrenheit, weather code and wind speed
    //                    for a latitude/longitude pair."
    //                   latitude: "Latitude of the location"   longitude: "Longitude of the location"
    //
    // The description is all the model has to choose a tool by, so it is worth writing well.
    String getCoordinates(String city);

    String getWeather(double latitude, double longitude);
}
