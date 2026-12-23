package com.agentlab.newsdesk.application.digest;

import com.agentlab.newsdesk.domain.digest.DigestQuery;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.message.DigestMessage;
import com.agentlab.newsdesk.domain.message.MessageRecord;
import com.agentlab.newsdesk.domain.message.MessageRecordRepository;
import com.agentlab.newsdesk.domain.message.MessageStarter;
import com.agentlab.newsdesk.domain.message.NewsChannel;
import com.agentlab.newsdesk.domain.message.Posting;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.annotation.PostConstruct;

import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DigestMessageHandler {

  private final DigestHandler digests;
  private final NewsChannel channel;
  private final MessageRecordRepository records;

  public DigestMessageResult post(LocalDate newsDay, MessageStarter startedBy) {
    var run = digests.digest(new DigestQuery(newsDay, null, false)).run();
    return run instanceof DigestRun.Answered answered
        ? new DigestMessageResult.Tried(answered.runId(), post(newsDay, startedBy, answered))
        : new DigestMessageResult.NoDigest(run);
  }

  @PostConstruct
  void endInterrupted() {
    var interrupted = records.endInterrupted();
    if (interrupted > 0) {
      log.warn("{} digest messages may or may not have reached Slack before a stop", interrupted);
    }
  }

  private Posting post(LocalDate newsDay, MessageStarter startedBy, DigestRun.Answered answered) {
    var record =
        new MessageRecord(UUID.randomUUID(), newsDay, channel.id(), startedBy, answered.runId());
    records.begin(record);
    var posting = posted(new DigestMessage(newsDay, answered.digest()));
    try {
      records.end(record.id(), posting);
    } catch (RuntimeException failure) {
      log.error(
          "The digest message of run {} ended {}, which was not recorded",
          answered.runId(),
          posting.status(),
          failure);
    }
    return posting;
  }

  private Posting posted(DigestMessage message) {
    try {
      return channel.post(message);
    } catch (RuntimeException failure) {
      log.error("Posting the digest message of {} failed", message.newsDay(), failure);
      return new Posting.Unknown(failure.toString(), 1);
    }
  }
}
