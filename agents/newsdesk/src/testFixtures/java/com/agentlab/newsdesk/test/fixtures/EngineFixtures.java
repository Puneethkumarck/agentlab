package com.agentlab.newsdesk.test.fixtures;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.selected;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.vote;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.writtenStory;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.platform.test.model.ScriptedChatModel.refusal;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.application.config.CallProperties;
import com.agentlab.newsdesk.application.config.PromptProperties;
import com.agentlab.newsdesk.application.config.VariantProperties;
import com.agentlab.newsdesk.domain.digest.DigestEngine;
import com.agentlab.newsdesk.domain.digest.StoredDigestRepository;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.infrastructure.engine.BaselineWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.ChainWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.DigestPrompts;
import com.agentlab.newsdesk.infrastructure.engine.EvaluatorWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.FanOut;
import com.agentlab.newsdesk.infrastructure.engine.OrchestratorWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.ParallelWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.RouteWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.StageOptionsFactory;
import com.agentlab.newsdesk.infrastructure.engine.StoredDigests;
import com.agentlab.newsdesk.infrastructure.engine.StoryPlanner;
import com.agentlab.newsdesk.infrastructure.engine.StoryWorkers;
import com.agentlab.newsdesk.infrastructure.engine.StoryWriter;
import com.agentlab.newsdesk.infrastructure.engine.WorkflowDigestAdapter;
import com.agentlab.newsdesk.infrastructure.engine.mapper.ChainReplyMapperImpl;
import com.agentlab.newsdesk.infrastructure.engine.mapper.DigestReplyMapperImpl;
import com.agentlab.newsdesk.infrastructure.engine.mapper.ParallelReplyMapperImpl;
import com.agentlab.newsdesk.infrastructure.engine.mapper.ReviewReplyMapperImpl;
import com.agentlab.newsdesk.infrastructure.engine.mapper.RouteReplyMapperImpl;
import com.agentlab.newsdesk.test.digest.InMemoryStoredDigests;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.checkpoint.CheckpointStore;
import com.agentlab.platform.checkpoint.EarlierRun;
import com.agentlab.platform.checkpoint.InMemoryCheckpointStore;
import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.run.ModelPrices;
import com.agentlab.platform.run.PaidUsage;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.SavedStage;
import com.agentlab.platform.stage.StageFixtures;
import com.agentlab.platform.telemetry.RunTelemetry;
import com.agentlab.platform.test.model.ScriptedChatModel;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;

@NoArgsConstructor(access = PRIVATE)
public final class EngineFixtures {

  public static final PromptProperties CURRENT_PROMPTS =
      new PromptProperties(
          "v4",
          "v2",
          "v2",
          "v1",
          "v1",
          "v1",
          new PromptProperties.Chain("v2", "v1", "v2", "v1", "v2", "v1", "v1"),
          new PromptProperties.Route("v2", "v1", "v1", "v1", "v1", "v1"),
          new PromptProperties.Parallel("v2", "v1"),
          new PromptProperties.OrchestratorWorkers("v2", "v1", "v2"),
          new PromptProperties.EvaluatorOptimizer("v2", "v1", "v2", "v1", "v1"));

  private static final int ONE_AT_A_TIME = 1;

  public static DigestEngine engine(ChatModel model) {
    return engine(model, new InMemoryCheckpointStore());
  }

  public static DigestEngine engine(ChatModel model, CheckpointStore checkpoints) {
    return engine(model, checkpoints, ONE_AT_A_TIME);
  }

  public static Function<Prompt, ChatResponse> planThenStories(String plan) {
    return prompt ->
        prompt.getContents().contains("Return the stories of this day")
            ? text(plan)
            : text(writtenStory());
  }

  public static List<ChatResponse> planAndStories(String plan, String... stories) {
    return Stream.concat(Stream.of(plan), Arrays.stream(stories))
        .map(ScriptedChatModel::text)
        .toList();
  }

  public static ChatResponse[] ballots(String ballots) {
    return ballots
        .chars()
        .filter(ballot -> ballot != ' ')
        .mapToObj(ballot ->
            switch (ballot) {
              case 'y' -> text(vote(true));
              case 'n' -> text(vote(false));
              case 'r' -> refusal();
              default -> text("{}");
            })
        .toArray(ChatResponse[]::new);
  }

  public static DigestEngine engine(ChatModel model, CheckpointStore checkpoints, int atOnce) {
    return engine(model, checkpoints, atOnce, event -> {});
  }

  public static DigestEngine engine(
      ChatModel model, CheckpointStore checkpoints, int atOnce, AuditLog audit) {
    return engine(model, checkpoints, atOnce, audit, new InMemoryStoredDigests());
  }

  public static DigestEngine engine(
      ChatModel model, CheckpointStore checkpoints, StoredDigestRepository stored) {
    return engine(model, checkpoints, ONE_AT_A_TIME, event -> {}, stored);
  }

  private static DigestEngine engine(
      ChatModel model,
      CheckpointStore checkpoints,
      int atOnce,
      AuditLog audit,
      StoredDigestRepository stored) {
    var ids = Map.of("anthropic", "primary");
    var options =
        new StageOptionsFactory(
            new AgentModelProperties("anthropic", ids, ids, null, null, null, null, null, null));
    var stages = StageFixtures.caller(model, StageFixtures.guardrails(), options.forStages());
    var prompts = new DigestPrompts(new PromptRegistry(), CURRENT_PROMPTS);
    var planner = new StoryPlanner(stages, prompts, new ChainReplyMapperImpl());
    var limits = new VariantProperties.Limits(6, 80_000, 1_200, Duration.ofMinutes(4));
    var workerLimits = new VariantProperties.Limits(22, 80_000, 1_200, Duration.ofMinutes(4));
    var editorLimits =
        new VariantProperties.EditorLimits(12, 80_000, 1_200, Duration.ofMinutes(4), 8);
    var voteLimits = new VariantProperties.VoteLimits(2, 80_000, 8_000, Duration.ofMinutes(4));
    var variants =
        new VariantProperties(limits, limits, limits, voteLimits, workerLimits, editorLimits);
    var fanOut = new FanOut(new CallProperties(atOnce));
    var telemetry =
        new RunTelemetry(
            "newsdesk",
            ObservationRegistry.NOOP,
            new SimpleMeterRegistry(),
            new ModelPrices(Map.of()));
    var workers = new StoryWorkers(fanOut, stages, prompts, new RouteReplyMapperImpl(), telemetry);
    var writer = new StoryWriter(stages, prompts, new ChainReplyMapperImpl());
    return new WorkflowDigestAdapter(
        List.of(
            new BaselineWorkflow(stages, prompts, new DigestReplyMapperImpl(), variants),
            new ChainWorkflow(planner, writer, prompts, variants),
            new RouteWorkflow(planner, stages, prompts, new RouteReplyMapperImpl(), variants),
            new ParallelWorkflow(
                fanOut, planner, writer, stages, prompts, new ParallelReplyMapperImpl(), variants),
            new OrchestratorWorkflow(
                workers, stages, prompts, new ChainReplyMapperImpl(), variants),
            new EvaluatorWorkflow(
                stages,
                prompts,
                new DigestReplyMapperImpl(),
                new ReviewReplyMapperImpl(),
                variants)),
        options,
        audit,
        telemetry,
        checkpoints,
        new StoredDigests(stored, ObservationRegistry.NOOP));
  }

  public static InMemoryCheckpointStore afterTheFirstStage(PaidUsage usage) {
    var store = new InMemoryCheckpointStore();
    var model = ScriptedChatModel.replying(text(selected(3)), refusal());
    engine(model, store).digest(dayOf(ORDINARY_DAY), Variant.CHAIN, false);
    return resumable(store, usage);
  }

  public static InMemoryCheckpointStore resumable(InMemoryCheckpointStore ended, PaidUsage usage) {
    var pinned =
        ended.stages().stream()
            .filter(stage -> stage.model().equals("primary"))
            .toArray(SavedStage[]::new);
    return new InMemoryCheckpointStore(
        new EarlierRun(RunId.random(), usage, pinned.length), pinned);
  }
}
