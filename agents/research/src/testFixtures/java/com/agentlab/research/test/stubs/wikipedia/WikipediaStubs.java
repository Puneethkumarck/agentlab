package com.agentlab.research.test.stubs.wikipedia;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.MappingBuilder;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

public final class WikipediaStubs {

  public static final String BASE_PATH = "/wikipedia";
  private static final String API = BASE_PATH + "/w/api.php";

  private final WireMockServer server;

  public WikipediaStubs(WireMockServer server) {
    this.server = server;
  }

  public void stubSearch(String query, String... hitsJson) {
    server.stubFor(
        search(query)
            .willReturn(
                okJson(
                    "{\"query\":{\"search\":["
                        + String.join(",", Arrays.asList(hitsJson))
                        + "]}}")));
  }

  public void stubPage(String title, String pageJson) {
    stubPage(title, pages(pageJson));
  }

  public void stubPage(String title, ResponseDefinitionBuilder response) {
    server.stubFor(page(title).willReturn(response));
  }

  public void stubPageInSequence(String title, ResponseDefinitionBuilder... responses) {
    var scenario = "page " + title;
    for (var i = 0; i < responses.length; i++) {
      var state = i == 0 ? Scenario.STARTED : "attempt " + (i + 1);
      var mapping = page(title).inScenario(scenario).whenScenarioStateIs(state);
      if (i < responses.length - 1) {
        mapping = mapping.willSetStateTo("attempt " + (i + 2));
      }
      server.stubFor(mapping.willReturn(responses[i]));
    }
  }

  public List<Instant> requestTimes() {
    return server.getAllServeEvents().stream()
        .map(ServeEvent::getRequest)
        .map(request -> request.getLoggedDate().toInstant())
        .sorted(Comparator.naturalOrder())
        .toList();
  }

  public List<Duration> gapsBetweenRequests() {
    var times = requestTimes();
    return IntStream.range(1, times.size())
        .mapToObj(i -> Duration.between(times.get(i - 1), times.get(i)))
        .toList();
  }

  public List<String> userAgents() {
    return server.getAllServeEvents().stream()
        .map(event -> event.getRequest().getHeader("User-Agent"))
        .toList();
  }

  public int searchRequestCount(String query) {
    return server
        .countRequestsMatching(
            getRequestedFor(urlPathEqualTo(API))
                .withQueryParam("list", equalTo("search"))
                .withQueryParam("srsearch", equalTo(query))
                .build())
        .getCount();
  }

  public int pageRequestCount(String title) {
    return server
        .countRequestsMatching(
            getRequestedFor(urlPathEqualTo(API))
                .withQueryParam("prop", equalTo("extracts|info|revisions"))
                .withQueryParam("titles", equalTo(title))
                .build())
        .getCount();
  }

  public static ResponseDefinitionBuilder pages(String... pageJson) {
    return okJson("{\"query\":{\"pages\":[" + String.join(",", pageJson) + "]}}");
  }

  public static String hit(String title, String snippet) {
    return "{\"ns\":0,\"title\":\"%s\",\"snippet\":\"%s\"}".formatted(title, snippet);
  }

  public static String article(String title, String url, long revisionId, String extract) {
    return ("{\"pageid\":1,\"ns\":0,\"title\":\"%s\",\"fullurl\":\"%s\",\"extract\":\"%s\","
            + "\"revisions\":[{\"revid\":%d,\"parentid\":1}]}")
        .formatted(title, url, extract, revisionId);
  }

  public static String missing(String title) {
    return "{\"ns\":0,\"title\":\"%s\",\"missing\":true}".formatted(title);
  }

  private static MappingBuilder search(String query) {
    return get(urlPathEqualTo(API))
        .withQueryParam("list", equalTo("search"))
        .withQueryParam("srsearch", equalTo(query));
  }

  private static MappingBuilder page(String title) {
    return get(urlPathEqualTo(API))
        .withQueryParam("prop", equalTo("extracts|info|revisions"))
        .withQueryParam("titles", equalTo(title));
  }
}
