package com.agentlab.coach.infrastructure.db.episode;

import com.agentlab.coach.domain.episode.Embedding;
import com.agentlab.coach.domain.episode.Episode;
import com.agentlab.coach.domain.episode.EpisodeRepository;
import com.agentlab.coach.domain.episode.RecallQuery;
import com.agentlab.coach.domain.session.Learner;

import lombok.RequiredArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EpisodeRepositoryAdapter implements EpisodeRepository {

  private static final String ADD =
      """
      WITH session AS (
        SELECT id, learner, closed_at FROM coach.learner_session
        WHERE id = ? AND learner = ?
        FOR UPDATE
      ), done AS (
        UPDATE coach.learner_session SET episode_attempts_left = 0
        WHERE id = (SELECT id FROM session)
      )
      INSERT INTO coach.episode (session_id, learner, closed_at, concepts, hard, next_step, search_text, embedding)
      SELECT id, learner, closed_at, CAST(? AS text[]), ?, ?, ?, CAST(? AS public.vector) FROM session
      ON CONFLICT DO NOTHING
      """;

  private static final String NEWEST =
      """
      SELECT session_id, closed_at, concepts, hard, next_step FROM coach.episode
      WHERE learner = ?
      ORDER BY closed_at DESC, session_id
      LIMIT 1
      """;

  private static final String RANKED =
      """
      WITH query AS (
        SELECT CAST(? AS public.vector) AS embedding,
               tsvector_to_array(to_tsvector('english', ?)) AS terms
      ), candidate AS (
        SELECT session_id, embedding, words FROM coach.episode WHERE learner = ?
      ), by_meaning AS (
        SELECT session_id, row_number() OVER (ORDER BY c.embedding OPERATOR(public.<=>) q.embedding, session_id) AS place
        FROM candidate c, query q
        ORDER BY place
        LIMIT 20
      ), occurrence AS (
        SELECT c.session_id, w.lexeme, cardinality(w.positions) AS times
        FROM candidate c, unnest(c.words) w
      ), size AS (
        SELECT session_id, sum(times) AS own, avg(sum(times)) OVER () AS average, count(*) OVER () AS searched
        FROM occurrence
        GROUP BY session_id
      ), matched AS (
        SELECT session_id, times, count(*) OVER (PARTITION BY lexeme) AS holders
        FROM occurrence, query q
        WHERE lexeme = ANY (q.terms)
      ), scored AS (
        SELECT session_id,
               sum(ln(1 + (searched - holders + 0.5) / (holders + 0.5))
                   * times * (1.2 + 1) / (times + 1.2 * (1 - 0.75 + 0.75 * own / average))) AS bm25
        FROM matched JOIN size USING (session_id)
        GROUP BY session_id
      ), by_words AS (
        SELECT session_id, row_number() OVER (ORDER BY bm25 DESC, session_id) AS place
        FROM scored
        ORDER BY place
        LIMIT 20
      )
      SELECT session_id, e.closed_at, e.concepts, e.hard, e.next_step
      FROM by_meaning m
        FULL JOIN by_words w USING (session_id)
        JOIN coach.episode e USING (session_id)
      ORDER BY coalesce(1.0 / (60 + m.place), 0) + coalesce(1.0 / (60 + w.place), 0) DESC,
               e.closed_at DESC, session_id
      LIMIT 5
      """;

  private final DSLContext database;

  @Override
  public boolean add(Learner learner, Episode episode, String searchText, Embedding embedding) {
    return database.execute(
            ADD,
            episode.session().toString(),
            learner.name(),
            episode.concepts().toArray(String[]::new),
            episode.hard(),
            episode.nextStep(),
            searchText,
            embedding.values().toString())
        == 1;
  }

  @Override
  public Optional<Episode> newest(Learner learner) {
    return database
        .resultQuery(NEWEST, learner.name())
        .fetchOptional(EpisodeRepositoryAdapter::episode);
  }

  @Override
  public List<Episode> search(Learner learner, RecallQuery query, Embedding embedding) {
    return database
        .fetch(RANKED, embedding.values().toString(), query.words(), learner.name())
        .map(EpisodeRepositoryAdapter::episode);
  }

  private static Episode episode(Record row) {
    return Episode.builder()
        .session(UUID.fromString(row.get("session_id", String.class)))
        .closedAt(row.get("closed_at", OffsetDateTime.class).toInstant())
        .concepts(List.of(row.get("concepts", String[].class)))
        .hard(row.get("hard", String.class))
        .nextStep(row.get("next_step", String.class))
        .build();
  }
}
