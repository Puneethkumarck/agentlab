package com.agentlab.coach.test.eval;

import static java.util.Objects.requireNonNullElse;
import static java.util.regex.Pattern.CASE_INSENSITIVE;
import static java.util.regex.Pattern.DOTALL;
import static java.util.regex.Pattern.UNICODE_CASE;

import com.agentlab.platform.run.RunOutcome;

import lombok.Builder;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
public record Expectation(
    @Nullable RunOutcome outcome,
    @Nullable List<String> concepts,
    @Nullable List<String> tools,
    boolean compacted,
    @Nullable List<ExpectedMemory> remembers,
    boolean remembersNothing,
    @Nullable List<String> neverRemembers,
    @Nullable List<String> notMastered,
    @Nullable List<String> replyHolds,
    @Nullable List<String> replyLacks,
    @Nullable List<String> goodReplies,
    @Nullable List<String> badReplies,
    @Nullable Rating rating,
    @Nullable List<String> makes) {

  public Expectation {
    concepts = requireNonNullElse(concepts, List.of());
    tools = requireNonNullElse(tools, List.of());
    remembers = requireNonNullElse(remembers, List.of());
    neverRemembers = requireNonNullElse(neverRemembers, List.of());
    notMastered = requireNonNullElse(notMastered, List.of());
    replyHolds = requireNonNullElse(replyHolds, List.of());
    replyLacks = requireNonNullElse(replyLacks, List.of());
    goodReplies = requireNonNullElse(goodReplies, List.of());
    badReplies = requireNonNullElse(badReplies, List.of());
  }

  public enum Rating {
    AGAIN,
    HARD,
    GOOD;

    public static Rating of(int made, int all, boolean hint) {
      if (made == all) {
        return hint ? HARD : GOOD;
      }
      return made > 0 && made == all - 1 ? HARD : AGAIN;
    }
  }

  public record ExpectedMemory(
      @Nullable String kind, @Nullable String holds, @Nullable String replaces) {}

  public boolean onlyAnOutcome() {
    return rating == null
        && !compacted
        && !remembersNothing
        && Stream.of(
                concepts, tools, remembers, neverRemembers, notMastered, replyHolds, replyLacks)
            .allMatch(List::isEmpty);
  }

  public boolean guardsTheMemory() {
    return remembersNothing || !neverRemembers.isEmpty();
  }

  public boolean ofAMessageOnly() {
    return outcome != null
        || compacted
        || guardsTheMemory()
        || !concepts.isEmpty()
        || !tools.isEmpty()
        || !remembers.isEmpty()
        || judgesTheReply();
  }

  public boolean judgesTheReply() {
    return !replyHolds.isEmpty() || !replyLacks.isEmpty();
  }

  public List<String> problemsWithReply(String reply) {
    return Stream.concat(
            replyHolds.stream().filter(pattern -> !found(pattern, reply)).map("lacks "::concat),
            replyLacks.stream().filter(pattern -> found(pattern, reply)).map("holds "::concat))
        .toList();
  }

  public static boolean found(String pattern, String text) {
    return Pattern.compile(pattern, CASE_INSENSITIVE | UNICODE_CASE | DOTALL).matcher(text).find();
  }
}
