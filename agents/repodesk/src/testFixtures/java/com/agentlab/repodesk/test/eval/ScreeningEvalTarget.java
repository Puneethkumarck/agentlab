package com.agentlab.repodesk.test.eval;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalTarget;
import com.agentlab.platform.run.ModelPrice;
import com.agentlab.platform.run.TokenUsage;
import com.agentlab.repodesk.application.config.RepodeskProperties.Screening;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.answer.SlackThread;
import com.agentlab.repodesk.domain.answer.ThreadMessage;
import com.agentlab.repodesk.domain.answer.Writer;
import com.agentlab.repodesk.domain.channel.Screener;
import com.agentlab.repodesk.test.eval.KeyedAnswer.Author;
import com.agentlab.repodesk.test.eval.KeyedAnswer.Earlier;
import com.agentlab.repodesk.test.slack.StandInSlack;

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
  private static final String OTHER_WRITER = "U456DEF789";

  private final Screener screener;
  private final RecordingDecisionModel recorder;
  private final EarlierMessages threads;
  private final Screening settings;

  @Override
  public CaseRun run(EvalCase evalCase) {
    recorder.reset();
    var message = Question.of(evalCase.question(), WRITER);
    var earlier = threads.before(evalCase.id()).stream().map(ScreeningEvalTarget::message).toList();
    try {
      var decision =
          screener.screen(
              earlier.isEmpty()
                  ? message
                  : message.inThread(new SlackThread(StandInSlack.AGENT_USER, earlier)));
      return recorded(decision.name(), recorder.last());
    } catch (RuntimeException failure) {
      log.warn("Screening case {} got no decision", evalCase.id(), failure);
      return recorded(UNDECIDED, recorder.last());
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

  private static ThreadMessage message(Earlier earlier) {
    return new ThreadMessage(
        earlier.from() == Author.AGENT ? Writer.AGENT : Writer.person(OTHER_WRITER),
        earlier.text());
  }
}
