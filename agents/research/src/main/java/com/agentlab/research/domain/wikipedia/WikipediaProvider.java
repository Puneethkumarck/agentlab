package com.agentlab.research.domain.wikipedia;

import java.util.List;

public interface WikipediaProvider {

  String name();

  List<WikipediaHit> search(String query);

  WikipediaArticle page(String title);
}
