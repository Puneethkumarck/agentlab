package com.agentlab.repodesk.infrastructure.client.slack;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.slack.SlackRefusedException;
import com.agentlab.platform.slack.SlackUnavailableException;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;

import lombok.NoArgsConstructor;

import java.util.function.Supplier;

@NoArgsConstructor(access = PRIVATE)
final class SlackFailures {

  static void translate(Runnable call) {
    translated(() -> {
      call.run();
      return true;
    });
  }

  static <T> T translated(Supplier<T> call) {
    try {
      return call.get();
    } catch (SlackRefusedException refused) {
      throw SlackClientException.refused(refused.method(), refused.reason());
    } catch (SlackUnavailableException unavailable) {
      throw toDomain(unavailable);
    }
  }

  private static SlackServerException toDomain(SlackUnavailableException unavailable) {
    var cause = unavailable.getCause();
    return cause == null
        ? SlackServerException.of(unavailable.method(), unavailable.reason())
        : SlackServerException.of(unavailable.method(), cause);
  }
}
