package com.agentlab.regulation.domain.search;

import java.util.List;

public interface TextEmbedder {

  String version();

  boolean fits(String text);

  List<Embedding> embedProvisions(List<String> texts);

  Embedding embedSearch(String words);
}
