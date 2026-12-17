package com.agentlab.research.infrastructure.client.wikipedia.mapper;

import com.agentlab.research.domain.wikipedia.WikipediaArticle;
import com.agentlab.research.domain.wikipedia.WikipediaHit;
import com.agentlab.research.infrastructure.client.wikipedia.WikipediaSearchResponse;

import java.time.Instant;
import java.util.List;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.web.util.HtmlUtils;

@Mapper
public interface WikipediaMapper {

  Pattern MARKUP = Pattern.compile("<[^>]*>");

  List<WikipediaHit> toHits(List<WikipediaSearchResponse.Hit> hits);

  @Mapping(target = "snippet", expression = "java(plainText(hit.snippet()))")
  WikipediaHit toHit(WikipediaSearchResponse.Hit hit);

  WikipediaArticle toArticle(
      String title, String url, long revisionId, String extract, Instant fetchedAt);

  default String plainText(@Nullable String html) {
    return html == null ? "" : HtmlUtils.htmlUnescape(MARKUP.matcher(html).replaceAll("")).strip();
  }
}
