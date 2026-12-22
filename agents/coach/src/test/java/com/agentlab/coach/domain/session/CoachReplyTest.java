package com.agentlab.coach.domain.session;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;

import java.util.List;

import org.junit.jupiter.api.Test;

class CoachReplyTest {

  @Test
  void shouldSayItselfWhatTheCourseDoesNotCover() {
    // given
    var expected =
        new CoachReply("The course does not cover this: how to sail.", List.of(), "how to sail");

    // when
    var reply = CoachReply.outsideTheCourse("how to sail");

    // then
    assertThat(reply).isEqualTo(expected).returns(RunOutcome.NOT_FOUND, CoachReply::outcome);
  }

  @Test
  void shouldEndTheSentenceOnceWhenTheMissingPartHasAnEndOfItsOwn() {
    // when
    var reply = CoachReply.outsideTheCourse("How do you sail?");

    // then
    assertThat(reply.text()).isEqualTo("The course does not cover this: How do you sail.");
  }

  @Test
  void shouldBeAnsweredWithoutAMissingPart() {
    // when
    var reply = CoachReply.answered("Let the line out slowly.", List.of("launch"));

    // then
    assertThat(reply).returns(RunOutcome.ANSWERED, CoachReply::outcome);
  }
}
