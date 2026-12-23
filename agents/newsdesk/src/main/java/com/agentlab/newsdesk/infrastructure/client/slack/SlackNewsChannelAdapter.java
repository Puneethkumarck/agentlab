package com.agentlab.newsdesk.infrastructure.client.slack;

import com.agentlab.newsdesk.application.config.NewsChannelProperties;
import com.agentlab.newsdesk.domain.message.DigestMessage;
import com.agentlab.newsdesk.domain.message.NewsChannel;
import com.agentlab.newsdesk.domain.message.Posting;
import com.agentlab.platform.slack.SlackCalls;
import com.agentlab.platform.slack.SlackProperties;
import com.agentlab.platform.slack.SlackRefusedException;
import com.agentlab.platform.slack.SlackUnavailableException;

import com.slack.api.methods.MethodsClient;
import lombok.RequiredArgsConstructor;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SlackNewsChannelAdapter implements NewsChannel {

  private static final String POST_MESSAGE = "chat.postMessage";

  private final MethodsClient slack;
  private final SlackCalls calls;
  private final NewsChannelProperties properties;
  private final SlackProperties slackProperties;

  @Override
  public String id() {
    return properties.channel();
  }

  @Override
  public boolean isSetUp() {
    return !properties.isMissing() && slackProperties.hasTokens();
  }

  @Override
  public Posting post(DigestMessage message) {
    var text = DigestBlocks.title(message);
    var blocks = DigestBlocks.of(message);
    var attempts = new AtomicInteger();
    try {
      var posted =
          calls.retriedWhenNotTaken(
              POST_MESSAGE,
              "",
              () -> {
                attempts.incrementAndGet();
                return slack.chatPostMessage(request ->
                    request
                        .channel(id())
                        .text(text)
                        .blocks(blocks)
                        .parse("none")
                        .unfurlLinks(false)
                        .unfurlMedia(false));
              });
      return new Posting.Sent(posted.getTs(), attempts.get());
    } catch (SlackRefusedException refused) {
      return new Posting.Refused(refused.getMessage(), attempts.get());
    } catch (SlackUnavailableException failure) {
      return failure.isNotTaken()
          ? new Posting.Refused(failure.getMessage(), attempts.get())
          : new Posting.Unknown(failure.getMessage(), attempts.get());
    }
  }
}
