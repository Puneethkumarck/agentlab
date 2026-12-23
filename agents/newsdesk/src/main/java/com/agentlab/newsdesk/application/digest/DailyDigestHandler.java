package com.agentlab.newsdesk.application.digest;

import com.agentlab.newsdesk.application.config.DailyDigestProperties;
import com.agentlab.newsdesk.application.controller.ErrorCodes;
import com.agentlab.newsdesk.domain.exceptions.CorpusUnreadableException;
import com.agentlab.newsdesk.domain.exceptions.DigestStillRunningException;
import com.agentlab.newsdesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayNotCapturedException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayNotReadyException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayTooManyGapsException;
import com.agentlab.newsdesk.domain.message.DailyAttempts;
import com.agentlab.newsdesk.domain.message.DigestMessage;
import com.agentlab.newsdesk.domain.message.MessageRecordRepository;
import com.agentlab.newsdesk.domain.message.MessageStarter;
import com.agentlab.newsdesk.domain.message.NewsChannel;
import com.agentlab.newsdesk.domain.message.Posting;
import com.agentlab.newsdesk.domain.newsday.FeedGap;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.function.Supplier;

import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DailyDigestHandler {

  private final DigestMessageHandler messages;
  private final MessageRecordRepository records;
  private final DailyAttempts attempts;
  private final RecentNewsDays recent;
  private final NewsDayProvider newsDays;
  private final NewsChannel channel;
  private final DailyDigestProperties properties;
  private final Clock clock;

  public void sendNext() {
    var now = clock.instant().atOffset(ZoneOffset.UTC);
    if (!channel.isSetUp() || now.toLocalTime().isBefore(properties.notBefore())) {
      return;
    }
    for (var day : recent.before(now.toLocalDate())) {
      if (isOpen(day) && isTried(day)) {
        return;
      }
    }
  }

  private boolean isOpen(LocalDate day) {
    return !records.isSent(day) && attempts.of(day) < properties.maxAttempts();
  }

  private boolean isTried(LocalDate day) {
    try {
      return switch (newsDays.newsDay(day)) {
        case NewsDayState.Complete _, NewsDayState.Partial _ -> {
          attempt(
              day, () -> messages.post(day, MessageStarter.JOB), new DigestMessage.GivenUp(day));
          yield true;
        }
        case NewsDayState.TooManyGaps tooMany -> {
          var feeds = tooMany.gaps().stream().map(FeedGap::feed).toList();
          var line = new DigestMessage.TooManyGaps(day, feeds);
          attempt(day, () -> messages.postLine(line, MessageStarter.JOB), line);
          yield true;
        }
        case NewsDayState.NotCaptured _, NewsDayState.NotReady _ -> false;
      };
    } catch (CorpusUnreadableException unreadable) {
      log.warn("No daily message of {} yet: {}", day, unreadable.getMessage());
      return false;
    }
  }

  private void attempt(
      LocalDate day, Supplier<DigestMessageResult> message, DigestMessage lastLine) {
    if (!isFailed(day, message)) {
      return;
    }
    var failed = attempts.count(day);
    log.warn("Attempt {} of {} at {} failed", failed, properties.maxAttempts(), day);
    if (failed >= properties.maxAttempts()) {
      log.error("Gave up on the daily message of {}", day);
      messages.postLine(lastLine, MessageStarter.JOB);
    }
  }

  private static boolean isFailed(LocalDate day, Supplier<DigestMessageResult> message) {
    try {
      return switch (message.get()) {
        case DigestMessageResult.Tried(_, var posting) -> posting instanceof Posting.Refused;
        case DigestMessageResult.NoDigest(var run) -> {
          log.error(
              "{} No daily message of {}: run {} ended {}",
              ErrorCodes.CODES.of(run.outcome()).orElse(ErrorCodes.INTERNAL_ERROR),
              day,
              run.runId(),
              run.outcome());
          yield true;
        }
        case DigestMessageResult.SentBefore _ -> {
          log.info("No daily message of {}: somebody just asked for it", day);
          yield false;
        }
      };
    } catch (DigestStillRunningException
        | CorpusUnreadableException
        | NewsDayNotCapturedException
        | NewsDayNotReadyException
        | NewsDayTooManyGapsException later) {
      log.info("No daily message of {} yet: {}", day, later.getMessage());
      return false;
    } catch (ModelUnavailableException failure) {
      log.error("{} No daily message of {}", ErrorCodes.MODEL_UNAVAILABLE, day, failure);
      return true;
    } catch (RuntimeException failure) {
      log.error("{} No daily message of {}", ErrorCodes.INTERNAL_ERROR, day, failure);
      return true;
    }
  }
}
