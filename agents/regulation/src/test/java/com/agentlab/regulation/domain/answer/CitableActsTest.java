package com.agentlab.regulation.domain.answer;

import static com.agentlab.regulation.test.fixtures.ActFixtures.details;
import static com.agentlab.regulation.test.fixtures.AnswerFixtures.STEP_OF_THE_ANSWER;
import static com.agentlab.regulation.test.fixtures.AnswerFixtures.claiming;
import static com.agentlab.regulation.test.fixtures.AnswerFixtures.givenTheTestAndTheOtherLaw;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.TEST;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunId;
import com.agentlab.regulation.domain.corpus.ActFormat;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;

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

  @Test
  void shouldWriteThePinpointOfAUsLawWithASectionSign() {
    // given
    var harbour = details("harbour").toBuilder().format(ActFormat.US_PUBLIC_LAW).build();
    var held = new CitableActs(List.of(details("bell"), harbour));

    // when
    var pinpoint = held.pinpoint(ProvisionAddress.parse("harbour:4(a)(1)"));

    // then
    assertThat(pinpoint).isEqualTo("The harbour act § 4(a)(1)");
  }
}
