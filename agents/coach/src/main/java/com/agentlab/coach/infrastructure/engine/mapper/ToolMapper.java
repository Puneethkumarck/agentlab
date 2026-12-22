package com.agentlab.coach.infrastructure.engine.mapper;

import com.agentlab.coach.domain.course.Concept;
import com.agentlab.coach.domain.episode.Episode;
import com.agentlab.coach.domain.mastery.ConceptProgress;
import com.agentlab.coach.domain.mastery.Progress;
import com.agentlab.coach.domain.memory.MemoryKind;
import com.agentlab.coach.domain.memory.Proposal;
import com.agentlab.coach.domain.turn.FinalReply;
import com.agentlab.coach.infrastructure.engine.ConceptToolResult;
import com.agentlab.coach.infrastructure.engine.FinalAnswerArguments;
import com.agentlab.coach.infrastructure.engine.ProgressToolResult;
import com.agentlab.coach.infrastructure.engine.ProgressToolResult.ConceptResult;
import com.agentlab.coach.infrastructure.engine.ProposalArguments;
import com.agentlab.coach.infrastructure.engine.RecallToolResult;
import com.agentlab.coach.infrastructure.engine.RecallToolResult.RecalledSession;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper
public interface ToolMapper {

  @Mapping(target = "text", source = "reply")
  @Mapping(target = "missingPart", source = "notFound")
  @Mapping(target = "concepts", source = "concepts", qualifiedByName = "distinct")
  @Mapping(target = "proposals", source = "memories", qualifiedByName = "proposals")
  FinalReply toDomain(FinalAnswerArguments arguments);

  ConceptToolResult toResult(Concept concept);

  @Mapping(target = "dueQuestions", expression = "java(progress.dueQuestions())")
  ProgressToolResult toResult(Progress progress);

  @Mapping(target = "id", source = "concept.id")
  @Mapping(target = "masteryPercent", source = "mastery", qualifiedByName = "wholePercent")
  ConceptResult toResult(ConceptProgress progress);

  default RecallToolResult toResult(List<Episode> episodes) {
    return new RecallToolResult(episodes.stream().map(this::toResult).toList());
  }

  @Mapping(target = "closedOn", source = "closedAt", qualifiedByName = "date")
  RecalledSession toResult(Episode episode);

  @Named("date")
  default String date(Instant time) {
    return time.atOffset(ZoneOffset.UTC).toLocalDate().toString();
  }

  @Named("wholePercent")
  default int wholePercent(double probability) {
    return (int) Math.floor(probability * 100);
  }

  @Named("proposals")
  default List<Proposal> proposals(@Nullable List<@Nullable ProposalArguments> memories) {
    return Objects.requireNonNullElse(memories, List.<@Nullable ProposalArguments>of()).stream()
        .filter(Objects::nonNull)
        .map(memory ->
            new Proposal(
                kind(memory.kind()),
                Objects.requireNonNullElse(memory.statement(), ""),
                Objects.requireNonNullElse(memory.quote(), ""),
                memory.replaces()))
        .toList();
  }

  private static @Nullable MemoryKind kind(@Nullable String name) {
    return Stream.of(MemoryKind.values())
        .filter(kind -> name != null && kind.name().equalsIgnoreCase(name.strip()))
        .findFirst()
        .orElse(null);
  }

  @Named("distinct")
  default List<String> distinct(@Nullable List<@Nullable String> concepts) {
    return Objects.requireNonNullElse(concepts, List.<@Nullable String>of()).stream()
        .map(concept -> Objects.requireNonNullElse(concept, "").strip())
        .distinct()
        .toList();
  }
}
