package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActStructure;
import com.agentlab.regulation.domain.corpus.DefinedTerm;
import com.agentlab.regulation.domain.corpus.Provision;

import java.util.regex.Pattern;
import java.util.stream.Stream;

class JapaneseReferenceReader {

  private static final Pattern DEFINITION =
      Pattern.compile("\\b[Tt]he term (?:an? )?\"(?<term>[^\"]+)\" as used in [^\".]+? means\\b");

  private final Act parsed;
  private final JapanesePlaces places;

  JapaneseReferenceReader(Act parsed) {
    this.parsed = parsed;
    this.places = new JapanesePlaces(parsed);
  }

  Act withReferencesAndTerms() {
    var shortName = parsed.details().shortName();
    var references =
        parsed.provisions().stream()
            .flatMap(provision ->
                new JapaneseOwnText(provision, shortName, places).references().stream())
            .toList();
    var terms = parsed.provisions().stream().flatMap(JapaneseReferenceReader::terms).toList();
    return new Act(
        parsed.details(),
        parsed.provisions(),
        new ActStructure(parsed.structure().divisions(), references, terms));
  }

  private static Stream<DefinedTerm> terms(Provision provision) {
    return DEFINITION
        .matcher(provision.ownText())
        .results()
        .map(definition -> new DefinedTerm(definition.group("term"), provision.address()));
  }
}
