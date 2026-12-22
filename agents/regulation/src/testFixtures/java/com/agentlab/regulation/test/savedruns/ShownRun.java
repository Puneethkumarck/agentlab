package com.agentlab.regulation.test.savedruns;

import static java.util.stream.Collectors.joining;

import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.CitedClaim;
import com.agentlab.regulation.infrastructure.engine.SavedStep;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;

record ShownRun(ListedRun run, String begun, List<SavedStep> steps, boolean isReadable) {

  private static final String START = "__START__";
  private static final String ASK = "ask";

  ShownRun {
    steps = List.copyOf(steps);
  }

  String asMarkdown() {
    var blocks = new ArrayList<String>();
    blocks.add("# Saved run " + run.id());
    blocks.add(about());
    if (!isReadable) {
      blocks.add("The steps cannot be read: another version of the agent saved them.");
    }
    for (var number = 0; number < steps.size(); number++) {
      blocks.addAll(blocksOf(number, steps.get(number)));
    }
    if (run.outcome() != null) {
      blocks.addAll(answer(run.outcome()));
    }
    return String.join("\n\n", blocks) + "\n";
  }

  private String about() {
    var lines = new ArrayList<String>();
    lines.add("- Question: " + run.questionText());
    lines.add("- Acts: " + run.actKeys());
    lines.add("- Began: " + begun);
    lines.add("- Outcome: " + outcome());
    if (!steps.isEmpty()) {
      var last = steps.getLast();
      lines.add(
          "- Used: %d model calls, %d tokens".formatted(last.modelCalls(), last.tokensSoFar()));
    }
    return String.join("\n", lines);
  }

  private String outcome() {
    return run.outcome() == null && !run.isGoing()
        ? run.state() + ", the same ID and question go on from here"
        : run.state();
  }

  private static List<String> blocksOf(int number, SavedStep step) {
    if (step.node().equals(START)) {
      return List.of("## Start", "The agent wrote its instructions and the question.");
    }
    var blocks = new ArrayList<String>();
    blocks.add("## Step %d: %s".formatted(number, title(step)));
    if (step.isLate()) {
      blocks.add("The time was up before this reply came. It is kept for when the run goes on.");
    }
    if (step.added().isEmpty()) {
      blocks.add("Nothing came back.");
    }
    step.added().stream().flatMap(ShownRun::blocksOf).forEach(blocks::add);
    return List.copyOf(blocks);
  }

  private static String title(SavedStep step) {
    if (!step.node().equals(ASK)) {
      return "look up";
    }
    return step.isLate()
        ? "ask the model (%d tokens, counted once the run goes on)".formatted(step.tokens())
        : "ask the model (%d tokens)".formatted(step.tokens());
  }

  private static Stream<String> blocksOf(Message message) {
    return switch (message) {
      case AssistantMessage reply ->
          Stream.concat(
              Stream.ofNullable(reply.getText())
                  .filter(text -> !text.isBlank())
                  .map(text -> "It wrote:\n\n" + text),
              reply.getToolCalls().stream()
                  .map(call ->
                      "It asked for `%s` with %s".formatted(call.name(), call.arguments())));
      case ToolResponseMessage results ->
          results.getResponses().stream()
              .map(
                  result -> "`%s` returned:\n\n%s".formatted(result.name(), result.responseData()));
      default -> Stream.of("The agent told it:\n\n" + message.getText());
    };
  }

  private static List<String> answer(AnswerRun outcome) {
    return switch (outcome) {
      case AnswerRun.Answered answered ->
          List.of(
              "## Answer", answered.claims().stream().map(ShownRun::claim).collect(joining("\n")));
      case AnswerRun.NotFound notFound ->
          List.of(
              "## Answer",
              "Not found: "
                  + notFound.missingPart()
                  + (notFound.outsideAct() == null
                      ? ""
                      : "\n\nThe law that would have it: " + notFound.outsideAct()));
      case AnswerRun.Stopped _ -> List.of("## Answer", "None: the run ended without one.");
    };
  }

  private static String claim(CitedClaim claim) {
    return "- %s [%s]"
        .formatted(
            claim.text(),
            claim.citations().stream()
                .map(citation -> citation.address().toString())
                .collect(joining(", ")));
  }
}
