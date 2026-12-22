package com.agentlab.regulation.application.controller.mapper;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.CLAIM;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.TEST_CITED;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.answered;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.ended;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.lantern;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.regulation.api.model.AskQuestionRequest;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.Citation;
import com.agentlab.regulation.domain.answer.CitedClaim;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class QuestionMapperTest {

  private final RunId id = RunId.random();
  private final QuestionMapper mapper = Mappers.getMapper(QuestionMapper.class);

  @Test
  void shouldUseEveryActWhenTheRequestNamesNone() {
    // when
    var question = mapper.toDomain(new AskQuestionRequest("Why?", null, null));

    // then
    assertThat(question).isEqualTo(new Question("Why?", List.of()));
  }

  @Test
  void shouldReadTheIdOfASavedRun() {
    // when
    var id = mapper.toSavedRunId("my-run");

    // then
    assertThat(id).isEqualTo(new SavedRunId("my-run"));
  }

  @Test
  void shouldLeaveOutAnIdThatWasNotSent() {
    // when
    var id = mapper.toSavedRunId(null);

    // then
    assertThat(id).isNull();
  }

  @Test
  void shouldGiveAnAnswerWithItsCitationsActsAndNotice() {
    // given
    var citation =
        new Citation(
            ProvisionAddress.parse(TEST_CITED.address()), TEST_CITED.pinpoint(), TEST_CITED.text());
    var claims = List.of(new CitedClaim(CLAIM, List.of(citation)));

    // when
    var response = mapper.toResponse(new AnswerRun.Answered(id, claims, List.of(lantern())));

    // then
    assertThat(response).isEqualTo(answered(id.value(), TEST_CITED));
  }

  @Test
  void shouldNameWhatWasNotFound() {
    // when
    var response = mapper.toResponse(new AnswerRun.NotFound(id, "the fine", "the Bell Act"));

    // then
    assertThat(response)
        .isEqualTo(
            ended(id.value(), RunOutcome.NOT_FOUND, "AGL-REG-0005").toBuilder()
                .missingPart("the fine")
                .outsideAct("the Bell Act")
                .build());
  }

  @Test
  void shouldGiveAStoppedRunItsCodeAndNothingElse() {
    // when
    var response = mapper.toResponse(new AnswerRun.Stopped(id, RunOutcome.TIMEOUT));

    // then
    assertThat(response).isEqualTo(ended(id.value(), RunOutcome.TIMEOUT, "AGL-REG-0008"));
  }
}
