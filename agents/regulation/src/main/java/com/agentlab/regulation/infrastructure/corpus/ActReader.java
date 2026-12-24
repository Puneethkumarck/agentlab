package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ActFormat;

import java.util.List;

interface ActReader {

  ActFormat format();

  int version();

  Act read(ActDetails details, byte[] file);

  default Act withReferencesInto(List<Act> held, Act act) {
    return act;
  }
}
