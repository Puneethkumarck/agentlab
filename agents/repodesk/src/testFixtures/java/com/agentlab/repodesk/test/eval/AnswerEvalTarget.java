package com.agentlab.repodesk.test.eval;

import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.PARENT;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalTarget;
import com.agentlab.platform.eval.SourceEvidence;
import com.agentlab.platform.eval.test.support.RecordingChatModel;
import com.agentlab.platform.eval.test.support.TranscriptFiles;
import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.slack.test.SlackAction;
import com.agentlab.platform.slack.test.StandInSlack;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.channel.Delivery;
import com.agentlab.repodesk.domain.channel.DeliveryKind;
import com.agentlab.repodesk.domain.channel.DeliveryStatus;
import com.agentlab.repodesk.domain.channel.MentionHandler;
import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.test.eval.KeyedAnswer.Author;
import com.agentlab.repodesk.test.eval.KeyedAnswer.Earlier;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@Slf4j
@RequiredArgsConstructor
public final class AnswerEvalTarget implements EvalTarget {

  public static final String ERROR = "ERROR";

  private static final String ASKER = "U123ABC456";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final MentionHandler mentions;
  private final RecordingChatModel recorder;
  private final StandInSlack slack;
  private final AnswerKey key;
  private final Path transcripts;

  @Override
  public CaseRun run(EvalCase evalCase) {
    recorder.reset();
    slack.reset();
    var thread = key.of(evalCase).thread();
    if (!thread.isEmpty()) {
      slack.putThread(
          PARENT,
          IntStream.range(0, thread.size())
              .mapToObj(index -> message(index, thread.get(index)))
              .toList());
    }
    var run = ask(evalCase, !thread.isEmpty());
    TranscriptFiles.write(transcripts, evalCase, run, recorder.recording().exchanges());
    return run;
  }

  private CaseRun ask(EvalCase evalCase, boolean inThread) {
    var message = new MessageRef(CHANNEL, MESSAGE, inThread ? PARENT : null);
    var thread = inThread ? PARENT : MESSAGE;
    var mention = new Delivery(message, DeliveryKind.MENTION, DeliveryStatus.RECEIVED);
    try {
      var run = mentions.handle(mention, Question.of(evalCase.question(), ASKER)).orElseThrow();
      return run instanceof AnswerRun.Answered(_, var answer)
          ? recorded(
              CaseRun.ANSWERED,
              new AskedAnswer(
                  answer.kind(),
                  answer.plain(),
                  answer.details(),
                  answer.table(),
                  answer.diagram(),
                  answer.sources(),
                  posted(thread)))
          : recorded(run.outcome().name(), AskedAnswer.unanswered(posted(thread)));
    } catch (RuntimeException failure) {
      log.warn("Eval case {} ended in an error", evalCase.id(), failure);
      return recorded(ERROR, AskedAnswer.unanswered(posted(thread)));
    }
  }

  private String posted(String thread) {
    return slack.actions().stream()
        .filter(action -> action.kind() == SlackAction.Kind.REPLIED)
        .filter(action -> thread.equals(action.target()))
        .map(SlackAction::value)
        .collect(Collectors.joining("\n--- another reply ---\n"));
  }

  private CaseRun recorded(String outcome, AskedAnswer answer) {
    var recording = recorder.recording();
    return new CaseRun(
        outcome,
        answer.toJson(),
        IntStream.range(0, answer.sources().size()).boxed().toList(),
        evidence(answer.sources(), recording.toolResults()),
        recording.toolCalls(),
        recording.toolResults(),
        recording.models(),
        recording.usage(),
        recording.cost(),
        Duration.ZERO);
  }

  private static List<SourceEvidence> evidence(List<Source> sources, List<String> toolResults) {
    var results = toolResults.stream().map(Fence::unwrap).toList();
    return IntStream.range(0, sources.size())
        .mapToObj(index -> {
          var path = sources.get(index).path();
          return new SourceEvidence(
              index,
              path,
              results.stream()
                  .flatMap(AnswerEvalTarget::items)
                  .filter(item ->
                      path.equals(item.path("what").asString(""))
                          || path.equals(item.path("path").asString("")))
                  .filter(item -> item.has("source"))
                  .map(JsonNode::toString)
                  .distinct()
                  .collect(Collectors.joining("\n")));
        })
        .toList();
  }

  private static Stream<JsonNode> items(String toolResult) {
    try {
      var result = JSON.readTree(toolResult);
      return result.has("items") ? result.get("items").valueStream() : Stream.of(result);
    } catch (JacksonException notJson) {
      return Stream.empty();
    }
  }

  private static String message(int index, Earlier earlier) {
    return JSON.writeValueAsString(
        Map.of(
            "type",
            "message",
            "user",
            earlier.from() == Author.AGENT ? StandInSlack.AGENT_USER : ASKER,
            "text",
            earlier.text(),
            "ts",
            index == 0 ? PARENT : "1766141000.%06d".formatted(index + 1),
            "thread_ts",
            PARENT));
  }
}
