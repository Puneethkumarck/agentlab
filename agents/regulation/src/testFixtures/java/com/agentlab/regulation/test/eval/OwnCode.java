package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.eval.EvalVariant.GRAPH;
import static com.agentlab.regulation.test.eval.EvalVariant.LANGGRAPH;

import com.agentlab.platform.eval.MarkdownTable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

enum OwnCode {
  LOOP_OF_GRAPH(GRAPH, "its loop", "infrastructure/engine/ToolLoop"),
  LOOP_OF_LANGGRAPH(
      LANGGRAPH,
      "its loop",
      "infrastructure/engine/LangGraphLoop",
      "infrastructure/engine/LoopState",
      "infrastructure/engine/WholeAssistantMessageSerializer"),
  SAVED_RUNS(
      LANGGRAPH,
      "saving, resuming, branching and deleting runs",
      "application/config/SavedRunProperties",
      "application/config/SchedulingConfig",
      "application/job/DeleteOldRunsJob",
      "application/question/BranchHandler",
      "application/question/OldRunsHandler",
      "domain/answer/Branch",
      "domain/answer/BranchPoint",
      "domain/answer/GivenSoFar",
      "domain/answer/RunHold",
      "domain/answer/SavedRun",
      "domain/answer/SavedRunId",
      "domain/answer/SavedRunRepository",
      "domain/exceptions/BranchRefusedException",
      "domain/exceptions/RunStillGoingException",
      "domain/exceptions/SavedRunRefusedException",
      "domain/exceptions/SavedRunTakenException",
      "infrastructure/db/run/HeldRunSaver",
      "infrastructure/db/run/OutcomeJson",
      "infrastructure/db/run/SavedRunRepositoryAdapter",
      "infrastructure/db/run/SavedRunTable",
      "infrastructure/engine/ChangedResult",
      "infrastructure/engine/LateReply",
      "infrastructure/engine/LateReplySerializer",
      "infrastructure/engine/ReceivedReply",
      "infrastructure/engine/RunJson",
      "infrastructure/engine/RunProgress",
      "infrastructure/engine/RunVersions",
      "V5__311_save_the_runs_of_langgraph.sql",
      "V6__312_one_run_per_id.sql",
      "V7__313_one_instance_cleans_up.sql",
      "V8__314_keep_the_question_of_a_run.sql",
      "V9__315_name_the_origin_of_a_branch.sql");

  private static final String JAVA = "java/com/agentlab/regulation/%s.java";
  private static final String MIGRATION = "resources/db/regulation/%s";
  private static final MarkdownTable TABLE =
      new MarkdownTable(List.of("Variant", "Code only it needs", "Files", "Lines"));

  private final EvalVariant variant;
  private final String part;
  private final List<String> names;

  OwnCode(EvalVariant variant, String part, String... names) {
    this.variant = variant;
    this.part = part;
    this.names = List.of(names);
  }

  static String table(Path main) {
    return ComparisonReport.table(
        TABLE, Arrays.stream(values()).map(code -> code.cells(main)).toList());
  }

  List<Path> files(Path main) {
    return names.stream()
        .map(name -> (name.endsWith(".sql") ? MIGRATION : JAVA).formatted(name))
        .map(main::resolve)
        .toList();
  }

  static long lines(Path file) {
    try (var lines = Files.lines(file)) {
      return lines.map(String::strip).filter(OwnCode::counts).count();
    } catch (IOException failure) {
      throw new UncheckedIOException("Cannot count the lines of " + file, failure);
    }
  }

  private static boolean counts(String line) {
    return !line.isEmpty() && Stream.of("package ", "import ").noneMatch(line::startsWith);
  }

  private List<String> cells(Path main) {
    var files = files(main);
    return List.of(
        variant.toString(),
        part,
        String.valueOf(files.size()),
        String.valueOf(files.stream().mapToLong(OwnCode::lines).sum()));
  }
}
