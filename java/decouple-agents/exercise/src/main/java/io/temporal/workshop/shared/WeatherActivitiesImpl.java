// ABOUTME: The weather Activities' implementations - every one is a network call.
// Registered on a Worker; never called directly from Workflow code.
package io.temporal.workshop.shared;

public class WeatherActivitiesImpl implements WeatherActivities {

    @Override
    public String getIpAddress() {
        return Http.getJson("https://icanhazip.com").trim();
    }

    @Override
    public String getLocationInfo(String ipAddress) {
        return Http.getJson("http://ip-api.com/json/" + Http.encode(ipAddress));
    }

    @Override
    public String getCoordinates(String city) {
        String body = Http.getJson(
                "https://geocoding-api.open-meteo.com/v1/search?count=1&name=" + Http.encode(city));

        // Open-Meteo omits `results` entirely when it cannot match the query. That reads as
        // success to a model, which then retries the identical call and burns turns. Hand back
        // an unambiguous miss instead.
        if (!body.contains("\"results\"")) {
            return """
                    {"error": "no_match", "query": "%s", "hint": "No location matched '%s'. Try just the city name, or check the spelling."}"""
                    .formatted(city, city);
        }
        return body;
    }

    @Override
    public String getWeather(double latitude, double longitude) {
        return Http.getJson(
                "https://api.open-meteo.com/v1/forecast"
                        + "?latitude=" + latitude
                        + "&longitude=" + longitude
                        + "&current=temperature_2m,weather_code,wind_speed_10m"
                        + "&temperature_unit=fahrenheit");
    }
}
