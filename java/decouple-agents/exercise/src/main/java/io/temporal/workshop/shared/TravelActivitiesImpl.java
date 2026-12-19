// ABOUTME: The travel Activities' implementations - Wikipedia and REST Countries lookups.
package io.temporal.workshop.shared;

public class TravelActivitiesImpl implements TravelActivities {

    @Override
    public String getWikipediaSummary(String topic) {
        return Http.getJson("https://en.wikipedia.org/api/rest_v1/page/summary/" + Http.encode(topic));
    }

    @Override
    public String getCountryInfo(String country) {
        return Http.getJson(
                "https://restcountries.com/v3.1/name/" + Http.encode(country)
                        + "?fields=name,capital,currencies,languages,region,subregion,timezones");
    }
}
