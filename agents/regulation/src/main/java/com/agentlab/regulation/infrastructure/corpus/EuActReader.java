package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ActFormat;
import com.agentlab.regulation.domain.corpus.ActStructure;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class EuActReader implements ActReader {

  private final EuActParser parser;
  private final EuDivisionParser divisionParser;

  @Override
  public ActFormat format() {
    return ActFormat.CONSOLIDATED_EU_ACT;
  }

  @Override
  public int version() {
    return EuActParser.VERSION;
  }

  @Override
  public Act read(ActDetails details, String file) {
    var provisions = parser.parse(details.key(), file);
    var divisions = divisionParser.parse(details.key(), file);
    return new Act(
        details, provisions, new ActStructure(divisions, List.of(), DefinedTerms.in(provisions)));
  }

  @Override
  public Act withReferencesInto(List<Act> held, Act act) {
    var structure = act.structure();
    var references = new ReferenceReader(held).read(act);
    return new Act(
        act.details(),
        act.provisions(),
        new ActStructure(structure.divisions(), references, structure.terms()));
  }
}
