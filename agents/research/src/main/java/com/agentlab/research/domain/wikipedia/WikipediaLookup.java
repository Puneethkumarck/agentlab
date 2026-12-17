package com.agentlab.research.domain.wikipedia;

import com.agentlab.research.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.research.domain.report.WikipediaSource;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WikipediaLookup {

  private final WikipediaProvider provider;

  public List<WikipediaHit> search(@Nullable String query) {
    return provider.search(required("query", query));
  }

  public PageRead read(@Nullable String title, int maxChars) {
    var article = provider.page(required("title", title));
    var source =
        new WikipediaSource(
            provider.name(),
            article.title(),
            article.url(),
            article.revisionId(),
            article.fetchedAt());
    return new PageRead(source, WikipediaExtract.bounded(article.extract(), maxChars));
  }

  private static String required(String name, @Nullable String value) {
    if (value == null || value.isBlank()) {
      throw InvalidToolArgumentException.blank(name);
    }
    var stripped = value.strip();
    if ("title".equals(name) && stripped.contains("|")) {
      throw InvalidToolArgumentException.invalidTitle(stripped);
    }
    return stripped;
  }
}
