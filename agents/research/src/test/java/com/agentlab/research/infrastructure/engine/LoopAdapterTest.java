package com.agentlab.research.infrastructure.engine;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FIXED_CLOCK;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.audit.AuditEvent;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.guard.InjectionMarkerGuard;
import com.agentlab.platform.guard.PiiGuard;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.run.ModelPrices;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.telemetry.RunTelemetry;
import com.agentlab.research.application.config.ResearchProperties;
import com.agentlab.research.domain.exchange.ExchangeRateLookup;
import com.agentlab.research.domain.exchange.ExchangeRateProvider;
import com.agentlab.research.domain.question.Question;
import com.agentlab.research.domain.report.ReportValidator;
import com.agentlab.research.domain.weather.WeatherLookup;
import com.agentlab.research.domain.weather.WeatherProvider;
import com.agentlab.research.domain.wikipedia.WikipediaLookup;
import com.agentlab.research.domain.wikipedia.WikipediaProvider;
import com.agentlab.research.infrastructure.engine.mapper.ToolMapperImpl;
import com.agentlab.research.test.fixtures.ResearchPropertiesFixtures;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.ObservationRegistry;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.model.tool.ToolCallingManager;

/**
 * What the framework-loop and hand-written-loop adapter tests share: one adapter each, same tools.
 */
@ExtendWith(MockitoExtension.class)
abstract class LoopAdapterTest {

  protected static final ResearchProperties PROPERTIES = ResearchPropertiesFixtures.SCRIPTED;
  protected static final Question QUESTION = new Question("What is 100 NOK in EUR today?");

  protected final SimpleMeterRegistry meters = new SimpleMeterRegistry();
  protected final RunTelemetry telemetry =
      new RunTelemetry("research", ObservationRegistry.NOOP, meters, new ModelPrices(Map.of()));

  @Mock protected ExchangeRateProvider provider;
  @Mock protected WikipediaProvider wikipedia;
  @Mock protected WeatherProvider weather;

  protected final List<AuditEvent> events = new CopyOnWriteArrayList<>();
  protected final AuditLog audit = events::add;
  protected final Guardrails guardrails =
      new Guardrails(
          List.of(new InjectionMarkerGuard(), new PiiGuard()),
          List.of(new PiiGuard(), new InjectionMarkerGuard()),
          Duration.ofSeconds(1),
          audit);

  @AfterEach
  void closeGuardrails() {
    guardrails.close();
  }

  protected FrameworkLoopResearchAdapter frameworkAdapter(ChatModel model) {
    return frameworkAdapter(model, PROPERTIES);
  }

  protected FrameworkLoopResearchAdapter frameworkAdapter(
      ChatModel model, ResearchProperties properties) {
    return new FrameworkLoopResearchAdapter(
        client(
            model,
            new RepairingToolCallingManager(
                ToolCallingManager.builder().build(), new ReportValidator())),
        prompts(),
        new ModelOptionsFactory(ResearchPropertiesFixtures.MODEL),
        tools(),
        new ReportValidator(),
        properties,
        new GuardAdvisor(guardrails),
        audit,
        telemetry);
  }

  protected HandWrittenLoopResearchAdapter handWrittenAdapter(ChatModel model) {
    return handWrittenAdapter(model, PROPERTIES);
  }

  protected HandWrittenLoopResearchAdapter handWrittenAdapter(
      ChatModel model, ResearchProperties properties) {
    return handWrittenAdapter(model, properties, ToolCallingManager.builder().build());
  }

  protected HandWrittenLoopResearchAdapter handWrittenAdapter(
      ChatModel model, ResearchProperties properties, ToolCallingManager delegate) {
    var manager = new RepairingToolCallingManager(delegate, new ReportValidator());
    return new HandWrittenLoopResearchAdapter(
        client(model, manager),
        prompts(),
        new ModelOptionsFactory(ResearchPropertiesFixtures.MODEL),
        tools(),
        manager,
        new ReportValidator(),
        properties,
        guardrails,
        audit,
        telemetry);
  }

  protected double runs(RunOutcome outcome) {
    return meters.counter("agentlab.runs", "agent", "research", "outcome", outcome.name()).count();
  }

  private static ChatClient client(ChatModel model, ToolCallingManager manager) {
    return ChatClient.builder(
            model,
            ObservationRegistry.NOOP,
            null,
            null,
            ToolCallingAdvisor.builder().toolCallingManager(manager))
        .build();
  }

  private static ResearchPrompts prompts() {
    return new ResearchPrompts(new PromptRegistry(), FIXED_CLOCK, PROPERTIES);
  }

  private ResearchTools tools() {
    var mapper = new ToolMapperImpl();
    return new ResearchTools(
        new ExchangeRateTool(new ExchangeRateLookup(provider), mapper),
        new WikipediaTools(new WikipediaLookup(wikipedia), mapper, PROPERTIES),
        new WeatherTool(new WeatherLookup(weather, FIXED_CLOCK), mapper),
        new FinalAnswerTool(mapper));
  }
}
