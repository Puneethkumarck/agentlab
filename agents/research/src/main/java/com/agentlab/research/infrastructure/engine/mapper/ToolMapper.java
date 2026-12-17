package com.agentlab.research.infrastructure.engine.mapper;

import com.agentlab.research.domain.exchange.RateQuote;
import com.agentlab.research.domain.report.Citation;
import com.agentlab.research.domain.report.FinalAnswer;
import com.agentlab.research.domain.wikipedia.PageRead;
import com.agentlab.research.domain.wikipedia.WikipediaHit;
import com.agentlab.research.infrastructure.engine.ExchangeRateToolResult;
import com.agentlab.research.infrastructure.engine.FinalAnswerArguments;
import com.agentlab.research.infrastructure.engine.WikipediaPageToolResult;
import com.agentlab.research.infrastructure.engine.WikipediaSearchToolResult;

import java.math.BigDecimal;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ToolMapper {

  @Mapping(target = "answer", source = "answer", defaultValue = "")
  @Mapping(
      target = "citations",
      source = "citations",
      defaultExpression = "java(java.util.List.of())")
  FinalAnswer toDomain(FinalAnswerArguments arguments);

  default Citation toCitation(Integer source) {
    return new Citation(source);
  }

  List<WikipediaSearchToolResult> toSearchResults(List<WikipediaHit> hits);

  WikipediaSearchToolResult toSearchResult(WikipediaHit hit);

  @Mapping(target = "source", source = "index")
  @Mapping(target = "title", source = "page.source.title")
  @Mapping(target = "url", source = "page.source.url")
  @Mapping(target = "revisionId", source = "page.source.revisionId")
  @Mapping(target = "extract", source = "page.extract.text")
  @Mapping(target = "truncated", source = "page.extract.truncated")
  WikipediaPageToolResult toToolResult(int index, PageRead page);

  @Mapping(target = "source", source = "index")
  @Mapping(target = "pair", expression = "java(quote.source().pair().toString())")
  @Mapping(target = "rate", source = "quote.source.rate")
  @Mapping(target = "rateDate", source = "quote.source.rateDate")
  ExchangeRateToolResult toToolResult(
      int index, RateQuote quote, @Nullable BigDecimal amount, @Nullable BigDecimal converted);
}
