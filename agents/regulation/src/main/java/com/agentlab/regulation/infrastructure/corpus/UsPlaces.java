package com.agentlab.regulation.infrastructure.corpus;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;

import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionKind;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Stream;

class UsPlaces {

  static final String LEVEL =
      "(?:[Ss]ections?|[Ss]ubsections?|[Pp]aragraphs?|[Ss]ubparagraphs?|[Cc]lauses?|[Ss]ubclauses?)";
  static final String JOINED = "(?:,? (?:and|or|through|to) |, )";

  private static final String LABEL = "\\([0-9A-Za-z]+\\)";
  private static final String NUMBER =
      "(?:\\d+[A-Za-z]*(?:[.–-]\\d+)?(?:%1$s)*(?!\\w)|(?:%1$s)+)".formatted(LABEL);
  private static final String LISTED = "%1$s(?:%2$s%1$s)*".formatted(NUMBER, JOINED);
  private static final String PLACE = "\\b%s %s".formatted(LEVEL, LISTED);

  static final String CHAIN = "%1$s(?: of %1$s)*".formatted(PLACE);

  private static final Pattern PLACES =
      Pattern.compile("\\b(?<level>%s) (?<listed>%s)".formatted(LEVEL, LISTED));
  private static final Pattern ITEMS =
      Pattern.compile("(?<joined>%s)?(?<number>%s)".formatted(JOINED, NUMBER));
  private static final Pattern LABELS = Pattern.compile("[0-9A-Za-z–-]+");

  private final Map<ProvisionAddress, ProvisionKind> kinds;
  private final Map<ProvisionAddress, List<ProvisionAddress>> below;
  private final List<ProvisionAddress> sections;

  UsPlaces(List<Provision> provisions) {
    kinds = provisions.stream().collect(toMap(Provision::address, Provision::kind));
    below =
        provisions.stream()
            .map(Provision::address)
            .filter(address -> address.parent().isPresent())
            .collect(groupingBy(address -> address.parent().orElseThrow()));
    sections =
        provisions.stream()
            .map(Provision::address)
            .filter(address -> address.parent().isEmpty())
            .toList();
  }

  List<ProvisionAddress> namedBy(String chain, ProvisionAddress from) {
    return resolve(chain, scopesAround(from));
  }

  List<ProvisionAddress> namedBy(String chain, ProvisionAddress from, String scope) {
    return scopesAround(from).stream()
        .filter(around -> kinds.get(around) == kindOf(scope))
        .findFirst()
        .map(around ->
            startsAtASection(chain) ? List.<ProvisionAddress>of() : resolve(chain, List.of(around)))
        .orElse(List.of());
  }

  static boolean startsAtASection(String chain) {
    return PLACES
        .matcher(chain)
        .results()
        .toList()
        .getLast()
        .group("level")
        .toLowerCase(Locale.ROOT)
        .startsWith("section");
  }

  private List<ProvisionAddress> resolve(String chain, List<ProvisionAddress> around) {
    var places = PLACES.matcher(chain).results().toList().reversed();
    var scopes = around;
    var named = List.<ProvisionAddress>of();
    for (var place : places) {
      if (named.size() > 1) {
        return List.of();
      }
      named = listed(place, scopes);
      if (named.isEmpty()) {
        return List.of();
      }
      scopes = named;
    }
    return named;
  }

  private List<ProvisionAddress> listed(MatchResult place, List<ProvisionAddress> scopes) {
    var kind = kindOf(place.group("level"));
    var named = new ArrayList<ProvisionAddress>();
    for (var item : ITEMS.matcher(place.group("listed")).results().toList()) {
      var labels = LABELS.matcher(item.group("number")).results().map(MatchResult::group).toList();
      var address = located(kind, labels, scopes);
      if (address.isEmpty()) {
        return List.of();
      }
      if (isRange(item)) {
        var between = between(named.getLast(), address.get());
        if (between.isEmpty()) {
          return List.of();
        }
        named.addAll(between);
      } else {
        named.add(address.get());
      }
    }
    return List.copyOf(named);
  }

  private static boolean isRange(MatchResult item) {
    var joined = item.group("joined");
    return joined != null && (joined.contains("through") || joined.contains(" to "));
  }

  private List<ProvisionAddress> between(ProvisionAddress first, ProvisionAddress last) {
    var siblings =
        first.parent().map(parent -> below.getOrDefault(parent, List.of())).orElse(sections);
    var from = siblings.indexOf(first);
    var to = siblings.indexOf(last);
    return to <= from ? List.of() : siblings.subList(from + 1, to + 1);
  }

  private Optional<ProvisionAddress> located(
      ProvisionKind kind, List<String> labels, List<ProvisionAddress> scopes) {
    var first = labels.getFirst();
    var starts =
        kind == ProvisionKind.SECTION
            ? Stream.of(ProvisionAddress.ofArticle(sections.getFirst().act(), first))
            : scopes.stream().map(scope -> scope.child(first));
    return starts
        .filter(start -> kinds.get(start) == kind)
        .findFirst()
        .map(start -> labels.stream().skip(1).reduce(start, ProvisionAddress::child, (a, b) -> b))
        .filter(kinds::containsKey);
  }

  private static List<ProvisionAddress> scopesAround(ProvisionAddress from) {
    return Stream.iterate(
            Optional.of(from),
            Optional::isPresent,
            below -> below.flatMap(ProvisionAddress::parent))
        .flatMap(Optional::stream)
        .toList();
  }

  private static ProvisionKind kindOf(String level) {
    return ProvisionKind.valueOf(level.replaceAll("s$", "").toUpperCase(Locale.ROOT));
  }
}
