package com.agentlab.research.test.stubs.openmeteo;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;

public final class OpenMeteoStubs {

  public static final String GEOCODING_PATH = "/open-meteo/geocoding";
  public static final String FORECAST_PATH = "/open-meteo/forecast";
  public static final String ARCHIVE_PATH = "/open-meteo/archive";
  private static final String SEARCH = GEOCODING_PATH + "/v1/search";
  private static final String FORECAST = FORECAST_PATH + "/v1/forecast";
  private static final String ARCHIVE = ARCHIVE_PATH + "/v1/archive";

  private final WireMockServer server;

  public OpenMeteoStubs(WireMockServer server) {
    this.server = server;
  }

  public void stubGeocode(String name, String... resultsJson) {
    stubGeocode(
        name,
        okJson(
            resultsJson.length == 0
                ? "{\"generationtime_ms\":0.5}"
                : "{\"results\":[" + String.join(",", resultsJson) + "]}"));
  }

  public void stubGeocode(String name, ResponseDefinitionBuilder response) {
    server.stubFor(
        get(urlPathEqualTo(SEARCH))
            .withQueryParam("name", equalTo(name))
            .withQueryParam("count", equalTo("100"))
            .withQueryParam("language", equalTo("en"))
            .willReturn(response));
  }

  public void stubCurrent(String latitude, String longitude, ResponseDefinitionBuilder response) {
    server.stubFor(
        get(urlPathEqualTo(FORECAST))
            .withQueryParam("latitude", equalTo(latitude))
            .withQueryParam("longitude", equalTo(longitude))
            .withQueryParam("timezone", equalTo("auto"))
            .withQueryParam(
                "current", equalTo("temperature_2m,precipitation,wind_speed_10m,weather_code"))
            .willReturn(response));
  }

  public void stubForecastDay(
      String latitude, String longitude, String date, ResponseDefinitionBuilder response) {
    stubDay(FORECAST, latitude, longitude, date, response);
  }

  public void stubArchiveDay(
      String latitude, String longitude, String date, ResponseDefinitionBuilder response) {
    stubDay(ARCHIVE, latitude, longitude, date, response);
  }

  public int dayRequestCount(String date) {
    return server
        .countRequestsMatching(
            getRequestedFor(urlPathMatching(".*/v1/(forecast|archive)"))
                .withQueryParam("start_date", equalTo(date))
                .build())
        .getCount();
  }

  public int geocodeRequestCount(String name) {
    return server
        .countRequestsMatching(
            getRequestedFor(urlPathEqualTo(SEARCH)).withQueryParam("name", equalTo(name)).build())
        .getCount();
  }

  public int currentRequestCount() {
    return server
        .countRequestsMatching(getRequestedFor(urlPathEqualTo(FORECAST)).build())
        .getCount();
  }

  public static String place(
      String name,
      String admin1,
      String country,
      String countryCode,
      String latitude,
      String longitude,
      long population) {
    return ("{\"id\":1,\"name\":\"%s\",\"latitude\":%s,\"longitude\":%s,\"country_code\":\"%s\","
            + "\"admin1\":\"%s\",\"country\":\"%s\",\"population\":%d,\"timezone\":\"UTC\"}")
        .formatted(name, latitude, longitude, countryCode, admin1, country, population);
  }

  public static ResponseDefinitionBuilder current(
      String timezone,
      String time,
      String temperature,
      String precipitation,
      String wind,
      int code) {
    return okJson(
        ("{\"timezone\":\"%s\",\"current\":{\"time\":\"%s\",\"interval\":900,\"temperature_2m\":%s,"
                + "\"precipitation\":%s,\"wind_speed_10m\":%s,\"weather_code\":%d}}")
            .formatted(timezone, time, temperature, precipitation, wind, code));
  }

  public static ResponseDefinitionBuilder day(
      String timezone, String date, String max, String min, String precipitation, int code) {
    return okJson(
        ("{\"timezone\":\"%s\",\"daily\":{\"time\":[\"%s\"],\"temperature_2m_max\":[%s],"
                + "\"temperature_2m_min\":[%s],\"precipitation_sum\":[%s],\"weather_code\":[%d]}}")
            .formatted(timezone, date, max, min, precipitation, code));
  }

  private void stubDay(
      String path,
      String latitude,
      String longitude,
      String date,
      ResponseDefinitionBuilder response) {
    server.stubFor(
        get(urlPathEqualTo(path))
            .withQueryParam("latitude", equalTo(latitude))
            .withQueryParam("longitude", equalTo(longitude))
            .withQueryParam("timezone", equalTo("auto"))
            .withQueryParam(
                "daily",
                equalTo("temperature_2m_max,temperature_2m_min,precipitation_sum,weather_code"))
            .withQueryParam("start_date", equalTo(date))
            .withQueryParam("end_date", equalTo(date))
            .willReturn(response));
  }
}
