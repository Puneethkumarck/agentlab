package com.agentlab.repodesk.test.eval;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalTarget;
import com.agentlab.platform.run.ModelPrice;
import com.agentlab.platform.run.TokenUsage;
import com.agentlab.platform.slack.test.StandInSlack;
import com.agentlab.repodesk.application.config.RepodeskProperties.Screening;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.answer.SlackThread;
import com.agentlab.repodesk.domain.answer.ThreadMessage;
import com.agentlab.repodesk.domain.answer.Writer;
import com.agentlab.repodesk.domain.channel.Screener;
import com.agentlab.repodesk.domain.exceptions.ScreeningFailedException;
import com.agentlab.repodesk.test.eval.EarlierMessages.Line;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.decision.DecisionResponse;

@Slf4j
@RequiredArgsConstructor
final class ScreeningEvalTarget implements EvalTarget {

  static final String UNDECIDED = "UNDECIDED";

  private static final String WRITER = "U123ABC456";
  private static final String AGENT = "agent";
  private static final String ASKER = "asker";

  private final Screener screener;
  private final RecordingDecisionModel recorder;
  private final EarlierMessages threads;
  private final Screening settings;

  @Override
  public CaseRun run(EvalCase evalCase) {
    recorder.reset();
    var message = Question.of(evalCase.question(), WRITER);
    var earlier = threads.before(evalCase.id()).stream().map(ScreeningEvalTarget::message).toList();
    var asked =
        earlier.isEmpty()
            ? message
            : message.inThread(new SlackThread(StandInSlack.AGENT_USER, earlier));
    return recorded(decision(evalCase, asked), recorder.last());
  }

  private String decision(EvalCase evalCase, Question asked) {
    try {
      return screener.screen(asked).name();
    } catch (ScreeningFailedException failure) {
      log.warn("Screening case {} got no decision", evalCase.id(), failure);
      return UNDECIDED;
    }
  }

  private CaseRun recorded(String decision, @Nullable DecisionResponse response) {
    var usage = new TokenUsage(tokens(response), 0, 0, 0);
    var price =
        new ModelPrice(settings.inputPrice(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    return new CaseRun(
        decision,
        response == null || UNDECIDED.equals(decision) ? null : probabilities(response).toJson(),
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        response == null ? List.of() : List.of(settings.model()),
        usage,
        price.cost(usage),
        Duration.ZERO);
  }

  private static Probabilities probabilities(DecisionResponse response) {
    return new Probabilities(
        response.getChoice(response.getAnswers().keySet().iterator().next()).getProbabilities());
  }

  private static int tokens(@Nullable DecisionResponse response) {
    return response == null
        ? 0
        : Objects.requireNonNullElse(response.getMetadata().getUsage().getPromptTokens(), 0);
  }

  private static ThreadMessage message(Line line) {
    return new ThreadMessage(writer(line.from()), line.text());
  }

  private static Writer writer(String from) {
    return switch (from) {
      case AGENT -> Writer.AGENT;
      case ASKER -> Writer.person(WRITER);
      default -> Writer.person("U-" + from);
    };
  }
}
