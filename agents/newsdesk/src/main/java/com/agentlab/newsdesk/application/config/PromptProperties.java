package com.agentlab.newsdesk.application.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("newsdesk.prompts")
public record PromptProperties(
    @NotBlank String relevanceRule,
    @NotBlank String rankingRule,
    @NotBlank String baselineSystem,
    @NotBlank String newsDay,
    @NotBlank String newsItem,
    @NotBlank String feedTextRule,
    @Valid @NotNull Chain chain,
    @Valid @NotNull Route route,
    @Valid @NotNull Parallel parallel,
    @Valid @NotNull OrchestratorWorkers orchestratorWorkers,
    @Valid @NotNull EvaluatorOptimizer evaluatorOptimizer) {

  public record Chain(
      @NotBlank String selectSystem,
      @NotBlank String selectItems,
      @NotBlank String groupSystem,
      @NotBlank String groupItems,
      @NotBlank String writeSystem,
      @NotBlank String writeStories,
      @NotBlank String writeStory) {}

  public record Route(
      @NotBlank String writeSystem,
      @NotBlank String writeStory,
      @NotBlank String regulationGuide,
      @NotBlank String marketGuide,
      @NotBlank String technologyGuide,
      @NotBlank String businessGuide) {}

  public record Parallel(@NotBlank String voteSystem, @NotBlank String voteItem) {}

  public record OrchestratorWorkers(
      @NotBlank String planSystem, @NotBlank String planItems, @NotBlank String workerSystem) {}

  public record EvaluatorOptimizer(
      @NotBlank String writerSystem,
      @NotBlank String rewriteDraft,
      @NotBlank String editorSystem,
      @NotBlank String editDraft,
      @NotBlank String draftStory) {}
}
