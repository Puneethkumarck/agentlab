package com.agentlab.regulation.domain.corpus;

import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record ProvisionAddress(String act, String article, List<String> labels) {

  private static final Pattern FORM =
      Pattern.compile(
          "(?<act>[^:\\s\\p{Cntrl}]+):(?<article>[^:()\\s\\p{Cntrl}]+)(?<labels>(\\([^()\\p{Cntrl}]+\\))*)");
  private static final Pattern LABEL = Pattern.compile("\\(([^()]+)\\)");

  public ProvisionAddress {
    labels = List.copyOf(labels);
  }

  public static ProvisionAddress ofArticle(String act, String article) {
    return new ProvisionAddress(act, article, List.of());
  }

  public static ProvisionAddress parse(String address) {
    return read(address).orElseThrow(() -> ActMalformedException.notAnAddress(address));
  }

  public static Optional<ProvisionAddress> read(String text) {
    var parts = FORM.matcher(text.strip());
    if (!parts.matches()) {
      return Optional.empty();
    }
    var labels = LABEL.matcher(parts.group("labels")).results().map(label -> label.group(1));
    return Optional.of(
        new ProvisionAddress(parts.group("act"), parts.group("article"), labels.toList()));
  }

  public ProvisionAddress child(String label) {
    return new ProvisionAddress(
        act, article, Stream.concat(labels.stream(), Stream.of(label)).toList());
  }

  public Optional<ProvisionAddress> parent() {
    return labels.isEmpty()
        ? Optional.empty()
        : Optional.of(new ProvisionAddress(act, article, labels.subList(0, labels.size() - 1)));
  }

  public boolean holds(ProvisionAddress other) {
    return act.equals(other.act)
        && article.equals(other.article)
        && labels.size() <= other.labels.size()
        && other.labels.subList(0, labels.size()).equals(labels);
  }

  public String pinpointIn(String shortName) {
    return "%s Art. %s%s".formatted(shortName, article, bracketed());
  }

  @Override
  public String toString() {
    return act + ":" + article + bracketed();
  }

  private String bracketed() {
    return labels.stream().map("(%s)"::formatted).collect(Collectors.joining());
  }
}
