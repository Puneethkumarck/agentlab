package com.agentlab.research.application.controller;

import com.agentlab.research.api.model.CitationResponse;
import com.agentlab.research.api.model.ReportResponse;
import com.agentlab.research.api.model.ResearchResponse;
import com.agentlab.research.api.model.SourceResponse;
import com.agentlab.research.domain.report.ExchangeRateSource;
import com.agentlab.research.domain.report.ResearchReport;
import com.agentlab.research.domain.report.Source;
import com.agentlab.research.domain.research.ResearchResult;

import org.springframework.stereotype.Component;

@Component
public class ResearchResponseMapper {

  public ResearchResponse toResponse(ResearchResult result) {
    var report = result.report();
    return new ResearchResponse(
        result.outcome(),
        ErrorCodes.forOutcome(result.outcome()),
        result.runId().value(),
        report == null ? null : toReport(report));
  }

  private ReportResponse toReport(ResearchReport report) {
    return new ReportResponse(
        report.answer(),
        report.citations().stream()
            .map(citation -> new CitationResponse(citation.source()))
            .toList(),
        report.sources().stream().map(this::toSource).toList());
  }

  private SourceResponse toSource(Source source) {
    return switch (source) {
      case ExchangeRateSource rate ->
          new SourceResponse(
              "exchange_rate",
              rate.pair().toString(),
              rate.rate(),
              rate.rateDate(),
              rate.fetchedAt());
      default -> throw new UnsupportedSourceException(source);
    };
  }
}
