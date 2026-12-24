package com.agentlab.regulation.infrastructure.db.search;

import com.agentlab.regulation.domain.corpus.ActFormat;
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
               tsvector_to_array(to_tsvector('english', ?)) AS terms
      ), candidate AS (
        SELECT address, embeddings, words
        FROM regulation.provision
        WHERE embeddings IS NOT NULL AND (cardinality(CAST(? AS text[])) = 0 OR act = ANY (?))
      ), by_meaning AS (
        SELECT address, row_number() OVER (ORDER BY min(piece OPERATOR(public.<=>) q.embedding), address) AS place
        FROM candidate c, question q, unnest(c.embeddings) piece
        GROUP BY address
        ORDER BY place
        LIMIT 20
      ), occurrence AS (
        SELECT c.address, w.lexeme, cardinality(w.positions) AS times
        FROM candidate c, unnest(c.words) w
      ), size AS (
        SELECT address, sum(times) AS own, avg(sum(times)) OVER () AS average, count(*) OVER () AS searched
        FROM occurrence
        GROUP BY address
      ), matched AS (
        SELECT address, times, count(*) OVER (PARTITION BY lexeme) AS holders
        FROM occurrence, question q
        WHERE lexeme = ANY (q.terms)
      ), scored AS (
        SELECT address,
               sum(ln(1 + (searched - holders + 0.5) / (holders + 0.5))
                   * times * (1.2 + 1) / (times + 1.2 * (1 - 0.75 + 0.75 * own / average))) AS bm25
        FROM matched JOIN size USING (address)
        GROUP BY address
      ), by_words AS (
        SELECT address, row_number() OVER (ORDER BY bm25 DESC, address) AS place
        FROM scored
        ORDER BY place
        LIMIT 20
      )
      SELECT address, a.short_name, a.format, a.jurisdiction, p.article_title, p.text,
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
        .pinpoint(
            ActFormat.valueOf(row.get("format", String.class))
                .pinpoint(row.get("short_name", String.class), address))
        .articleTitle(row.get("article_title", String.class))
        .text(row.get("text", String.class))
        .meaningRank(row.get("meaning_rank", Integer.class))
        .wordRank(row.get("word_rank", Integer.class))
        .jurisdiction(row.get("jurisdiction", String.class))
        .build();
  }
}
