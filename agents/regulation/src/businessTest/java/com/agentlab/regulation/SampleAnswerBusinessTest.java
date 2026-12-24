package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.api.model.CitationResponse;
import com.agentlab.regulation.test.web.SampleAnswer;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

class SampleAnswerBusinessTest extends BusinessTest {

  SampleAnswerBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAnswerEveryQuestionWithTheSample() {
    // given
    SampleAnswer.toEveryQuestion(SharedWireMock.server());
    ask(QUESTION);

    // when
    var second = ask("May I sell a lantern on Sunday?");

    // then
    assertThat(second.outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(second.answer().claims().getFirst().citations())
        .extracting(CitationResponse::address)
        .containsExactly("lantern:3(1)(a)", "lantern:3(1)(b)");
  }
}
