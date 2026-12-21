package com.agentlab.newsdesk.test.eval;

import com.agentlab.newsdesk.domain.digest.DigestEngine;
import com.agentlab.newsdesk.domain.digest.EditorVerdict;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.platform.eval.AnswerGraders;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.platform.eval.EvalRunner;
import com.agentlab.platform.eval.FallbackRerun;
import com.agentlab.platform.eval.Grader;
import com.agentlab.platform.eval.Judge;
import com.agentlab.platform.eval.test.support.CircuitPrimaryModel;
import com.agentlab.platform.eval.test.support.JudgeFactory;
import com.agentlab.platform.eval.test.support.JudgementFiles;
import com.agentlab.platform.eval.test.support.RecordingChatModel;
import com.agentlab.platform.model.AgentModelProperties;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import lombok.RequiredArgsConstructor;

import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public final class DigestEval {

  public static final String JUDGE_PROMPT = "digest-groundedness-judge";

  private static final Duration LONGEST_WAIT = Duration.ofMinutes(2);

  private final DigestEngine engine;
  private final RecordingChatModel recorder;
  private final CircuitBreaker primary;
  private final AgentModelProperties model;

  public EvalReport run(
      EvalDataset dataset, Map<String, LabelledDay> days, Variant variant, Path transcripts) {
    var dir = transcripts.resolve(variant.id());
    var verdicts = new HashMap<String, EditorVerdict>();
    var target = new DigestEvalTarget(engine, recorder, days, verdicts, variant, dir);
    var judge =
        JudgeFactory.groundedness(JUDGE_PROMPT, dataset.judge(), model, recorder.delegate());
    var judgeModel = judge.map(Judge::model).orElse("");
    JudgementFiles.clear(dir);
    return new EvalRunner(
            graders(days, verdicts),
            judge.orElse(null),
            new FallbackRerun(model.fallbackId(), new CircuitPrimaryModel(primary), LONGEST_WAIT))
        .run(
            dataset,
            target,
            model.pinnedId(),
            variant.id(),
            result -> JudgementFiles.write(dir, judgeModel, result));
  }

  private static List<Grader> graders(
      Map<String, LabelledDay> days, Map<String, EditorVerdict> verdicts) {
    return List.of(
        AnswerGraders.OUTCOME,
        AnswerGraders.KNOWN_BAD,
        AnswerGraders.FORBIDDEN_CITATIONS,
        new SelectionGrader(days),
        new CategoryGrader(days),
        new EditorGrader(verdicts));
  }
}
