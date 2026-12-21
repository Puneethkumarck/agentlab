package com.agentlab.newsdesk.test.fixtures;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.selected;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.platform.test.model.ScriptedChatModel.refusal;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.application.config.PromptProperties;
import com.agentlab.newsdesk.application.config.VariantProperties;
import com.agentlab.newsdesk.domain.digest.DigestEngine;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.infrastructure.engine.BaselineWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.ChainWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.DigestPrompts;
import com.agentlab.newsdesk.infrastructure.engine.RouteWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.StageOptionsFactory;
import com.agentlab.newsdesk.infrastructure.engine.StoryPlanner;
import com.agentlab.newsdesk.infrastructure.engine.WorkflowDigestAdapter;
import com.agentlab.newsdesk.infrastructure.engine.mapper.ChainReplyMapperImpl;
import com.agentlab.newsdesk.infrastructure.engine.mapper.DigestReplyMapperImpl;
import com.agentlab.newsdesk.infrastructure.engine.mapper.RouteReplyMapperImpl;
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
import java.util.List;
import java.util.Map;

import org.springframework.ai.chat.model.ChatModel;

@NoArgsConstructor(access = PRIVATE)
public final class EngineFixtures {

  public static final PromptProperties FIRST_PROMPTS =
      new PromptProperties(
          "v1",
          "v1",
          "v1",
          "v1",
          "v1",
          "v1",
          new PromptProperties.Chain("v1", "v1", "v1", "v1", "v1", "v1", "v1"),
          new PromptProperties.Route("v1", "v1", "v1", "v1", "v1", "v1"));

  public static DigestEngine engine(ChatModel model) {
    return engine(model, new InMemoryCheckpointStore());
  }

  public static DigestEngine engine(ChatModel model, CheckpointStore checkpoints) {
    var ids = Map.of("anthropic", "primary");
    var options =
        new StageOptionsFactory(
            new AgentModelProperties("anthropic", ids, ids, null, null, null, null, null, null));
    var stages = StageFixtures.caller(model, StageFixtures.guardrails(), options.forStages());
    var prompts = new DigestPrompts(new PromptRegistry(), FIRST_PROMPTS);
    var planner = new StoryPlanner(stages, prompts, new ChainReplyMapperImpl());
    var limits = new VariantProperties.Limits(6, 80_000, 1_200, Duration.ofMinutes(4));
    var variants = new VariantProperties(limits, limits, limits);
    return new WorkflowDigestAdapter(
        List.of(
            new BaselineWorkflow(stages, prompts, new DigestReplyMapperImpl(), variants),
            new ChainWorkflow(planner, stages, prompts, new ChainReplyMapperImpl(), variants),
            new RouteWorkflow(planner, stages, prompts, new RouteReplyMapperImpl(), variants)),
        options,
        event -> {},
        new RunTelemetry(
            "newsdesk",
            ObservationRegistry.NOOP,
            new SimpleMeterRegistry(),
            new ModelPrices(Map.of())),
        checkpoints);
  }

  public static InMemoryCheckpointStore afterTheFirstStage(PaidUsage usage) {
    var store = new InMemoryCheckpointStore();
    var model = ScriptedChatModel.replying(text(selected(3)), refusal());
    engine(model, store).digest(dayOf(ORDINARY_DAY), Variant.CHAIN, false);
    return new InMemoryCheckpointStore(
        new EarlierRun(RunId.random(), usage), store.stages().toArray(SavedStage[]::new));
  }
}
