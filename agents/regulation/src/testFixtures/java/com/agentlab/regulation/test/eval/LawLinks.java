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
    return Stream.concat(missing, broken).toList();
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
