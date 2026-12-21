package com.agentlab.repodesk.test.eval;

import com.agentlab.repodesk.test.frozen.FrozenCopy;
import com.agentlab.repodesk.test.github.RepositoryCopy;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class CopyFacts {

  private final RepositoryCopy copy;
  private final String day;

  public record Checks(long latest, long lastPassed, int failedSince) {}

  public CopyFacts(FrozenCopy frozen, Path evals) {
    this.copy = frozen.withInventedIssues(evals);
    this.day = frozen.takenAt().toString().substring(0, 10);
  }

  public boolean holds(String source) {
    var project = copy.project();
    return copy.files().containsKey(source)
        || project.issues().stream().anyMatch(issue -> source.equals(issue(issue)))
        || project.pullRequests().stream().anyMatch(pull -> source.equals(pullRequest(pull)))
        || project.runs().stream().anyMatch(run -> source.equals("CI run " + run.get("id")))
        || project.jobs().values().stream()
            .flatMap(List::stream)
            .anyMatch(job -> source.equals("CI job " + job.get("id")));
  }

  public boolean isOpen(int issue) {
    return copy.project().issues().stream()
        .filter(one -> ("issue #" + issue).equals(issue(one)))
        .anyMatch(one -> "open".equals(one.get("state")));
  }

  public List<String> openIssuesLabelled(String label) {
    return copy.project().issues().stream()
        .filter(issue -> "open".equals(issue.get("state")))
        .filter(issue -> ((List<?>) issue.getOrDefault("labels", List.of())).contains(label))
        .map(CopyFacts::issue)
        .toList();
  }

  public List<String> mergedOnTheDay() {
    return copy.project().pullRequests().stream()
        .filter(pull -> Objects.toString(pull.get("merged_at"), "").startsWith(day))
        .map(CopyFacts::pullRequest)
        .toList();
  }

  public Checks checksOfMain() {
    var runs =
        copy.project().runs().stream()
            .filter(run -> "check".equals(run.get("name")))
            .filter(run -> "main".equals(run.get("head_branch")))
            .sorted(Comparator.comparing((Map<String, Object> run) -> created(run)).reversed())
            .toList();
    var failed =
        (int) runs.stream().takeWhile(run -> !"success".equals(run.get("conclusion"))).count();
    return new Checks(id(runs.getFirst()), id(runs.get(failed)), failed);
  }

  private static String created(Map<String, Object> run) {
    return String.valueOf(run.get("created_at"));
  }

  private static long id(Map<String, Object> run) {
    return ((Number) Objects.requireNonNull(run.get("id"))).longValue();
  }

  private static String issue(Map<String, Object> issue) {
    return "issue #" + issue.get("number");
  }

  private static String pullRequest(Map<String, Object> pull) {
    return "pull request #" + pull.get("number");
  }
}
