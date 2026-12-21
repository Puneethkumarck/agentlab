package com.agentlab.repodesk.test.eval;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.Grader;
import com.agentlab.repodesk.domain.answer.Sentences;

import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

public final class StyleGrader implements Grader {

  public static final String SENTENCES = "sentences";
  public static final String LONG = "long-sentences";
  public static final String PASSIVE = "passive-sentences";

  private static final Pattern PASSIVE_VOICE =
      Pattern.compile(
          "\\b(?:is|are|was|were|be|been|being|gets?|got)\\s+(?:(?:not|never|also|only|then|still"
              + "|now|already|always)\\s+)?(?:[a-z]{2,}ed|built|written|kept|sent|done|made|set|put"
              + "|given|shown|found|held|read|run|lost|told|taken|chosen|left|cut|stopped)\\b",
          Pattern.CASE_INSENSITIVE);

  @Override
  public Optional<String> failure(EvalCase evalCase, CaseRun run) {
    return Optional.empty();
  }

  @Override
  public Map<String, Double> metrics(EvalCase evalCase, CaseRun run) {
    if (!run.answered()) {
      return Map.of();
    }
    var sentences = Sentences.of(AskedAnswer.of(run).prose());
    return Map.of(
        SENTENCES, (double) sentences.size(),
        LONG,
            (double)
                sentences.stream()
                    .filter(one -> Sentences.words(one) > Sentences.MAX_WORDS)
                    .count(),
        PASSIVE, (double) sentences.stream().filter(StyleGrader::isPassive).count());
  }

  private static boolean isPassive(String sentence) {
    return PASSIVE_VOICE.matcher(sentence).find();
  }
}
