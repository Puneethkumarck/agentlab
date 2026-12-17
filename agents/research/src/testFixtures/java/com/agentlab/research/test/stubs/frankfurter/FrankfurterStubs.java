package com.agentlab.research.test.stubs.frankfurter;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.MappingBuilder;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.stubbing.Scenario;

public final class FrankfurterStubs {

  public static final String BASE_PATH = "/frankfurter/v1";

  private final WireMockServer server;

  public FrankfurterStubs(WireMockServer server) {
    this.server = server;
  }

  public void stubLatestRate(String base, String quote, String rateDate, String rate) {
    stubRate("latest", base, quote, rateDate, rate);
  }

  public void stubRateOn(String date, String base, String quote, String rateDate, String rate) {
    stubRate(date, base, quote, rateDate, rate);
  }

  public void stubLatestRateWithoutRates(String base, String quote) {
    server.stubFor(
        get(urlPathEqualTo(BASE_PATH + "/latest"))
            .withQueryParam("base", equalTo(base))
            .withQueryParam("symbols", equalTo(quote))
            .willReturn(
                okJson(
                    "{\"amount\":1.0,\"base\":\"%s\",\"date\":\"2026-12-16\",\"rates\":{}}"
                        .formatted(base))));
  }

  public void stubLatest(String base, String quote, ResponseDefinitionBuilder response) {
    server.stubFor(latest(base, quote).willReturn(response));
  }

  public void stubLatestFailingOnceThenRate(
      String base, String quote, int status, String rateDate, String rate) {
    server.stubFor(
        latest(base, quote)
            .inScenario("flaky")
            .whenScenarioStateIs(Scenario.STARTED)
            .willReturn(aResponse().withStatus(status))
            .willSetStateTo("recovered"));
    server.stubFor(
        latest(base, quote)
            .inScenario("flaky")
            .whenScenarioStateIs("recovered")
            .willReturn(okJson(body(base, quote, rateDate, rate))));
  }

  public int latestRequestCount() {
    return server
        .countRequestsMatching(getRequestedFor(urlPathEqualTo(BASE_PATH + "/latest")).build())
        .getCount();
  }

  private static MappingBuilder latest(String base, String quote) {
    return get(urlPathEqualTo(BASE_PATH + "/latest"))
        .withQueryParam("base", equalTo(base))
        .withQueryParam("symbols", equalTo(quote));
  }

  private static String body(String base, String quote, String rateDate, String rate) {
    return "{\"amount\":1.0,\"base\":\"%s\",\"date\":\"%s\",\"rates\":{\"%s\":%s}}"
        .formatted(base, rateDate, quote, rate);
  }

  private void stubRate(String path, String base, String quote, String rateDate, String rate) {
    server.stubFor(
        get(urlPathEqualTo(BASE_PATH + "/" + path))
            .withQueryParam("base", equalTo(base))
            .withQueryParam("symbols", equalTo(quote))
            .willReturn(
                okJson(
                    "{\"amount\":1.0,\"base\":\"%s\",\"date\":\"%s\",\"rates\":{\"%s\":%s}}"
                        .formatted(base, rateDate, quote, rate))));
  }
}
