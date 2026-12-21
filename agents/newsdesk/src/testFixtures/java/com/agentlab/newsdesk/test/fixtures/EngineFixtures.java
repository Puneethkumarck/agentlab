package com.agentlab.newsdesk.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.application.config.PromptProperties;
import com.agentlab.newsdesk.application.config.VariantProperties;
import com.agentlab.newsdesk.domain.digest.DigestEngine;
import com.agentlab.newsdesk.infrastructure.engine.BaselineWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.DigestPrompts;
import com.agentlab.newsdesk.infrastructure.engine.StageOptionsFactory;
import com.agentlab.newsdesk.infrastructure.engine.WorkflowDigestAdapter;
import com.agentlab.newsdesk.infrastructure.engine.mapper.DigestReplyMapperImpl;
import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.run.ModelPrices;
import com.agentlab.platform.stage.StageFixtures;
import com.agentlab.platform.telemetry.RunTelemetry;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.ai.chat.model.ChatModel;

@NoArgsConstructor(access = PRIVATE)
public final class EngineFixtures {

  public static DigestEngine engine(ChatModel model) {
    var ids = Map.of("anthropic", "primary");
    var options =
        new StageOptionsFactory(
            new AgentModelProperties("anthropic", ids, ids, null, null, null, null, null, null));
    var workflow =
        new BaselineWorkflow(
            StageFixtures.caller(model, StageFixtures.guardrails(), options.forStages()),
            new DigestPrompts(
                new PromptRegistry(), new PromptProperties("v1", "v1", "v1", "v1", "v1")),
            new DigestReplyMapperImpl(),
            new VariantProperties(
                new VariantProperties.Limits(2, 40_000, 400, Duration.ofMinutes(4))));
    return new WorkflowDigestAdapter(
        List.of(workflow),
        options,
        event -> {},
        new RunTelemetry(
            "newsdesk",
            ObservationRegistry.NOOP,
            new SimpleMeterRegistry(),
            new ModelPrices(Map.of())));
  }
}
