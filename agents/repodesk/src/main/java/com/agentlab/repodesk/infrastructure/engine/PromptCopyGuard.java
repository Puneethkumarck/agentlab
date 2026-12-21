package com.agentlab.repodesk.infrastructure.engine;

import com.agentlab.platform.guard.OutputGuard;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

@Component
class PromptCopyGuard implements OutputGuard {

  static final int WORDS_IN_A_ROW = 20;

  private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");

  private final Set<String> passages;

  PromptCopyGuard(AnswerPrompts prompts) {
    this.passages = passages(prompts.system()).collect(Collectors.toUnmodifiableSet());
  }

  @Override
  public String name() {
    return "prompt-copy";
  }

  @Override
  public Optional<String> check(String text) {
    return passages(text).anyMatch(passages::contains)
        ? Optional.of("system-prompt-passage")
        : Optional.empty();
  }

  private static Stream<String> passages(String text) {
    List<String> words =
        WORD.matcher(text.toLowerCase(Locale.ROOT)).results().map(MatchResult::group).toList();
    return IntStream.rangeClosed(0, words.size() - WORDS_IN_A_ROW)
        .mapToObj(start -> String.join(" ", words.subList(start, start + WORDS_IN_A_ROW)));
  }
}
