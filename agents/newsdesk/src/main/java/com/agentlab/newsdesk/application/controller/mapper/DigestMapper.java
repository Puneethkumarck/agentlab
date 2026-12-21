package com.agentlab.newsdesk.application.controller.mapper;

import com.agentlab.newsdesk.api.model.CitationResponse;
import com.agentlab.newsdesk.api.model.DigestRequest;
import com.agentlab.newsdesk.api.model.DigestResponse;
import com.agentlab.newsdesk.api.model.DigestRunResponse;
import com.agentlab.newsdesk.application.controller.ErrorCodes;
import com.agentlab.newsdesk.domain.digest.Digest;
import com.agentlab.newsdesk.domain.digest.DigestQuery;
import com.agentlab.newsdesk.domain.digest.DigestResult;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.newsday.FeedGap;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

import java.time.Instant;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper
public interface DigestMapper {

  @Mapping(target = "variant", source = "variant", qualifiedByName = "variant")
  @Mapping(target = "fresh", expression = "java(Boolean.TRUE.equals(request.fresh()))")
  DigestQuery toQuery(DigestRequest request);

  default DigestRunResponse toResponse(DigestResult result) {
    return switch (result.run()) {
      case DigestRun.Answered answered ->
          toAnswered(answered, result.resumedFrom(), result.builtAt(), result.gaps());
      case DigestRun.NotFound notFound ->
          toNotFound(notFound, result.resumedFrom(), result.builtAt(), result.gaps());
      case DigestRun.InvalidAnswer invalid -> toInvalidAnswer(invalid, result.resumedFrom());
      case DigestRun.Stopped stopped -> toStopped(stopped, result.resumedFrom());
    };
  }

  @Mapping(target = "outcome", expression = "java(run.outcome())")
  @Mapping(target = "errorCode", ignore = true)
  @Mapping(target = "runId", source = "run.runId.value")
  @Mapping(target = "resumedFrom", source = "resumedFrom.value")
  @Mapping(target = "stored", expression = "java(builtAt != null)")
  @Mapping(target = "builtAt", source = "builtAt")
  @Mapping(target = "stage", ignore = true)
  @Mapping(target = "feedsWithGap", source = "gaps")
  @Mapping(target = "digest", source = "run.digest")
  DigestRunResponse toAnswered(
      DigestRun.Answered run,
      @Nullable RunId resumedFrom,
      @Nullable Instant builtAt,
      List<FeedGap> gaps);

  @Mapping(target = "outcome", expression = "java(run.outcome())")
  @Mapping(target = "errorCode", expression = "java(errorCodeOf(run.outcome()))")
  @Mapping(target = "runId", source = "run.runId.value")
  @Mapping(target = "resumedFrom", source = "resumedFrom.value")
  @Mapping(target = "stored", expression = "java(builtAt != null)")
  @Mapping(target = "builtAt", source = "builtAt")
  @Mapping(target = "stage", ignore = true)
  @Mapping(target = "feedsWithGap", source = "gaps")
  @Mapping(target = "digest", ignore = true)
  DigestRunResponse toNotFound(
      DigestRun.NotFound run,
      @Nullable RunId resumedFrom,
      @Nullable Instant builtAt,
      List<FeedGap> gaps);

  @Mapping(target = "outcome", expression = "java(run.outcome())")
  @Mapping(target = "errorCode", expression = "java(errorCodeOf(run.outcome()))")
  @Mapping(target = "runId", source = "run.runId.value")
  @Mapping(target = "resumedFrom", source = "resumedFrom.value")
  @Mapping(target = "stored", constant = "false")
  @Mapping(target = "builtAt", ignore = true)
  @Mapping(target = "stage", source = "run.stage")
  @Mapping(target = "feedsWithGap", ignore = true)
  @Mapping(target = "digest", ignore = true)
  DigestRunResponse toInvalidAnswer(DigestRun.InvalidAnswer run, @Nullable RunId resumedFrom);

  @Mapping(target = "outcome", source = "run.outcome")
  @Mapping(target = "errorCode", expression = "java(errorCodeOf(run.outcome()))")
  @Mapping(target = "runId", source = "run.runId.value")
  @Mapping(target = "resumedFrom", source = "resumedFrom.value")
  @Mapping(target = "stored", constant = "false")
  @Mapping(target = "builtAt", ignore = true)
  @Mapping(target = "stage", ignore = true)
  @Mapping(target = "feedsWithGap", ignore = true)
  @Mapping(target = "digest", ignore = true)
  DigestRunResponse toStopped(DigestRun.Stopped run, @Nullable RunId resumedFrom);

  DigestResponse toDigest(Digest digest);

  @Mapping(target = "item", source = "number")
  @Mapping(target = "link", source = "link.value")
  CitationResponse toCitation(FeedItem item);

  default String toFeed(FeedGap gap) {
    return gap.feed();
  }

  default String errorCodeOf(RunOutcome outcome) {
    return ErrorCodes.CODES.of(outcome).orElseThrow();
  }

  @Named("variant")
  default @Nullable Variant toVariant(@Nullable String variant) {
    return variant == null ? null : Variant.of(variant);
  }
}
