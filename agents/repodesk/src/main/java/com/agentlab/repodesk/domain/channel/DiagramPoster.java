package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.Diagram;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DiagramPoster {

  private final SlackChannel channel;
  private final DiagramDrawer drawer;
  private final WorkGate gate;
  private final ChannelTelemetry telemetry;

  public void follow(MessageRef message, AnswerRun run) {
    if (run instanceof AnswerRun.Answered(_, var answer) && answer.diagram() != null) {
      post(message, answer.diagram());
    }
  }

  private void post(MessageRef message, Diagram diagram) {
    try {
      gate.requireOpen();
      channel.addPicture(message, drawer.png(diagram), diagram.asText());
      telemetry.picture(true);
    } catch (RuntimeException | LinkageError | InternalError failure) {
      log.warn(
          "The answer has no picture channel={} message={} reason={}",
          message.channel(),
          message.timestamp(),
          reason(failure));
      if (!gate.isClosed()) {
        telemetry.picture(false);
      }
    }
  }

  private static String reason(Throwable failure) {
    return switch (failure) {
      case SlackClientException refused -> refused.getMessage();
      case SlackServerException unavailable -> unavailable.getMessage();
      default -> failure.getClass().getSimpleName();
    };
  }
}
