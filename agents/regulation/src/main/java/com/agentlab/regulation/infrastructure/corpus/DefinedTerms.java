package com.agentlab.regulation.infrastructure.corpus;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.corpus.DefinedTerm;
import com.agentlab.regulation.domain.corpus.Provision;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
final class DefinedTerms {

  private static final String QUOTED = "‘((?:[^‘’]|’(?=\\p{L}))+)’";
  private static final Pattern TERM = Pattern.compile(QUOTED);
  private static final Pattern DEFINITION =
      Pattern.compile("(?<terms>%1$s(?:(?:,| or|, or) %1$s)*) means\\b".formatted(QUOTED));

  static List<DefinedTerm> in(List<Provision> provisions) {
    return provisions.stream().flatMap(DefinedTerms::definedBy).toList();
  }

  private static Stream<DefinedTerm> definedBy(Provision provision) {
    var definition = DEFINITION.matcher(provision.ownText());
    return definition.lookingAt()
        ? TERM.matcher(definition.group("terms"))
            .results()
            .map(term -> new DefinedTerm(term.group(1), provision.address()))
        : Stream.empty();
  }
}
