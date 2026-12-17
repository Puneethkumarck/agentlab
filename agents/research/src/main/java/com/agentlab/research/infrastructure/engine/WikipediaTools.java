package com.agentlab.research.infrastructure.engine;

import com.agentlab.research.application.config.ResearchProperties;
import com.agentlab.research.domain.wikipedia.WikipediaLookup;
import com.agentlab.research.infrastructure.engine.mapper.ToolMapper;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WikipediaTools {

  private final WikipediaLookup lookup;
  private final ToolMapper mapper;
  private final ResearchProperties properties;

  public static final String SEARCH = "wiki_search";
  public static final String PAGE = "wiki_page";

  @Tool(
      name = SEARCH,
      description =
          "Searches English Wikipedia and returns article titles with short snippets. Use it to"
              + " find the article that answers a topic question, then read that article with"
              + " wiki_page. Snippets are leads, not facts: never cite them. Do not use it for"
              + " exchange rates.")
  public List<WikipediaSearchToolResult> wikiSearch(
      @ToolParam(description = "What to search for, such as Lisbon Oceanarium") String query) {
    return mapper.toSearchResults(lookup.search(query));
  }

  @Tool(
      name = PAGE,
      description =
          "Reads one English Wikipedia article as plain text, cut to a fixed size, with its URL"
              + " and revision. Use a title wiki_search returned. The result's source number is"
              + " what final_answer cites. Do not use it for exchange rates.")
  public WikipediaPageToolResult wikiPage(
      @ToolParam(description = "Exact article title, as wiki_search returned it") String title,
      ToolContext context) {
    var page = lookup.read(title, properties.tools().wikipediaExtractMaxChars());
    var index = ResearchRunContext.from(context).sources().add(page.source());
    return mapper.toToolResult(index, page);
  }
}
