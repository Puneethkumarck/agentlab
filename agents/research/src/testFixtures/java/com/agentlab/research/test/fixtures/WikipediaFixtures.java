package com.agentlab.research.test.fixtures;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FETCHED_AT;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.research.domain.report.WikipediaSource;
import com.agentlab.research.domain.wikipedia.WikipediaArticle;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class WikipediaFixtures {

  public static final String WIKIPEDIA = "en.wikipedia.org";
  public static final String OCEANARIUM_TITLE = "Lisbon Oceanarium";
  public static final String OCEANARIUM_URL = "https://en.wikipedia.org/wiki/Lisbon_Oceanarium";
  public static final long OCEANARIUM_REVISION = 1268234567L;
  public static final String OCEANARIUM_EXTRACT =
      "The Lisbon Oceanarium opened. It was built for Expo '98 and opened on 22 May 1998.";
  public static final WikipediaArticle OCEANARIUM =
      new WikipediaArticle(
          OCEANARIUM_TITLE, OCEANARIUM_URL, OCEANARIUM_REVISION, OCEANARIUM_EXTRACT, FETCHED_AT);
  public static final WikipediaSource OCEANARIUM_SOURCE =
      new WikipediaSource(
          WIKIPEDIA, OCEANARIUM_TITLE, OCEANARIUM_URL, OCEANARIUM_REVISION, FETCHED_AT);

  public static String wikiSearch(String id, String query) {
    return toolUse(id, "wiki_search", "{\"query\":\"%s\"}".formatted(query));
  }
}
