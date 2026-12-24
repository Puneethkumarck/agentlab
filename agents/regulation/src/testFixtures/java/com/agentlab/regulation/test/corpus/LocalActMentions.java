package com.agentlab.regulation.test.corpus;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.stream.Collectors.joining;

import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;

import lombok.SneakyThrows;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public record LocalActMentions(List<ActDetails> localActs) {

  private static final String START = "(?:(?<![\\w-])|(?<=\\\\[nrt]))";
  private static final String SPACE = "(?:[\\s\\u00a0]|\\\\[nrt])";
  private static final String PLACE = "[^\\s\\u00a0\\\\\"'<>|,;`\\]]+";
  private static final Pattern PICTURE_DESCRIPTION =
      Pattern.compile("!\\[([^\\]]*)\\]|alt=\"([^\"]*)\"");

  @SneakyThrows
  public List<String> under(Path path) {
    try (var files = Files.walk(path)) {
      return files
          .filter(Files::isRegularFile)
          .sorted()
          .flatMap(file -> in(textOf(file), file))
          .toList();
    }
  }

  public List<String> inPictureDescriptions(Path file) {
    return PICTURE_DESCRIPTION
        .matcher(textOf(file))
        .results()
        .flatMap(picture -> in(picture.group(), file))
        .toList();
  }

  @SneakyThrows
  private static String textOf(Path file) {
    return new String(Files.readAllBytes(file), UTF_8);
  }

  private Stream<String> in(String text, Path file) {
    return localActs.stream()
        .flatMap(act -> provisionsOf(act).matcher(text).results())
        .map(MatchResult::group)
        .map(words -> "%s: %s".formatted(file, words));
  }

  private static Pattern provisionsOf(ActDetails act) {
    var pinpoint =
        Stream.of(act.pinpoint(ProvisionAddress.ofArticle(act.key(), "")).split(" "))
            .map(Pattern::quote)
            .collect(joining(SPACE + "+"));
    return Pattern.compile(
        "%s(?:%s|%s%s*)%s"
            .formatted(START, Pattern.quote(act.key() + ":"), pinpoint, SPACE, PLACE));
  }
}
