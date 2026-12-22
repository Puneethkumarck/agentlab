package com.agentlab.coach.infrastructure.db.episode;

import static com.agentlab.coach.test.fixtures.EpisodeFixtures.GUSTS;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.between;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.episode;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.pointingAt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.coach.application.memory.MemoryHandler;
import com.agentlab.coach.domain.episode.RecallQuery;
import com.agentlab.coach.domain.session.Learner;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

class EpisodeRepositoryAdapterIntegrationTest extends EpisodeIntegrationTest {

  private static final RecallQuery GUST = new RecallQuery("gust");

  @Autowired private MemoryHandler memories;
  @Autowired private TransactionTemplate transactions;

  private final Learner learner = new Learner("learner-" + UUID.randomUUID());
  private final Learner other = new Learner("other-" + UUID.randomUUID());

  @Test
  void shouldGiveTheNewestEpisodeAsItWasStored() {
    // given
    add(learner, "An old one", pointingAt(1));
    var newest = add(learner, GUSTS, pointingAt(2));
    add(other, "Somebody else's", pointingAt(3));

    // when
    var found = episodes.newest(learner);

    // then
    assertThat(found).contains(newest);
  }

  @Test
  void shouldFindNothingForALearnerWithoutEpisodes() {
    // when
    var found = episodes.search(learner, GUST, pointingAt(1));

    // then
    assertThat(found).isEmpty();
    assertThat(episodes.newest(learner)).isEmpty();
  }

  @Test
  void shouldRankByMeaningAndByWordsInOneList() {
    // given
    var nearest = add(learner, "nothing in common", pointingAt(1));
    var both = add(learner, "a gust on the line", between(1, 2, 0.2f));
    var words = add(learner, "gust after gust", pointingAt(3));
    var neither = add(learner, "a tree", between(1, 2, 0.6f));

    // when
    var found = episodes.search(learner, GUST, pointingAt(1));

    // then
    assertThat(found).containsExactly(both, words, nearest, neither);
  }

  @Test
  void shouldKeepTheEpisodesOfTwoLearnersApart() {
    // given
    var own = add(learner, "a gust", pointingAt(2));
    add(other, "a gust", pointingAt(1));

    // when
    var found = episodes.search(learner, GUST, pointingAt(1));

    // then
    assertThat(found).containsExactly(own);
  }

  @Test
  void shouldGiveTheFiveBest() {
    // given
    var added =
        IntStream.rangeClosed(1, 7)
            .mapToObj(number -> add(learner, "a tree", between(1, 2, number / 10f)))
            .toList();

    // when
    var found = episodes.search(learner, GUST, pointingAt(1));

    // then
    assertThat(found).isEqualTo(added.subList(0, 5));
  }

  @Test
  void shouldKeepTheFirstOfTwoEpisodesAndAskForNoMore() {
    // given
    var first = add(learner, "a gust", pointingAt(1));

    // when
    var added =
        episodes.add(learner, first.toBuilder().hard("another").build(), "another", pointingAt(1));

    // then
    assertThat(added).isFalse();
    assertThat(episodes.newest(learner)).contains(first);
    assertThat(sessions.takeWithoutEpisode(learner)).isEmpty();
  }

  @Test
  void shouldStoreNoEpisodeOfALearnerWhoIsBeingDeleted() {
    // given
    var session = closedSession(learner);
    var episode = episode(session.id(), session.closedAt());
    var added = new CompletableFuture<Boolean>();
    try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
      // when
      var beforeTheDeletionEnds =
          transactions.execute(status -> {
            memories.deleteEverything(learner);
            threads.submit(
                () -> added.complete(episodes.add(learner, episode, "a gust", pointingAt(1))));
            return catchThrowable(() -> added.get(500, TimeUnit.MILLISECONDS));
          });

      // then
      assertThat(beforeTheDeletionEnds).isInstanceOf(TimeoutException.class);
    }
    assertThat(added).isCompletedWithValue(false);
  }

  @Test
  void shouldForgetTheEpisodesOfADeletedLearner() {
    // given
    add(learner, "a gust", pointingAt(1));
    var kept = add(other, "a gust", pointingAt(1));

    // when
    memories.deleteEverything(learner);

    // then
    assertThat(episodes.newest(learner)).isEmpty();
    assertThat(episodes.newest(other)).contains(kept);
  }
}
