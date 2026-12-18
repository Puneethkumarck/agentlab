package com.agentlab.platform.eval.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.Judge;
import com.agentlab.platform.eval.JudgeInput;
import com.agentlab.platform.eval.JudgeVerdict;
import com.agentlab.platform.eval.JudgeVerdict.Result;
import com.agentlab.platform.eval.SourceEvidence;

import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class JudgeFixtures {

  public static final String PROMPT_VERSION = "v1";
  public static final String JUDGE_MODEL = "judge-model";
  public static final String AGENT_MODEL = "agent-model";

  public static SourceEvidence evidence(int index) {
    return new SourceEvidence(index, "{\"source\":" + index + "}", "result " + index);
  }

  public static JudgeVerdict verdict(Result result, String cost) {
    return new JudgeVerdict(result, "reason", PROMPT_VERSION, new BigDecimal(cost));
  }

  public static RecordingJudge judging(Result result, String cost) {
    return new RecordingJudge(verdict(result, cost), null);
  }

  public static RecordingJudge throwingOnce(String message, Result otherwise) {
    return new RecordingJudge(verdict(otherwise, "0"), new IllegalStateException(message));
  }

  public static final class RecordingJudge implements Judge {

    private final JudgeVerdict verdict;
    private @Nullable RuntimeException failure;
    private final List<JudgeInput> inputs = new ArrayList<>();

    private RecordingJudge(JudgeVerdict verdict, @Nullable RuntimeException failure) {
      this.verdict = verdict;
      this.failure = failure;
    }

    public List<JudgeInput> inputs() {
      return List.copyOf(inputs);
    }

    @Override
    public String model() {
      return JUDGE_MODEL;
    }

    @Override
    public String promptVersion() {
      return PROMPT_VERSION;
    }

    @Override
    public JudgeVerdict judge(JudgeInput input) {
      inputs.add(input);
      if (failure != null) {
        var thrown = failure;
        failure = null;
        throw thrown;
      }
      return verdict;
    }
  }
}
