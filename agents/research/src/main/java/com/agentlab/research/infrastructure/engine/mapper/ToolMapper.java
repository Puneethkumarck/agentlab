package com.agentlab.research.infrastructure.engine.mapper;

import com.agentlab.research.domain.exchange.RateQuote;
import com.agentlab.research.domain.report.Citation;
import com.agentlab.research.domain.report.FinalAnswer;
import com.agentlab.research.infrastructure.engine.ExchangeRateToolResult;
import com.agentlab.research.infrastructure.engine.FinalAnswerArguments;

import java.math.BigDecimal;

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

  @Mapping(target = "source", source = "index")
  @Mapping(target = "pair", expression = "java(quote.source().pair().toString())")
  @Mapping(target = "rate", source = "quote.source.rate")
  @Mapping(target = "rateDate", source = "quote.source.rateDate")
  ExchangeRateToolResult toToolResult(
      int index, RateQuote quote, @Nullable BigDecimal amount, @Nullable BigDecimal converted);
}
