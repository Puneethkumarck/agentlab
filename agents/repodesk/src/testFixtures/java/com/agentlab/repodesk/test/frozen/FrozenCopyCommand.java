package com.agentlab.repodesk.test.frozen;

import com.agentlab.repodesk.test.github.RepositoryCopy;

import java.nio.file.Path;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

public record FrozenCopyCommand(
    String repository, Path checkout, Path evals, String gitHubUrl, String token, Clock clock) {

  static final String LEFT_OUT = "agents/repodesk/evals/";

  private static final String SCAN_ALLOWED = "scan-allowed.txt";

  public static void main(String[] arguments) {
    var command =
        new FrozenCopyCommand(
            arguments[0],
            Path.of(arguments[1]),
            FrozenCopy.EVALS,
            Objects.requireNonNullElse(System.getenv("GITHUB_MCP_URL"), "http://localhost:8090"),
            Objects.requireNonNullElse(System.getenv("GITHUB_READ_TOKEN"), ""),
            Clock.systemUTC());
    try {
      System.out.println("Saved " + command.take());
    } catch (CopyFailedException failure) {
      System.err.println("No copy was saved: " + failure.getMessage());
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
    files.keySet().removeIf(path -> path.startsWith(LEFT_OUT));
    try (var gitHub = new GitHubReader(gitHubUrl, token, repository)) {
      requireSame("main", commit, gitHub.commitOf(files.firstKey()));
      var index = gitHub.index();
      var project = gitHub.project(index);
      var after = gitHub.index();
      requireSame("main", commit, gitHub.commitOf(files.firstKey()));
      requireSame("an issue", index.issues(), after.issues());
      requireSame("a pull request", index.pullRequests(), after.pullRequests());
      requireSame("a CI run", index.runs(), after.runs());
      var copy =
          new FrozenCopy(
              new RepositoryCopy(repository, commit, files, project),
              clock.instant().truncatedTo(ChronoUnit.SECONDS));
      requireClean(copy.copy());
      copy.save(evals);
      return copy.about();
    }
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
