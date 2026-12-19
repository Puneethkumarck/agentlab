package com.agentlab.repodesk.test.frozen;

import com.agentlab.repodesk.test.github.RepositoryCopy;

import lombok.extern.slf4j.Slf4j;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
public record FrozenCopyCommand(
    String repository, Path checkout, Path evals, String gitHubUrl, String token, Clock clock) {

  private static final String STARTED_BY_MAKE = "http://127.0.0.1:8090";
  private static final String QUESTIONS_ISSUE = "141";
  private static final List<PathMatcher> LEFT_OUT =
      Stream.of(
              "agents/repodesk/evals/**",
              "agents/repodesk/src/*/java/com/agentlab/repodesk/test/frozen/**",
              "openspec/changes/**repodesk-frozen-copy/**",
              "openspec/specs/repodesk-frozen-copy/**")
          .map(glob -> FileSystems.getDefault().getPathMatcher("glob:" + glob))
          .toList();

  private static final String SCAN_ALLOWED = "scan-allowed.txt";

  public static void main(String[] arguments) {
    var command =
        new FrozenCopyCommand(
            arguments[0],
            Path.of(arguments[1]),
            FrozenCopy.EVALS,
            STARTED_BY_MAKE,
            Objects.requireNonNullElse(System.getenv("GITHUB_READ_TOKEN"), ""),
            Clock.systemUTC());
    try {
      log.info("Saved {}", command.take());
    } catch (CopyFailedException failure) {
      log.error("No copy was saved: {}", failure.getMessage());
      System.exit(1);
    }
  }

  public FrozenCopy.About take() {
    if (token.isBlank()) {
      throw new CopyFailedException("GITHUB_READ_TOKEN is not set");
    }
    var git = new GitCheckout(checkout);
    var commit = git.fetchMain();
    var files = new TreeMap<>(git.filesAt(commit));
    files.keySet().removeIf(FrozenCopyCommand::isLeftOut);
    try (var gitHub = new GitHubReader(gitHubUrl, token, repository)) {
      requireSame("main", commit, gitHub.commitOf(files.firstKey()));
      var index = gitHub.index();
      var project = gitHub.project(index);
      var after = gitHub.index();
      requireSame("main", commit, gitHub.commitOf(files.firstKey()));
      requireSame("issue", "number", index.issues(), after.issues());
      requireSame("pull request", "number", index.pullRequests(), after.pullRequests());
      requireSame("CI run", "id", index.runs(), after.runs());
      project.comments().remove(QUESTIONS_ISSUE);
      var copy =
          new FrozenCopy(
              new RepositoryCopy(repository, commit, files, project),
              clock.instant().truncatedTo(ChronoUnit.SECONDS));
      requireClean(copy.copy());
      copy.save(evals);
      return copy.about();
    }
  }

  static boolean isLeftOut(String path) {
    return LEFT_OUT.stream().anyMatch(left -> left.matches(Path.of(path)));
  }

  private static void requireSame(
      String kind, String id, List<Map<String, Object>> before, List<Map<String, Object>> after) {
    var changed =
        Stream.concat(
                before.stream().filter(item -> !after.contains(item)),
                after.stream().filter(item -> !before.contains(item)))
            .map(item -> kind + " " + item.get(id))
            .distinct()
            .collect(Collectors.joining(", "));
    requireSame(changed, List.of(), changed.isEmpty() ? List.of() : List.of(changed));
  }

  private static void requireSame(String what, Object before, Object after) {
    if (!before.equals(after)) {
      throw new CopyFailedException(what + " changed while GitHub was read; run it again");
    }
  }

  private void requireClean(RepositoryCopy copy) {
    var findings = CopyScan.allowing(evals.resolve(SCAN_ALLOWED)).of(copy);
    if (!findings.isEmpty()) {
      throw new CopyFailedException(
          findings.stream()
              .map(finding -> finding.rule() + " in " + finding.place())
              .collect(Collectors.joining("\n  ", "the scan found\n  ", "")));
    }
  }
}
