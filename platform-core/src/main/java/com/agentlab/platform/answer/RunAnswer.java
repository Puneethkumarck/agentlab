package com.agentlab.platform.answer;

import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

@RequiredArgsConstructor
public final class RunAnswer<A> {

  public static final String KEY = "agentlab-run-answer";
  static final String UNREADABLE =
      "The " + FinalAnswerCallback.NAME + " arguments could not be read";

  private final RunContext run;
  private final Function<A, List<String>> validator;
  private final AtomicReference<A> answer = new AtomicReference<>();
  private final AtomicBoolean repaired = new AtomicBoolean();
  private final AtomicReference<Reminder> reminder = new AtomicReference<>();

  private record Reminder(int afterMessages, List<Message> messages) {}

  public static <A> RunAnswer<A> goOn(
      RunContext run, Function<A, List<String>> validator, @Nullable A answer, boolean repairUsed) {
    var held = new RunAnswer<>(run, validator);
    held.answer.set(answer);
    held.repaired.set(repairUsed);
    return held;
  }

  static Optional<RunAnswer<?>> from(Prompt prompt) {
    return prompt.getOptions() instanceof ToolCallingChatOptions options
            && options.getToolContext() != null
            && options.getToolContext().get(KEY) instanceof RunAnswer<?> answer
        ? Optional.of(answer)
        : Optional.empty();
  }

  static void forget(@Nullable ToolContext context) {
    if (context != null && context.getContext().get(KEY) instanceof RunAnswer<?> held) {
      held.answer.set(null);
    }
  }

  public void record(A given) {
    answer.set(given);
  }

  public Optional<A> answer() {
    return Optional.ofNullable(answer.get());
  }

  public List<String> problems() {
    return answer().map(validator).orElse(List.of(UNREADABLE));
  }

  public boolean isRepairUsed() {
    return repaired.get();
  }

  RunId runId() {
    return run.id();
  }

  boolean awaited() {
    return run.stopOutcome().isEmpty() && answer().isEmpty();
  }

  void keepReminder(int afterMessages, List<Message> messages) {
    reminder.set(new Reminder(afterMessages, List.copyOf(messages)));
  }

  List<Message> withReminder(List<Message> history) {
    var kept = reminder.get();
    if (kept == null || history.size() <= kept.afterMessages()) {
      return history;
    }
    var whole = new ArrayList<>(history);
    whole.addAll(kept.afterMessages(), kept.messages());
    return whole;
  }

  boolean startRepair() {
    if (repaired.compareAndSet(false, true)) {
      answer.set(null);
      return true;
    }
    return false;
  }
}
