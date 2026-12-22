package com.agentlab.regulation.infrastructure.db.run;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.lantern;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunId;
import com.agentlab.regulation.RegulationIntegrationTest;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.Citation;
import com.agentlab.regulation.domain.answer.CitedClaim;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.answer.SavedRun;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.domain.answer.SavedRunRepository;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;

import java.util.List;

import org.jooq.DSLContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SavedRunRepositoryIntegrationTest extends RegulationIntegrationTest {

  private static final Question QUESTION = new Question("Why?", List.of());

  @Autowired private SavedRunRepository repository;
  @Autowired private DSLContext database;

  @Test
  void shouldFindNoRunUnderAnUnknownId() {
    // when
    var found = repository.find(new SavedRunId("unknown"));

    // then
    assertThat(found).isEmpty();
  }

  @Test
  void shouldKeepTheOutcomeOfARun() {
    // given
    var run = SavedRun.begun(new SavedRunId("ended"), QUESTION, "v1");
    var citation =
        new Citation(ProvisionAddress.parse("lantern:3(1)(a)"), "Art. 3(1)(a)", "test each one;");
    var outcome =
        new AnswerRun.Answered(
            RunId.random(),
            List.of(new CitedClaim("Test it.", List.of(citation))),
            List.of(lantern()));
    repository.begin(run);
    repository.end(run.id(), outcome);

    // when
    var found = repository.find(run.id());

    // then
    assertThat(found).contains(run.endedWith(outcome));
  }

  @Test
  void shouldDeleteTheEarlierStepsWhenARunBeginsAnew() {
    // given
    var id = new SavedRunId("anew");
    repository.begin(SavedRun.begun(id, QUESTION, "v1"));
    database.execute("INSERT INTO regulation.lg4jthread (thread_name) VALUES ('anew')");
    database.execute(
        """
        INSERT INTO regulation.lg4jcheckpoint (checkpoint_id, thread_id, state_data, state_content_type)
        SELECT gen_random_uuid(), thread_id, '', '' FROM regulation.lg4jthread WHERE thread_name = 'anew'
        """);
    var again = SavedRun.begun(id, QUESTION, "v2");

    // when
    repository.begin(again);

    // then
    assertThat(repository.find(id)).contains(again);
    assertThat(database.fetchCount(database.selectFrom("regulation.lg4jthread"))).isZero();
    assertThat(database.fetchCount(database.selectFrom("regulation.lg4jcheckpoint"))).isZero();
  }
}
