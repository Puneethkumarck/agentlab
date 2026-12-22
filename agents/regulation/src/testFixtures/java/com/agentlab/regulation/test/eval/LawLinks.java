package com.agentlab.regulation.test.eval;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.Reference;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToProvision;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

final class LawLinks {

  private final Set<ProvisionAddress> held;
  private final List<Link> links;

  LawLinks(List<Act> corpus) {
    this.held =
        corpus.stream()
            .flatMap(act -> act.provisions().stream())
            .map(Provision::address)
            .collect(toUnmodifiableSet());
    this.links =
        corpus.stream()
            .flatMap(act -> act.structure().references().stream())
            .flatMap(LawLinks::linkOf)
            .toList();
  }

  List<String> problemsWith(KeyedQuestion answer) {
    var path = answer.path().stream().map(ProvisionAddress::parse).toList();
    var missing =
        Stream.concat(path.stream(), answer.similar().stream().map(ProvisionAddress::parse))
            .filter(address -> !held.contains(address))
            .map("the corpus holds no %s"::formatted);
    var broken =
        IntStream.range(1, path.size())
            .filter(index -> !areLinked(path.get(index - 1), path.get(index)))
            .mapToObj(index ->
                "no reference links %s and %s".formatted(path.get(index - 1), path.get(index)));
    return Stream.of(missing, broken, overlaps(path), shortcuts(path))
        .flatMap(problems -> problems)
        .toList();
  }

  private Stream<String> overlaps(List<ProvisionAddress> path) {
    return pairs(path, 1)
        .filter(pair -> overlap(pair.from(), pair.to()))
        .map(pair -> "its path names %s and %s, which overlap".formatted(pair.from(), pair.to()));
  }

  private Stream<String> shortcuts(List<ProvisionAddress> path) {
    return pairs(path, 2)
        .filter(pair -> areLinked(pair.from(), pair.to()))
        .map(pair ->
            "a reference links %s and %s, so the path has a shortcut"
                .formatted(pair.from(), pair.to()));
  }

  private static Stream<Link> pairs(List<ProvisionAddress> path, int apart) {
    return IntStream.range(0, path.size())
        .boxed()
        .flatMap(first ->
            IntStream.range(first + apart, path.size())
                .mapToObj(second -> new Link(path.get(first), path.get(second))));
  }

  static boolean overlap(ProvisionAddress one, ProvisionAddress other) {
    return one.holds(other) || other.holds(one);
  }

  private boolean areLinked(ProvisionAddress one, ProvisionAddress other) {
    return links.stream().anyMatch(link -> link.leads(one, other) || link.leads(other, one));
  }

  private static Stream<Link> linkOf(Reference reference) {
    return reference.target() instanceof ToProvision(var address)
        ? Stream.of(new Link(reference.from(), address))
        : Stream.empty();
  }

  private record Link(ProvisionAddress from, ProvisionAddress to) {

    private boolean leads(ProvisionAddress start, ProvisionAddress end) {
      return start.holds(from) && overlap(to, end);
    }
  }
}
