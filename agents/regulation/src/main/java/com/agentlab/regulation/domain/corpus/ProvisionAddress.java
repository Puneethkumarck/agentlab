package com.agentlab.regulation.domain.corpus;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record ProvisionAddress(String act, String article, List<String> labels) {

  public ProvisionAddress {
    labels = List.copyOf(labels);
  }

  public static ProvisionAddress ofArticle(String act, String article) {
    return new ProvisionAddress(act, article, List.of());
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

  @Override
  public String toString() {
    return labels.stream()
        .map("(%s)"::formatted)
        .collect(Collectors.joining("", act + ":" + article, ""));
  }
}
