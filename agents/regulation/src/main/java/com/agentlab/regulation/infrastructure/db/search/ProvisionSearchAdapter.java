package com.agentlab.regulation.infrastructure.db.search;

import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.search.Embedding;
import com.agentlab.regulation.domain.search.ProvisionSearch;
import com.agentlab.regulation.domain.search.SearchQuery;
import com.agentlab.regulation.domain.search.SearchResult;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProvisionSearchAdapter implements ProvisionSearch {

  private static final String RANKED =
      """
      WITH question AS (
        SELECT CAST(? AS public.vector) AS embedding,
               CAST(replace(CAST(plainto_tsquery('english', ?) AS text), ' & ', ' | ') AS tsquery) AS words
      ), candidate AS (
        SELECT address, embedding, words
        FROM regulation.provision
        WHERE embedding IS NOT NULL AND (cardinality(CAST(? AS text[])) = 0 OR act = ANY (?))
      ), by_meaning AS (
        SELECT address, row_number() OVER (ORDER BY c.embedding OPERATOR(public.<=>) q.embedding, address) AS place
        FROM candidate c, question q
        ORDER BY place
        LIMIT 20
      ), by_words AS (
        SELECT address, row_number() OVER (ORDER BY ts_rank_cd(c.words, q.words) DESC, address) AS place
        FROM candidate c, question q
        WHERE c.words @@ q.words
        ORDER BY place
        LIMIT 20
      )
      SELECT address, a.short_name, p.article_title, p.text,
             CAST(m.place AS integer) AS meaning_rank, CAST(w.place AS integer) AS word_rank
      FROM by_meaning m
        FULL JOIN by_words w USING (address)
        JOIN regulation.provision p USING (address)
        JOIN regulation.act a ON a.key = p.act
      ORDER BY coalesce(1.0 / (60 + m.place), 0) + coalesce(1.0 / (60 + w.place), 0) DESC, address
      LIMIT ?
      """;

  private final DSLContext database;

  @Override
  public List<SearchResult> search(SearchQuery query, Embedding embedding) {
    var acts = query.acts().toArray(String[]::new);
    return database
        .fetch(RANKED, embedding.values().toString(), query.words(), acts, acts, query.limit())
        .map(ProvisionSearchAdapter::result);
  }

  private static SearchResult result(Record row) {
    var address = ProvisionAddress.parse(row.get("address", String.class));
    return SearchResult.builder()
        .address(address)
        .pinpoint(address.pinpointIn(row.get("short_name", String.class)))
        .articleTitle(row.get("article_title", String.class))
        .text(row.get("text", String.class))
        .meaningRank(row.get("meaning_rank", Integer.class))
        .wordRank(row.get("word_rank", Integer.class))
        .build();
  }
}
