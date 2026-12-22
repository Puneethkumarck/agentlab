package com.agentlab.regulation.domain.answer;

import static com.agentlab.regulation.test.fixtures.ActFixtures.details;
import static com.agentlab.regulation.test.fixtures.AnswerFixtures.STEP_OF_THE_ANSWER;
import static com.agentlab.regulation.test.fixtures.AnswerFixtures.claiming;
import static com.agentlab.regulation.test.fixtures.AnswerFixtures.givenTheTestAndTheOtherLaw;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.TEST;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunId;

import java.util.List;

import org.junit.jupiter.api.Test;

class CitableActsTest {

  private final CitableActs acts = new CitableActs(List.of(details("bell"), details("lantern")));

  @Test
  void shouldWriteEachCitationOnceAndNameOnlyTheActsCited() {
    // given
    var id = RunId.random();
    var answer = claiming(" Tested. ", "lantern:3(1)(a)", " lantern:3(1)(a)");

    // when
    var answered = acts.answered(id, answer, givenTheTestAndTheOtherLaw(), STEP_OF_THE_ANSWER);

    // then
    var citation = new Citation(TEST.address(), "The lantern act Art. 3(1)(a)", TEST.text());
    assertThat(answered)
        .isEqualTo(
            new AnswerRun.Answered(
                id,
                List.of(new CitedClaim("Tested.", List.of(citation))),
                List.of(details("lantern"))));
  }
}
