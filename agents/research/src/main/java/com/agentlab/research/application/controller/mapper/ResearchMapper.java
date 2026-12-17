package com.agentlab.research.application.controller.mapper;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.api.model.AskQuestionRequest;
import com.agentlab.research.api.model.ExchangeRateSourceResponse;
import com.agentlab.research.api.model.ReportResponse;
import com.agentlab.research.api.model.ResearchResponse;
import com.agentlab.research.api.model.SourceResponse;
import com.agentlab.research.api.model.WeatherSourceResponse;
import com.agentlab.research.api.model.WikipediaSourceResponse;
import com.agentlab.research.application.controller.ErrorCodes;
import com.agentlab.research.domain.question.Question;
import com.agentlab.research.domain.report.ExchangeRateSource;
import com.agentlab.research.domain.report.ResearchReport;
import com.agentlab.research.domain.report.Source;
import com.agentlab.research.domain.report.WeatherSource;
import com.agentlab.research.domain.report.WikipediaSource;
import com.agentlab.research.domain.research.ResearchRun;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(imports = ErrorCodes.class)
public interface ResearchMapper {

  @Mapping(target = "text", source = "question")
  Question toDomain(AskQuestionRequest request);

  default ResearchResponse toResponse(ResearchRun run) {
    return switch (run) {
      case ResearchRun.Answered answered -> toAnsweredResponse(answered);
      case ResearchRun.NotFound notFound -> toNotFoundResponse(notFound);
      case ResearchRun.InvalidAnswer invalid -> toInvalidAnswerResponse(invalid);
      case ResearchRun.Stopped stopped -> toStoppedResponse(stopped);
    };
  }

  @Mapping(target = "errorCode", expression = "java(errorCodeOf(run.outcome()))")
  @Mapping(target = "runId", source = "runId.value")
  @Mapping(target = "report", ignore = true)
  @Mapping(target = "missingPart", ignore = true)
  ResearchResponse toStoppedResponse(ResearchRun.Stopped run);

  default String errorCodeOf(RunOutcome outcome) {
    return switch (outcome) {
      case STEP_LIMIT -> ErrorCodes.STEP_LIMIT;
      case BUDGET_EXHAUSTED -> ErrorCodes.BUDGET_EXHAUSTED;
      case TIMEOUT -> ErrorCodes.TIMEOUT;
      case STAGNATED -> ErrorCodes.STAGNATED;
      case GUARD_TRIPPED -> ErrorCodes.GUARD_TRIPPED;
      case MODEL_REFUSED -> ErrorCodes.MODEL_REFUSED;
      case ANSWERED, NOT_FOUND, INVALID_ANSWER ->
          throw new IllegalArgumentException("Not a stop outcome: " + outcome);
    };
  }

  @Mapping(target = "outcome", expression = "java(run.outcome())")
  @Mapping(target = "errorCode", ignore = true)
  @Mapping(target = "runId", source = "runId.value")
  @Mapping(target = "missingPart", ignore = true)
  ResearchResponse toAnsweredResponse(ResearchRun.Answered run);

  @Mapping(target = "outcome", expression = "java(run.outcome())")
  @Mapping(target = "errorCode", expression = "java(ErrorCodes.NOT_FOUND)")
  @Mapping(target = "runId", source = "runId.value")
  @Mapping(target = "report", ignore = true)
  ResearchResponse toNotFoundResponse(ResearchRun.NotFound run);

  @Mapping(target = "outcome", expression = "java(run.outcome())")
  @Mapping(target = "errorCode", expression = "java(ErrorCodes.INVALID_ANSWER)")
  @Mapping(target = "runId", source = "runId.value")
  @Mapping(target = "report", ignore = true)
  @Mapping(target = "missingPart", ignore = true)
  ResearchResponse toInvalidAnswerResponse(ResearchRun.InvalidAnswer run);

  ReportResponse toReport(ResearchReport report);

  default SourceResponse toSource(Source source) {
    return switch (source) {
      case ExchangeRateSource rate -> toExchangeRateSource(rate);
      case WikipediaSource article -> toWikipediaSource(article);
      case WeatherSource weather -> toWeatherSource(weather);
    };
  }

  @Mapping(target = "currencyPair", expression = "java(source.pair().toString())")
  ExchangeRateSourceResponse toExchangeRateSource(ExchangeRateSource source);

  WikipediaSourceResponse toWikipediaSource(WikipediaSource source);

  @Mapping(target = "place", expression = "java(source.place().label())")
  @Mapping(target = "country", source = "place.country")
  @Mapping(target = "latitude", source = "place.latitude")
  @Mapping(target = "longitude", source = "place.longitude")
  WeatherSourceResponse toWeatherSource(WeatherSource source);
}
