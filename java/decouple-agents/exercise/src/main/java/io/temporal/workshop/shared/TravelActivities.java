// ABOUTME: The travel specialist's tools - a Temporal Activity interface the model sees as tools.
// Used by the Java travel specialist in challenge 3; challenge 4 replaces it with Python.
package io.temporal.workshop.shared;

import io.temporal.activity.ActivityInterface;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

@ActivityInterface
public interface TravelActivities {

    @Tool(description = "Get a Wikipedia summary for a city, country, region, circuit or landmark.")
    String getWikipediaSummary(
            @ToolParam(description = "Article title, e.g. \"Monaco\" or \"Suzuka Circuit\"") String topic);

    @Tool(description = "Get country background: capital, currencies, languages, region and timezones.")
    String getCountryInfo(@ToolParam(description = "Country name, e.g. \"Japan\"") String country);
}
