package com.agentlab.newsdesk.application.digest;

import com.agentlab.newsdesk.application.config.NewsChannelProperties;
import com.agentlab.newsdesk.application.controller.ErrorCodes;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.exceptions.DigestStillRunningException;
import com.agentlab.newsdesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayNotCapturedException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayNotReadyException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayTooManyGapsException;
import com.agentlab.newsdesk.domain.message.MessageStarter;
import com.agentlab.newsdesk.domain.message.Posting;
import com.agentlab.newsdesk.domain.message.RequestCounter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DigestCommandHandler {

  private static final String GOES_ON =
      "Ask again in a few minutes; it goes on from where it stopped.";
  private static final String ASK_AGAIN = "Ask again.";
  private static final String OTHER_DAY =
      "Asking again will probably end the same way, so try another day.";

  private final DigestMessageHandler messages;
  private final RecentNewsDays recent;
  private final RequestCounter requests;
  private final NewsChannelProperties properties;
  private final Clock clock;

  public void handle(@Nullable LocalDate requested, Consumer<String> tellPrivately) {
    problemWith(requested)
        .ifPresent(problem -> {
          try {
            tellPrivately.accept(problem);
          } catch (RuntimeException failure) {
            log.warn("The person who typed the command was not told: {}", failure.getMessage());
          }
        });
  }

  private Optional<String> problemWith(@Nullable LocalDate requested) {
    try {
      var today = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
      if (!requests.countUpTo(today, properties.requestsPerDay())) {
        log.warn("Refused command: {} requests on {}", properties.requestsPerDay(), today);
        return Optional.of(
            "The news desk takes "
                + properties.requestsPerDay()
                + " requests a day, and today's are used up. Ask again after midnight UTC.");
      }
      var day = requested == null ? recent.newestReadyBefore(today) : Optional.of(requested);
      return day.isPresent() ? problemWithDay(day.get()) : Optional.of(noDay());
    } catch (RuntimeException failure) {
      log.error("{} Digest command failed", ErrorCodes.INTERNAL_ERROR, failure);
      return Optional.of(
          "Something went wrong ("
              + ErrorCodes.INTERNAL_ERROR
              + "), and no digest was posted. Ask again later.");
    }
  }

  private String noDay() {
    return "None of the last "
        + properties.daysBack()
        + " news days can be asked for yet. Ask again later, or add an earlier day, such as"
        + " `/digest 2026-02-10`.";
  }

  private Optional<String> problemWithDay(LocalDate day) {
    try {
      return switch (messages.post(day, MessageStarter.COMMAND)) {
        case DigestMessageResult.Tried(_, var posting) -> problemWith(posting);
        case DigestMessageResult.NoDigest(var run) -> Optional.of(withoutDigest(day, run));
        case DigestMessageResult.SentBefore _ -> Optional.empty();
      };
    } catch (NewsDayNotCapturedException refused) {
      return refused(refused, "The news of " + day + " was not captured. Try another day.");
    } catch (NewsDayNotReadyException refused) {
      return refused(refused, "The news of " + day + " is not complete yet. Ask again later.");
    } catch (NewsDayTooManyGapsException refused) {
      return refused(
          refused, "Too much of the news of " + day + " is missing for a digest. Try another day.");
    } catch (DigestStillRunningException refused) {
      return refused(
          refused, "The digest of " + day + " is being built already. Ask again in a few minutes.");
    } catch (ModelUnavailableException failure) {
      log.error("{} Model unavailable past the fallback", ErrorCodes.MODEL_UNAVAILABLE, failure);
      return Optional.of(notBuilt(day, ErrorCodes.MODEL_UNAVAILABLE, GOES_ON));
    }
  }

  private static Optional<String> refused(RuntimeException refusal, String reply) {
    log.info("Refused command: {}", refusal.getMessage());
    return Optional.of(reply);
  }

  private static Optional<String> problemWith(Posting posting) {
    return switch (posting) {
      case Posting.Sent _ -> Optional.empty();
      case Posting.Refused _ ->
          Optional.of(
              "The digest is ready, but Slack did not take the message ("
                  + ErrorCodes.SLACK_REFUSED
                  + "). Ask again later.");
      case Posting.Unknown _ ->
          Optional.of(
              "Slack did not say whether it took the message ("
                  + ErrorCodes.SLACK_OUTCOME_UNKNOWN
                  + "). If the digest does not appear in the channel, ask again.");
    };
  }

  private static String withoutDigest(LocalDate day, DigestRun run) {
    var code = ErrorCodes.CODES.of(run.outcome()).orElse(ErrorCodes.INTERNAL_ERROR);
    log.warn("{} Run {} ended {}", code, run.runId(), run.outcome());
    return notBuilt(
        day,
        code,
        switch (run.outcome()) {
          case TIMEOUT -> GOES_ON;
          case GUARD_TRIPPED, MODEL_REFUSED -> OTHER_DAY;
          default -> ASK_AGAIN;
        });
  }

  private static String notBuilt(LocalDate day, String code, String advice) {
    return "The digest of " + day + " could not be built (" + code + "). " + advice;
  }
}
