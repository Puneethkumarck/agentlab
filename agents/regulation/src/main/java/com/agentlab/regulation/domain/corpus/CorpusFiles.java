package com.agentlab.regulation.domain.corpus;

import java.util.List;

public interface CorpusFiles {

  String hash();

  List<Act> read();

  List<ActDetails> localActs();
}
