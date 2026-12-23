package com.agentlab.newsdesk.application.digest;

import com.agentlab.newsdesk.application.controller.ErrorCodes;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.exceptions.DigestStillRunningException;
import com.agentlab.newsdesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayNotCapturedException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayNotReadyException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayTooManyGapsException;
import com.agentlab.newsdesk.domain.message.MessageStarter;
import com.agentlab.newsdesk.domain.message.Posting;
import com.agentlab.platform.run.RunId;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.util.Optional;
import java.util.function.Consumer;

import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DigestCommandHandler {

  private final DigestMessageHandler messages;

  public void handle(LocalDate day, Consumer<String> tellPrivately) {
    problemWith(day)
        .ifPresent(problem -> {
          try {
            tellPrivately.accept(problem);
          } catch (RuntimeException failure) {
            log.warn("The person who asked for {} was not told: {}", day, failure.getMessage());
          }
        });
  }

  private Optional<String> problemWith(LocalDate day) {
    try {
      return switch (messages.post(day, MessageStarter.COMMAND)) {
        case DigestMessageResult.Tried(var runId, var posting) -> problemWith(runId, posting);
        case DigestMessageResult.NoDigest(var run) -> Optional.of(withoutDigest(day, run));
      };
    } catch (NewsDayNotCapturedException
        | NewsDayNotReadyException
        | NewsDayTooManyGapsException
        | DigestStillRunningException refused) {
      log.info("Refused command: {}", refused.getMessage());
      return Optional.of(refused.getMessage() + ".");
    } catch (ModelUnavailableException failure) {
      log.error("{} Model unavailable past the fallback", ErrorCodes.MODEL_UNAVAILABLE, failure);
      return Optional.of(notBuilt(day, ErrorCodes.MODEL_UNAVAILABLE));
    } catch (RuntimeException failure) {
      log.error("{} Digest command failed", ErrorCodes.INTERNAL_ERROR, failure);
      return Optional.of(
          "Something went wrong with the digest of "
              + day
              + " ("
              + ErrorCodes.INTERNAL_ERROR
              + "), and it was not posted. Ask again later.");
    }
  }

  private static Optional<String> problemWith(RunId runId, Posting posting) {
    return switch (posting) {
      case Posting.Sent _ -> Optional.empty();
      case Posting.Refused(var reason, _) -> {
        log.error("{} Digest message of run {}: {}", ErrorCodes.SLACK_REFUSED, runId, reason);
        yield Optional.of(
            "The digest is ready, but Slack did not take the message ("
                + ErrorCodes.SLACK_REFUSED
                + "). Ask again later.");
      }
      case Posting.Unknown(var reason, _) -> {
        log.error(
            "{} The outcome of the digest message of run {} is unknown, and it is not sent again: {}",
            ErrorCodes.SLACK_OUTCOME_UNKNOWN,
            runId,
            reason);
        yield Optional.of(
            "Slack did not say whether it took the message ("
                + ErrorCodes.SLACK_OUTCOME_UNKNOWN
                + "). If the digest does not appear in the channel, ask again.");
      }
    };
  }

  private static String withoutDigest(LocalDate day, DigestRun run) {
    if (run instanceof DigestRun.NotFound) {
      return "There was no news in scope on " + day + ".";
    }
    var code = ErrorCodes.CODES.of(run.outcome()).orElse(ErrorCodes.INTERNAL_ERROR);
    log.warn("{} Run {} ended {}", code, run.runId(), run.outcome());
    return notBuilt(day, code);
  }

  private static String notBuilt(LocalDate day, String code) {
    return "The digest of " + day + " could not be built (" + code + "). Ask again later.";
  }
}
