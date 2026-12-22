package com.agentlab.coach.infrastructure.db.review;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import com.agentlab.coach.domain.review.OpenAsking;
import com.agentlab.coach.domain.review.Rating;
import com.agentlab.coach.domain.review.Review;
import com.agentlab.coach.domain.review.ReviewRepository;
import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.infrastructure.db.LearnerLock;

import lombok.RequiredArgsConstructor;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReviewRepositoryAdapter implements ReviewRepository {

  private static final Table<Record> REVIEWS = table(name("coach", "review"));
  private static final Table<Record> ASKINGS = table(name("coach", "asking"));
  private static final Field<UUID> ID = field(name("id"), UUID.class);
  private static final Field<Boolean> HINT_SHOWN = field(name("hint_shown"), Boolean.class);
  private static final Field<String> LEARNER = field(name("learner"), String.class);
  private static final Field<String> QUESTION = field(name("question"), String.class);
  private static final Field<Integer> NUMBER = field(name("number"), Integer.class);
  private static final Field<String> RATING = field(name("rating"), String.class);
  private static final Field<OffsetDateTime> REVIEWED_AT =
      field(name("reviewed_at"), OffsetDateTime.class);

  private final DSLContext database;
  private final LearnerLock learnerLock;

  @Override
  public List<Review> all(Learner learner) {
    return database
        .selectFrom(REVIEWS)
        .where(LEARNER.eq(learner.name()))
        .orderBy(QUESTION, NUMBER)
        .fetch(row ->
            Review.builder()
                .learner(learner)
                .question(row.get(QUESTION))
                .number(row.get(NUMBER))
                .rating(Rating.valueOf(row.get(RATING)))
                .at(row.get(REVIEWED_AT).toInstant())
                .build());
  }

  @Override
  public List<Review> allToAnswer(Learner learner) {
    learnerLock.hold(learner);
    return all(learner);
  }

  @Override
  public boolean add(Review review) {
    return database
            .insertInto(REVIEWS)
            .set(LEARNER, review.learner().name())
            .set(QUESTION, review.question())
            .set(NUMBER, review.number())
            .set(RATING, review.rating().name())
            .set(REVIEWED_AT, review.at().atOffset(ZoneOffset.UTC))
            .onConflictDoNothing()
            .execute()
        == 1;
  }

  @Override
  public OpenAsking open(Learner learner, String question, int asking) {
    database
        .insertInto(ASKINGS)
        .set(asking(learner, question, asking, false))
        .onConflictDoNothing()
        .execute();
    return opened(learner, question, asking).orElseThrow();
  }

  @Override
  public void showHint(Learner learner, String question, int asking) {
    database
        .insertInto(ASKINGS)
        .set(asking(learner, question, asking, true))
        .onConflict(LEARNER, QUESTION, NUMBER)
        .doUpdate()
        .set(HINT_SHOWN, true)
        .execute();
  }

  @Override
  public Optional<OpenAsking> opened(Learner learner, String question, int asking) {
    return database
        .select(ID, HINT_SHOWN)
        .from(ASKINGS)
        .where(LEARNER.eq(learner.name()), QUESTION.eq(question), NUMBER.eq(asking))
        .fetchOptional(row -> new OpenAsking(row.get(ID), row.get(HINT_SHOWN)));
  }

  @Override
  public void deleteAll(Learner learner) {
    database.deleteFrom(ASKINGS).where(LEARNER.eq(learner.name())).execute();
    database.deleteFrom(REVIEWS).where(LEARNER.eq(learner.name())).execute();
  }

  private static Map<Field<?>, Object> asking(
      Learner learner, String question, int number, boolean hintShown) {
    return Map.of(
        ID, UUID.randomUUID(),
        LEARNER, learner.name(),
        QUESTION, question,
        NUMBER, number,
        HINT_SHOWN, hintShown);
  }
}
