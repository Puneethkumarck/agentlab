package com.agentlab.research.test.stubs.frankfurter;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

import com.github.tomakehurst.wiremock.WireMockServer;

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
