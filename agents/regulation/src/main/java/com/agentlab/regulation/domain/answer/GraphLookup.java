package com.agentlab.regulation.domain.answer;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;

import com.agentlab.regulation.domain.answer.Followed.FollowedProvision;
import com.agentlab.regulation.domain.answer.Followed.Mention;
import com.agentlab.regulation.domain.corpus.DefinedTerm;
import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.corpus.LawStructure;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.Reference;
import com.agentlab.regulation.domain.corpus.ReferenceTarget;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.NotUnderstood;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToAnnex;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToDivision;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToOutsideAct;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToProvision;
import com.agentlab.regulation.domain.exceptions.ActNotAllowedException;
import com.agentlab.regulation.domain.exceptions.InvalidLookupException;
import com.agentlab.regulation.domain.search.ProvisionLookup;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GraphLookup {

  private static final int MAX_WITHOUT_TEXT = 40;
  private static final int MAX_MENTIONS = 3;
  private static final int MAX_SIMILAR = 10;

  private final LawStructure structure;
  private final ProvisionLookup provisions;

  public Followed follow(@Nullable String address, @Nullable String direction, Asking asking) {
    var start =
        ProvisionAddress.read(address == null ? "" : address)
            .orElseThrow(InvalidLookupException::address);
    refuseOutsideTheLimit(start.act(), start.toString(), asking);
    provisions.text(start);
    return switch (Objects.requireNonNullElse(direction, "")) {
      case "out" -> outOf(start, asking);
      case "into" -> into(start, asking);
      default -> throw InvalidLookupException.direction();
    };
  }

  public FoundTerm lookUp(@Nullable String term, @Nullable String act, Asking asking) {
    var wanted = TermForm.of(term == null ? "" : term);
    if (wanted.isEmpty()) {
      throw InvalidLookupException.term();
    }
    if (act != null && !act.isBlank()) {
      refuseOutsideTheLimit(act, act, asking);
      provisions.refuseUnknownActs(List.of(act));
    }
    var usable =
        structure.terms().stream()
            .filter(defined -> asking.question().mayUse(defined.definition().act()))
            .filter(
                defined -> act == null || act.isBlank() || defined.definition().act().equals(act))
            .toList();
    var room = new TextRoom(asking);
    var definitions =
        usable.stream()
            .filter(defined -> TermForm.of(defined.term()).equals(wanted))
            .map(DefinedTerm::definition)
            .distinct()
            .limit(asking.sizes().results())
            .map(definition -> room.show(provisions.text(definition)))
            .toList();
    return new FoundTerm(definitions, definitions.isEmpty() ? similar(wanted, usable) : List.of());
  }

  private Followed outOf(ProvisionAddress start, Asking asking) {
    var references =
        structure.outOf(start).stream()
            .filter(reference ->
                !(reference.target() instanceof ToProvision(var target) && start.holds(target)))
            .toList();
    var targets = references.stream().map(Reference::target).distinct().toList();
    var named = new LinkedHashMap<ProvisionAddress, List<Mention>>();
    references.forEach(reference -> {
      if (reference.target() instanceof ToProvision(var target)
          && asking.question().mayUse(target.act())) {
        named
            .computeIfAbsent(target, ignored -> new ArrayList<>())
            .add(new Mention(reference.from(), reference.text()));
      }
    });
    var outsideTheLimit =
        of(targets, ToProvision.class)
            .map(ToProvision::address)
            .filter(target -> !asking.question().mayUse(target.act()))
            .toList();
    var divisions = of(targets, ToDivision.class).map(target -> division(target, asking)).toList();
    var outsideActs = of(targets, ToOutsideAct.class).toList();
    var annexes = of(targets, ToAnnex.class).map(ToAnnex::annex).toList();
    var notRead =
        references.stream()
            .filter(reference -> reference.target() instanceof NotUnderstood)
            .map(Reference::text)
            .distinct()
            .toList();
    var shown = shown(named, asking);
    var followed =
        shown.toBuilder()
            .divisions(bounded(divisions))
            .outsideActs(bounded(outsideActs))
            .annexes(bounded(annexes))
            .notRead(bounded(notRead))
            .outsideTheLimit(bounded(outsideTheLimit))
            .leftOut(
                shown.leftOut()
                    + Stream.of(divisions, outsideActs, annexes, notRead, outsideTheLimit)
                        .mapToInt(all -> all.size() - bounded(all).size())
                        .sum())
            .build();
    followed.outsideActs().forEach(outside -> asking.given().addShown(outside.act()));
    followed.notRead().forEach(asking.given()::addShown);
    return followed;
  }

  private Followed into(ProvisionAddress start, Asking asking) {
    var named =
        structure.into(start).stream()
            .filter(reference -> !start.holds(reference.from()))
            .filter(reference -> asking.question().mayUse(reference.from().act()))
            .sorted(Comparator.comparingInt(reference -> distance(reference.target(), start)))
            .collect(
                groupingBy(
                    Reference::from,
                    LinkedHashMap::new,
                    mapping(
                        reference -> new Mention(reference.from(), reference.text()), toList())));
    return shown(named, asking);
  }

  private Followed shown(Map<ProvisionAddress, List<Mention>> named, Asking asking) {
    var room = new TextRoom(asking);
    var withText = asking.sizes().results();
    var addresses = List.copyOf(named.keySet());
    var shown =
        named.entrySet().stream()
            .limit(withText)
            .map(entry -> {
              var text = room.show(provisions.text(entry.getKey()));
              var mentions = entry.getValue().stream().distinct().limit(MAX_MENTIONS).toList();
              return new FollowedProvision(text.provision(), text.shortened(), mentions);
            })
            .toList();
    var rest = addresses.stream().skip(withText).toList();
    return Followed.NOTHING.toBuilder()
        .provisions(shown)
        .more(bounded(rest))
        .leftOut(rest.size() - bounded(rest).size())
        .build();
  }

  private Division division(ToDivision target, Asking asking) {
    return asking.question().mayUse(target.act())
        ? structure.division(target.act(), target.name())
        : new Division(target.act(), target.name(), "", List.of());
  }

  private static int distance(ReferenceTarget target, ProvisionAddress start) {
    if (!(target instanceof ToProvision(var named))) {
      return 3;
    }
    if (named.equals(start)) {
      return 0;
    }
    return start.holds(named) ? 1 : 2;
  }

  private static <T extends ReferenceTarget> Stream<T> of(
      List<ReferenceTarget> targets, Class<T> kind) {
    return targets.stream().filter(kind::isInstance).map(kind::cast);
  }

  private static <T> List<T> bounded(List<T> all) {
    return all.stream().limit(MAX_WITHOUT_TEXT).toList();
  }

  private static List<String> similar(TermForm wanted, List<DefinedTerm> usable) {
    return usable.stream()
        .map(DefinedTerm::term)
        .distinct()
        .filter(term -> TermForm.of(term).sharesAWordWith(wanted))
        .limit(MAX_SIMILAR)
        .toList();
  }

  private static void refuseOutsideTheLimit(String act, String asked, Asking asking) {
    if (!asking.question().mayUse(act)) {
      throw ActNotAllowedException.of(asked, asking.question().acts());
    }
  }
}
