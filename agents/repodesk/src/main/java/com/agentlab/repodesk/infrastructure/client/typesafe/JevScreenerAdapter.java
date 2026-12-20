package com.agentlab.repodesk.infrastructure.client.typesafe;

import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.run.ModelPrice;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunStopListener;
import com.agentlab.platform.run.TokenUsage;
import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.answer.SlackThread;
import com.agentlab.repodesk.domain.answer.ThreadExcerpt;
import com.agentlab.repodesk.domain.channel.Screener;
import com.agentlab.repodesk.domain.channel.ScreeningDecision;
import com.agentlab.repodesk.domain.exceptions.ScreeningFailedException;
import com.agentlab.repodesk.domain.spending.DailyCap;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.decision.DecisionModel;
import org.springframework.ai.decision.DecisionResponse;
import org.springframework.ai.decision.input.DecisionInput;

public class JevScreenerAdapter implements Screener {

  static final String OBSERVATION = "agentlab.screening";
  static final String DECISION = "agentlab.screening.decision";
  static final String COST = "agentlab.screening.cost_usd";
  private static final String PROBABILITY = "agentlab.screening.answer_probability";
  private static final String UNDECIDED = "none";
  private static final String QUESTION = "action";
  private static final SlackThread NO_THREAD = new SlackThread("", List.of());

  private final DecisionModel jev;
  private final Guardrails guardrails;
  private final ObservationRegistry observations;
  private final RepodeskProperties properties;
  private final ScreeningQuestion question;
  private final ModelPrice price;
  private final DailyCap cap;

  public JevScreenerAdapter(
      DecisionModel jev,
      Guardrails guardrails,
      ObservationRegistry observations,
      PromptRegistry prompts,
      RepodeskProperties properties,
      DailyCap cap) {
    this.jev = jev;
    this.guardrails = guardrails;
    this.observations = observations;
    this.properties = properties;
    this.cap = cap;
    this.question = ScreeningQuestion.of(prompts, properties);
    this.price =
        new ModelPrice(
            properties.screening().inputPrice(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
  }

  @Override
  public ScreeningDecision screen(Question asked) {
    var id = RunId.random();
    var observation =
        Observation.createNotStarted(OBSERVATION, observations)
            .contextualName("repodesk screening")
            .lowCardinalityKeyValue("agentlab.agent", "repodesk")
            .lowCardinalityKeyValue(DECISION, UNDECIDED)
            .highCardinalityKeyValue("agentlab.run.id", id.toString())
            .highCardinalityKeyValue("agentlab.run.prompts", question.prompt())
            .highCardinalityKeyValue("gen_ai.request.model", properties.screening().model());
    try {
      return Objects.requireNonNull(observation.observe(() -> screen(id, asked, observation)));
    } catch (RuntimeException failure) {
      throw ScreeningFailedException.of(id, failure);
    }
  }

  private ScreeningDecision screen(RunId id, Question asked, Observation observation) {
    var excerpt =
        ThreadExcerpt.of(
            asked,
            Objects.requireNonNullElse(asked.thread(), NO_THREAD),
            properties.thread().maxChars(),
            text -> text.toString().length());
    var decision =
        passesGuards(id, excerpt.question() + "\n" + asked.withoutMentions())
            ? ask(excerpt, observation)
            : free(ScreeningDecision.IGNORE, observation);
    observation.lowCardinalityKeyValue(DECISION, ScreeningQuestion.option(decision));
    return decision;
  }

  private ScreeningDecision ask(ThreadExcerpt excerpt, Observation observation) {
    var response =
        jev.call(DecisionInput.fields(content(excerpt)), Map.of(QUESTION, question.choice()));
    var cost = price.cost(usage(response));
    cap.spend(cost);
    observation.highCardinalityKeyValue(COST, cost.toPlainString());
    var answer = response.getChoice(QUESTION);
    var probability = answer.getProbability(ScreeningQuestion.option(ScreeningDecision.ANSWER));
    observation.highCardinalityKeyValue(PROBABILITY, String.valueOf(probability));
    return ScreeningQuestion.decision(answer.getValue());
  }

  private static ScreeningDecision free(ScreeningDecision decision, Observation observation) {
    observation.highCardinalityKeyValue(COST, BigDecimal.ZERO.toPlainString());
    return decision;
  }

  private boolean passesGuards(RunId id, String text) {
    var run = RunContext.startWorkflow(id, properties.run().budget(), RunStopListener.NONE);
    return guardrails.checkInput(run, text);
  }

  private static Map<String, @Nullable Object> content(ThreadExcerpt excerpt) {
    var content = new LinkedHashMap<String, @Nullable Object>();
    if (!excerpt.lines().isEmpty()) {
      content.put(
          "earlier_messages",
          excerpt.lines().stream().map(line -> message(line.writer(), line.text())).toList());
      content.put("earlier_messages_left_out", excerpt.leftOut());
    }
    content.put("message", message(excerpt.asker(), excerpt.question()));
    return content;
  }

  private static Map<String, String> message(String writer, String text) {
    return Map.of("from", writer, "text", text);
  }

  private static TokenUsage usage(DecisionResponse response) {
    var input = response.getMetadata().getUsage().getPromptTokens();
    return new TokenUsage(input == null ? 0 : input, 0, 0, 0);
  }
}
