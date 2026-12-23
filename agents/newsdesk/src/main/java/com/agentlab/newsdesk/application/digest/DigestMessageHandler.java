package com.agentlab.newsdesk.application.digest;

import com.agentlab.newsdesk.domain.digest.DigestQuery;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.message.DigestMessage;
import com.agentlab.newsdesk.domain.message.MessageRecord;
import com.agentlab.newsdesk.domain.message.MessageRecordRepository;
import com.agentlab.newsdesk.domain.message.MessageStarter;
import com.agentlab.newsdesk.domain.message.NewsChannel;
import com.agentlab.newsdesk.domain.message.Posting;
import com.agentlab.newsdesk.domain.newsday.FeedGap;
import com.agentlab.platform.run.RunId;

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
    var result = digests.digest(new DigestQuery(newsDay, null, false));
    var gaps = result.gaps().stream().map(FeedGap::feed).toList();
    return switch (result.run()) {
      case DigestRun.Answered answered ->
          post(
              new DigestMessage.Stories(newsDay, answered.digest(), gaps),
              startedBy,
              answered.runId());
      case DigestRun.NotFound notFound ->
          post(new DigestMessage.NoNews(newsDay, gaps), startedBy, notFound.runId());
      case DigestRun.InvalidAnswer invalid -> new DigestMessageResult.NoDigest(invalid);
      case DigestRun.Stopped stopped -> new DigestMessageResult.NoDigest(stopped);
    };
  }

  @PostConstruct
  void endInterrupted() {
    var interrupted = records.endInterrupted();
    if (interrupted > 0) {
      log.warn("{} digest messages may or may not have reached Slack before a stop", interrupted);
    }
  }

  private DigestMessageResult post(DigestMessage message, MessageStarter startedBy, RunId runId) {
    var record =
        new MessageRecord(UUID.randomUUID(), message.newsDay(), channel.id(), startedBy, runId);
    records.begin(record);
    var posting = posted(message);
    try {
      records.end(record.id(), posting);
    } catch (RuntimeException failure) {
      log.error(
          "The digest message of run {} ended {}, which was not recorded",
          runId,
          posting.status(),
          failure);
    }
    return new DigestMessageResult.Tried(runId, posting);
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
