package com.agentlab.research.infrastructure.engine;

import com.agentlab.research.domain.exchange.ExchangeRateLookup;

import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ExchangeRateTool {

  private final ExchangeRateLookup lookup;

  @Tool(
      name = "exchange_rate",
      description =
          "Gets the European Central Bank exchange rate between two currencies, today or on a past"
              + " date, and converts an amount at that rate. Use it for any currency rate or"
              + " conversion; never compute a conversion yourself. Do not use it for"
              + " cryptocurrencies, which it does not cover. The result's source number is what"
              + " final_answer cites.")
  public ExchangeRateToolResult exchangeRate(
      @ToolParam(description = "ISO 4217 code of the currency to convert from, such as NOK")
          String from,
      @ToolParam(description = "ISO 4217 code of the currency to convert to, such as EUR")
          String to,
      @ToolParam(
              required = false,
              description = "Rate date as YYYY-MM-DD; omit for the latest rate")
          @Nullable LocalDate date,
      @ToolParam(
              required = false,
              description = "Amount in the from currency to convert; omit for the rate only")
          @Nullable BigDecimal amount,
      ToolContext context) {
    var quote = lookup.quote(from, to, date, amount);
    var source = quote.source();
    var index = ResearchRun.from(context).sources().add(source);
    return new ExchangeRateToolResult(
        index,
        source.pair().toString(),
        source.rate(),
        source.rateDate(),
        amount,
        quote.converted());
  }
}
