package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.RECORD_CITED;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.TEST_CITED;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.answered;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.test.web.SampleAnswer;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

class SampleAnswerBusinessTest extends BusinessTest {

  SampleAnswerBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAnswerASecondQuestionWithTheSampleToo() {
    // given
    SampleAnswer.toEveryQuestion(SharedWireMock.server());
    ask(QUESTION);

    // when
    var second = ask("May I sell a lantern on Sunday?");

    // then
    assertThat(second).isEqualTo(answered(second.runId(), TEST_CITED, RECORD_CITED));
  }
}
