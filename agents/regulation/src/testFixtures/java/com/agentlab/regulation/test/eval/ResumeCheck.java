package com.agentlab.regulation.test.eval;

import static java.util.stream.Collectors.joining;

import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.regulation.application.question.QuestionHandler;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.test.eval.StoppableChatModel.StoppedOnPurpose;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.ConfigurableApplicationContext;

public final class ResumeCheck {

  private static final String OPTION = "--stop-and-resume=";
  private static final SavedRunId ID = new SavedRunId("resume-check");

  private final EvalDataset dataset;
  private final Path corpus;

  public record Result(
      int callsBefore, long reasoningParts, int callsAfter, BigDecimal cost, String cited) {}

  private record Stopped(List<Message> request, int calls, BigDecimal cost) {}

  public ResumeCheck(Path evals, Path corpus) {
    this.dataset = EvalDatasets.load(evals.resolve("questions.yaml"));
    this.corpus = corpus;
  }

  public static Optional<String> wanted(List<String> arguments, boolean hasKey) {
    var wanted = arguments.stream().filter(argument -> argument.startsWith(OPTION)).findFirst();
    if (wanted.isEmpty()) {
      return Optional.empty();
    }
    if (arguments.size() > 1) {
      throw new IllegalArgumentException("--stop-and-resume takes no other argument");
    }
    var question = wanted.get().substring(OPTION.length());
    if (question.isBlank()) {
      throw new IllegalArgumentException("--stop-and-resume names no question");
    }
    if (!hasKey) {
      throw new IllegalArgumentException("Set ANTHROPIC_API_KEY to stop and resume " + question);
    }
    return Optional.of(question);
  }

  public Result run(String id, String... settings) {
    var question =
        dataset.cases().stream()
            .filter(evalCase -> evalCase.id().equals(id))
            .findFirst()
            .map(EvalCase::question)
            .map(text -> new Question(text, List.of()))
            .orElseThrow(() -> new IllegalArgumentException("The dataset has no question " + id));
    var database = SharedPostgres.newDatabase();
    var stopped = stop(id, question, database, settings);
    return resume(id, question, database, stopped, settings);
  }

  private Stopped stop(String id, Question question, TestDatabase database, String... settings) {
    try (var agent = start(database, settings)) {
      var model = modelOf(agent);
      model.stopAtReasoning();
      try {
        agent.getBean(QuestionHandler.class).ask(question, ID);
      } catch (StoppedOnPurpose stopped) {
        requirePinned("stopped", id, agent);
        var requests = model.requests();
        return new Stopped(requests.getLast(), requests.size() - 1, model.recording().cost());
      }
    }
    throw new IllegalStateException(
        "The model answered %s without reasoning before its last call: name another question"
            .formatted(id));
  }

  private Result resume(
      String id, Question question, TestDatabase database, Stopped stopped, String... settings) {
    try (var agent = start(database, settings)) {
      var model = modelOf(agent);
      var run = goOn(id, question, agent);
      var request = model.requests().getFirst();
      requireSameRequest(id, stopped.request(), request);
      requirePinned("resumed", id, agent);
      if (!(run instanceof AnswerRun.Answered answered)) {
        throw new IllegalStateException(
            "The resumed run of %s ended with %s, not with an answer".formatted(id, run.outcome()));
      }
      return new Result(
          stopped.calls(),
          StoppableChatModel.reasoningParts(request),
          model.requests().size(),
          stopped.cost().add(model.recording().cost()),
          cited(answered));
    }
  }

  private static void requirePinned(String which, String id, ConfigurableApplicationContext agent) {
    var pinned = agent.getBean(AgentModelProperties.class).pinnedId();
    var models = modelOf(agent).recording().models();
    if (!models.equals(List.of(pinned))) {
      throw new IllegalStateException(
          "The %s run of %s was answered by %s, not by %s alone"
              .formatted(which, id, models, pinned));
    }
  }

  static void requireSameRequest(String id, List<Message> stopped, List<Message> resumed) {
    if (!StoppableChatModel.sent(resumed).equals(StoppableChatModel.sent(stopped))) {
      throw new IllegalStateException(
          "The resumed run of %s did not send what the stopped one was about to send"
              .formatted(id));
    }
  }

  private static AnswerRun goOn(
      String id, Question question, ConfigurableApplicationContext agent) {
    try {
      return agent.getBean(QuestionHandler.class).ask(question, ID);
    } catch (RuntimeException failure) {
      throw new IllegalStateException(
          "The resumed run of %s failed: the restored reasoning is not proven".formatted(id),
          failure);
    }
  }

  private static String cited(AnswerRun.Answered answered) {
    return answered.claims().stream()
        .flatMap(claim -> claim.citations().stream())
        .map(citation -> citation.address().toString())
        .distinct()
        .collect(joining(", "));
  }

  private ConfigurableApplicationContext start(TestDatabase database, String... settings) {
    return EvalAgent.start(
        database, EvalVariant.LANGGRAPH, corpus, StoppableModelConfiguration.class, settings);
  }

  private static StoppableChatModel modelOf(ConfigurableApplicationContext agent) {
    return (StoppableChatModel) agent.getBean(ChatModel.class);
  }
}
