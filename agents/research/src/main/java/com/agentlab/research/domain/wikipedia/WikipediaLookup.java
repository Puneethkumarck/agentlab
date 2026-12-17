package com.agentlab.research.domain.wikipedia;

import com.agentlab.research.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.research.domain.report.WikipediaSource;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WikipediaLookup {

  private final WikipediaProvider provider;
  private final Clock clock;

  public List<WikipediaHit> search(String query) {
    return provider.search(required("query", query));
  }

  public PageRead read(String title, int maxChars) {
    var article = provider.page(required("title", title));
    var source =
        new WikipediaSource(
            provider.name(), article.title(), article.url(), article.revisionId(), clock.instant());
    return new PageRead(source, WikipediaExtract.bounded(article.extract(), maxChars));
  }

  private static String required(String name, String value) {
    if (value.isBlank()) {
      throw InvalidToolArgumentException.blank(name);
    }
    return value.strip();
  }
}
