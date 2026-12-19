package com.agentlab.repodesk.test.frozen;

import com.agentlab.platform.masking.PiiDetector;
import com.agentlab.repodesk.test.github.RepositoryCopy;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.regex.Pattern;

public final class CopyScan {

  private static final Pattern EXAMPLE_ADDRESS =
      Pattern.compile(
          "(?i)[a-z0-9._%+-]+@(?:[a-z0-9-]+\\.)*"
              + "(?:example\\.(?:com|org|net)|[a-z0-9-]+\\.(?:example|test|invalid))(?![a-z0-9.-]*[a-z0-9])");
  private static final Map<String, Pattern> MORE_RULES =
      new TreeMap<>(
          Map.of(
              "slack webhook", Pattern.compile("hooks\\.slack\\.com/(?:services|workflows)/\\S+"),
              "github token", Pattern.compile("\\bgithub_pat_[A-Za-z0-9_]{20,}"),
              "slack token", Pattern.compile("\\bxapp-[A-Za-z0-9-]{10,}"),
              "nvidia key", Pattern.compile("\\bnvapi-[A-Za-z0-9_-]{8,}"),
              "private key", Pattern.compile("-----BEGIN [A-Z ]*PRIVATE KEY-----"),
              "signed address", Pattern.compile("[?&](?:sig|X-Amz-Signature)=[^\\s&]{8,}")));

  private final List<Pattern> allowed;

  public CopyScan(List<String> madeUpValues) {
    this.allowed =
        madeUpValues.stream()
            .sorted(Comparator.comparingInt(String::length).reversed())
            .map(value ->
                Pattern.compile(
                    "(?<![A-Za-z0-9_-])"
                        + Pattern.quote(value)
                        + "(?![A-Za-z0-9_-]|\\.[A-Za-z0-9])"))
            .toList();
  }

  public static CopyScan allowing(Path list) {
    try (var lines = Files.lines(list)) {
      return new CopyScan(
          lines
              .map(String::strip)
              .filter(line -> !line.isEmpty() && !line.startsWith("#"))
              .toList());
    } catch (IOException failure) {
      throw new UncheckedIOException(failure);
    }
  }

  public List<Finding> of(RepositoryCopy copy) {
    var findings = new ArrayList<Finding>();
    copy.files()
        .forEach((path, bytes) -> text(new String(bytes, StandardCharsets.UTF_8), path, findings));
    var project = copy.project();
    items("issue", project.issues(), "number", findings);
    items("pull request", project.pullRequests(), "number", findings);
    items("CI run", project.runs(), "id", findings);
    value(project.comments(), "comments", findings);
    value(project.changedFiles(), "changed files", findings);
    value(project.reviews(), "reviews", findings);
    value(project.jobs(), "jobs", findings);
    value(project.logs(), "logs", findings);
    return findings;
  }

  private void items(
      String kind, List<Map<String, Object>> items, String id, List<Finding> findings) {
    items.forEach(item -> value(item, kind + " " + item.get(id), findings));
  }

  private void value(Object value, String place, List<Finding> findings) {
    switch (value) {
      case Map<?, ?> map ->
          map.forEach((name, one) -> {
            if (one != null) {
              value(one, place + " " + name, findings);
            }
          });
      case List<?> list -> list.forEach(one -> value(one, place, findings));
      case String text -> text(text, place, findings);
      default -> {}
    }
  }

  private void text(String text, String place, List<Finding> findings) {
    var number = 1;
    for (var line : text.lines().toList()) {
      var at = place + ", line " + number++;
      rule(line).ifPresent(rule -> findings.add(new Finding(rule, at)));
    }
  }

  private Optional<String> rule(String line) {
    var left = EXAMPLE_ADDRESS.matcher(line).replaceAll(" ");
    for (var value : allowed) {
      left = value.matcher(left).replaceAll(" ");
    }
    var text = left;
    return PiiDetector.firstRule(text)
        .or(() ->
            MORE_RULES.entrySet().stream()
                .filter(rule -> rule.getValue().matcher(text).find())
                .map(Map.Entry::getKey)
                .findFirst());
  }
}
