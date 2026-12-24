package com.agentlab.regulation.test.corpus;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.UTF_8;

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

  private static final String PLACE = "[^\\s\"'<>|,;`]+";

  @SneakyThrows
  public List<String> under(Path path) {
    try (var files = Files.walk(path)) {
      return files.filter(Files::isRegularFile).sorted().flatMap(this::in).toList();
    }
  }

  @SneakyThrows
  private Stream<String> in(Path file) {
    var text = new String(Files.readAllBytes(file), ISO_8859_1);
    return localActs.stream()
        .flatMap(act -> provisionsOf(act).matcher(text).results())
        .map(MatchResult::group)
        .map(words -> "%s: %s".formatted(file, words));
  }

  private static Pattern provisionsOf(ActDetails act) {
    var pinpoint = act.pinpoint(ProvisionAddress.ofArticle(act.key(), ""));
    return Pattern.compile(
        "(?<![\\w:-])(?:%s|%s)%s".formatted(inLatin1(act.key() + ":"), inLatin1(pinpoint), PLACE));
  }

  private static String inLatin1(String words) {
    return Pattern.quote(new String(words.getBytes(UTF_8), ISO_8859_1));
  }
}
