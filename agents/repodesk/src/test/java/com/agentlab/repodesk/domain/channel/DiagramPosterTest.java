package com.agentlab.repodesk.domain.channel;

import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.DIAGRAM;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import com.agentlab.platform.run.RunId;
import com.agentlab.repodesk.domain.answer.Answer;
import com.agentlab.repodesk.domain.answer.AnswerKind;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.exceptions.AgentStoppingException;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
class DiagramPosterTest {

  private static final MessageRef MESSAGE = new MessageRef("C1", "1.1", "1.1");
  private static final byte[] PNG = {1, 2, 3};
  private static final AnswerRun WITHOUT_DIAGRAM =
      new AnswerRun.Answered(
          RunId.random(),
          new Answer(AnswerKind.EXPLANATION, "Plain", "Details", null, null, List.of()));
  private static final AnswerRun WITH_DIAGRAM =
      new AnswerRun.Answered(
          RunId.random(),
          new Answer(AnswerKind.EXPLANATION, "Plain", "Details", null, DIAGRAM, List.of()));

  @Mock private SlackChannel channel;
  @Mock private DiagramDrawer drawer;
  @Mock private WorkGate gate;
  @Mock private ChannelTelemetry telemetry;
  @InjectMocks private DiagramPoster poster;

  @Test
  void shouldPostNothingForAnAnswerWithoutADiagram() {
    // when
    poster.follow(MESSAGE, WITHOUT_DIAGRAM);

    // then
    then(channel).shouldHaveNoInteractions();
    then(drawer).shouldHaveNoInteractions();
    then(telemetry).shouldHaveNoInteractions();
  }

  @Test
  void shouldLogThatJavaCannotDraw(CapturedOutput output) {
    // given
    given(drawer.png(DIAGRAM)).willThrow(new NoClassDefFoundError("java.awt.Font"));

    // when
    poster.follow(MESSAGE, WITH_DIAGRAM);

    // then
    assertThat(output).contains("reason=NoClassDefFoundError");
    then(channel).shouldHaveNoInteractions();
  }

  @Test
  void shouldLogWhySlackRefusedThePictureWithoutItsWords(CapturedOutput output) {
    // given
    given(drawer.png(DIAGRAM)).willReturn(PNG);
    willThrow(SlackClientException.refused("files.getUploadURLExternal", "missing_scope"))
        .given(channel)
        .addPicture(MESSAGE, PNG, DIAGRAM.asText());

    // when
    poster.follow(MESSAGE, WITH_DIAGRAM);

    // then
    assertThat(output)
        .contains("The answer has no picture channel=C1 message=1.1", "missing_scope")
        .doesNotContain("Opus", "works");
    then(telemetry).should().picture(false);
  }

  @Test
  void shouldReportAPostedPicture() {
    // given
    given(drawer.png(DIAGRAM)).willReturn(PNG);

    // when
    poster.follow(MESSAGE, WITH_DIAGRAM);

    // then
    then(channel).should().addPicture(MESSAGE, PNG, DIAGRAM.asText());
    then(telemetry).should().picture(true);
  }

  @Test
  void shouldNotCountAPictureAsFailedWhenTheAgentStops() {
    // given
    willThrow(AgentStoppingException.now()).given(gate).requireOpen();
    given(gate.isClosed()).willReturn(true);

    // when
    poster.follow(MESSAGE, WITH_DIAGRAM);

    // then
    then(channel).shouldHaveNoInteractions();
    then(telemetry).shouldHaveNoInteractions();
  }
}
