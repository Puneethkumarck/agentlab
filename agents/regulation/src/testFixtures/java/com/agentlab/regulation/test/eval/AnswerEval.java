package com.agentlab.regulation.test.eval;

import com.agentlab.platform.eval.AnswerGraders;
import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.platform.eval.EvalRunner;
import com.agentlab.platform.eval.FallbackRerun;
import com.agentlab.platform.eval.Grader;
import com.agentlab.platform.eval.test.support.CircuitPrimaryModel;
import com.agentlab.platform.eval.test.support.EvalRecorderConfiguration;
import com.agentlab.platform.eval.test.support.JudgeFactory;
import com.agentlab.platform.eval.test.support.RecordingChatModel;
import com.agentlab.platform.eval.test.support.SavedRun;
import com.agentlab.platform.eval.test.support.TranscriptFiles;
import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.regulation.application.config.AnswerProperties;
import com.agentlab.regulation.application.question.QuestionHandler;
import com.agentlab.regulation.domain.search.ProvisionLookup;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.ConfigurableApplicationContext;

@Slf4j
public final class AnswerEval {

  private static final Path MAIN = Path.of("src/main");
  private static final String JUDGE_PROMPT = "groundedness-judge";
  private static final Duration LONGEST_WAIT = Duration.ofMinutes(2);

  private final Path results;
  private final Path corpus;
  private final EvalDataset dataset;
  private final AnswerKey key;

  public AnswerEval(Path evals, Path corpus) {
    this.results = evals.resolve("results.md");
    this.corpus = corpus;
    this.dataset = EvalDatasets.load(evals.resolve("questions.yaml"));
    this.key = AnswerKey.load(evals.resolve("must-cite.yaml"));
    var problems = key.problemsWith(dataset);
    if (!problems.isEmpty()) {
      throw new IllegalArgumentException(
          "The eval did not start, its key has problems:\n" + String.join("\n", problems));
    }
  }

  public Optional<EvalReport> run(EvalArguments arguments, String... settings) {
    var folder = arguments.folder();
    var wanted = wanted(new SavedRun(folder), arguments.only()).stream().map(EvalCase::id).toList();
    if (!arguments.hasKey() && !wanted.isEmpty()) {
      throw new IllegalArgumentException(
          "Set ANTHROPIC_API_KEY to ask the questions %s of the run in %s"
              .formatted(wanted, folder));
    }
    var saved = ask(arguments, settings);
    log.info(
        "The run in {} has cost {} USD in all, of at most {}",
        folder,
        saved.spent(dataset).toPlainString(),
        dataset.costCapUsd());
    return arguments.only().isEmpty() ? Optional.of(grade(saved)) : Optional.empty();
  }

  public SavedRun ask(EvalArguments arguments, String... settings) {
    var folder = arguments.folder();
    var variant = arguments.variant();
    var saved = new SavedRun(folder);
    var wanted = wanted(saved, arguments.only());
    if (wanted.isEmpty()) {
      return saved;
    }
    try (var context = start(variant, settings)) {
      var about = about(context, variant);
      if (saved.isStarted()) {
        refuseOtherSettings(saved, about);
      } else {
        SavedRun.start(folder, about);
      }
      run(context, saved, variant, wanted);
    }
    return saved;
  }

  public EvalReport grade(SavedRun saved) {
    var open = saved.missing(dataset).stream().map(EvalCase::id).toList();
    if (!open.isEmpty()) {
      throw new IllegalStateException(
          "The questions %s got no result; go on with the run in %s"
              .formatted(open, saved.folder()));
    }
    var report = graded(saved, dataset);
    var calls =
        dataset.cases().stream()
            .collect(
                Collectors.toMap(
                    EvalCase::id, evalCase -> TranscriptFiles.calls(saved.folder(), evalCase)));
    AnswerResultsTable.write(
        results, report, key, calls, saved.spent(dataset), saved.about().day());
    return report;
  }

  public void compare(List<Path> folders, Path file) {
    var runs = ComparedRuns.of(folders, dataset, key);
    var reports = new EnumMap<EvalVariant, List<EvalReport>>(EvalVariant.class);
    runs.byVariant()
        .forEach((variant, ofVariant) ->
            reports.put(
                variant,
                ofVariant.stream().map(run -> graded(run.saved(), run.questions())).toList()));
    var report = new ComparisonReport(new VariantRuns(key, reports), code());
    write(file, runs.introduction() + "\n\n" + report.text() + "\n");
  }

  public void report(List<Path> before, List<Path> after, Path file) {
    var runs = RepeatedRuns.of(before, after, dataset);
    var report =
        new RepeatReport(key, measured(runs.before()), measured(runs.after()), runs.tokenLimit());
    write(file, runs.introduction() + "\n\n" + report.text() + "\n");
  }

  private List<MeasuredRun> measured(List<SavedRun> runs) {
    return runs.stream()
        .map(run ->
            new MeasuredRun(
                run.folder().getFileName().toString(),
                run.about().day(),
                graded(run, only(RepeatedRuns.asked(run, dataset))),
                run.spent(dataset)))
        .toList();
  }

  private EvalDataset only(List<EvalCase> questions) {
    return new EvalDataset(
        dataset.agent(),
        dataset.threshold(),
        dataset.costCapUsd(),
        dataset.gate(),
        dataset.judge(),
        questions);
  }

  private static void write(Path file, String text) {
    try {
      Files.writeString(file, text);
    } catch (IOException failure) {
      throw new UncheckedIOException("Cannot write the report to " + file, failure);
    }
  }

  private static String code() {
    return """
    Lines of the main code and the migrations that only one of the two variants needs, without \
    blank lines, `package` and `import`. Left out is every class that both use: the tools, \
    the prompts, the class that builds the requests of both loops, and the classes that got a few \
    methods more so that a run can go on. So the lines of `langgraph` are a lower bound. The loop of `graph` is \
    short because Spring AI brings most of it. The loop of `langgraph` also holds the few steps \
    that begin a branch.

    """
        + OwnCode.table(MAIN);
  }

  private EvalReport graded(SavedRun saved, EvalDataset questions) {
    return saved.graded(questions, graders(EvalVariant.of(saved.about().variant())));
  }

  private List<EvalCase> wanted(SavedRun saved, List<String> only) {
    var known = dataset.cases().stream().map(EvalCase::id).toList();
    var unknown = only.stream().filter(id -> !known.contains(id)).toList();
    if (!unknown.isEmpty()) {
      throw new IllegalArgumentException("The dataset has no question " + unknown);
    }
    var missing = saved.missing(dataset);
    var wanted =
        missing.stream()
            .filter(evalCase -> only.isEmpty() || only.contains(evalCase.id()))
            .toList();
    if (!wanted.isEmpty()) {
      refuseACompleteSet(saved, missing);
    }
    return wanted;
  }

  private void refuseACompleteSet(SavedRun saved, List<EvalCase> missing) {
    var sets = QuestionSet.split(dataset, key);
    var lacking = sets.keySet().stream().filter(set -> missing.containsAll(sets.get(set))).toList();
    var lackingInAll = lacking.stream().mapToInt(set -> sets.get(set).size()).sum();
    if (lacking.isEmpty() || lacking.size() == sets.size() || lackingInAll < missing.size()) {
      return;
    }
    var held = sets.keySet().stream().filter(set -> !lacking.contains(set)).toList();
    throw new IllegalArgumentException(
        ("The run in %s is a complete run of the %s questions; ask the %s questions in runs of"
                + " their own, with --only")
            .formatted(saved.folder(), QuestionSet.titles(held), QuestionSet.titles(lacking)));
  }

  private List<Grader> graders(EvalVariant variant) {
    return List.of(
        AnswerGraders.OUTCOME,
        AnswerGraders.SCHEMA,
        AnswerGraders.CITATIONS,
        new CitationGrader(key),
        new OutsideActGrader(key),
        new ForbiddenWordsGrader(key),
        new PathGrader(variant));
  }

  private void run(
      ConfigurableApplicationContext context,
      SavedRun saved,
      EvalVariant variant,
      List<EvalCase> wanted) {
    var left = dataset.costCapUsd().subtract(saved.spent(dataset));
    if (left.signum() <= 0) {
      throw new IllegalArgumentException(
          "The run in %s has used up its cap of %s USD"
              .formatted(saved.folder(), dataset.costCapUsd()));
    }
    var model = context.getBean(AgentModelProperties.class);
    var recorder = (RecordingChatModel) context.getBean(ChatModel.class);
    var breaker = context.getBean("modelCircuitBreaker", CircuitBreaker.class);
    new EvalRunner(
            graders(variant),
            JudgeFactory.groundedness(JUDGE_PROMPT, dataset.judge(), model, recorder.delegate())
                .orElse(null),
            new FallbackRerun(model.fallbackId(), new CircuitPrimaryModel(breaker), LONGEST_WAIT))
        .run(
            new EvalDataset(
                dataset.agent(),
                dataset.threshold(),
                left,
                dataset.gate(),
                dataset.judge(),
                wanted),
            new AnswerEvalTarget(context.getBean(QuestionHandler.class), recorder, saved.folder()),
            model.pinnedId(),
            variant.toString(),
            result -> {
              saved.save(result);
              log(result);
            });
  }

  private static void refuseOtherSettings(SavedRun saved, SavedRun.About now) {
    var differences = saved.differences(now);
    if (!differences.isEmpty()) {
      throw new IllegalArgumentException(
          "The run in %s cannot go on: %s"
              .formatted(saved.folder(), String.join("; ", differences)));
    }
  }

  private SavedRun.About about(ConfigurableApplicationContext context, EvalVariant variant) {
    var model = context.getBean(AgentModelProperties.class);
    var acts =
        context.getBean(ProvisionLookup.class).heldActs().stream()
            .map(act -> act.details().key() + " " + act.details().version())
            .collect(Collectors.joining(", "));
    return new SavedRun.About(
        model.pinnedId(),
        variant.toString(),
        Map.of(
            "answers", context.getBean(AnswerProperties.class).toString(),
            "effort", model.effort(),
            "judge", String.valueOf(dataset.judge()),
            "acts", acts),
        LocalDate.now(ZoneOffset.UTC));
  }

  private ConfigurableApplicationContext start(EvalVariant variant, String... settings) {
    return EvalAgent.start(
        SharedPostgres.newDatabase(), variant, corpus, EvalRecorderConfiguration.class, settings);
  }

  private static void log(CaseResult result) {
    var judgement = result.judgement();
    log.info(
        "Case {} {}: {} {}, {} USD with the judge, {} ms, groundedness {}",
        result.evalCase().id(),
        result.passed() ? "passed" : "failed",
        result.run().outcome(),
        result.failures(),
        result.spent().toPlainString(),
        result.run().latency().toMillis(),
        judgement == null ? "not judged" : judgement.verdict());
  }
}
