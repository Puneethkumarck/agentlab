package com.agentlab.repodesk.infrastructure.client.slack;

import com.agentlab.repodesk.domain.answer.MentionMark;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.answer.SlackMarkup;
import com.agentlab.repodesk.domain.answer.SlackThread;
import com.agentlab.repodesk.domain.answer.ThreadMessage;
import com.agentlab.repodesk.domain.answer.Writer;
import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.domain.channel.Reaction;
import com.agentlab.repodesk.domain.channel.Reply;
import com.agentlab.repodesk.domain.channel.SlackChannel;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;

import com.slack.api.methods.MethodsClient;
import com.slack.api.methods.request.chat.ChatPostMessageRequest.ChatPostMessageRequestBuilder;
import com.slack.api.methods.request.conversations.ConversationsRepliesRequest.ConversationsRepliesRequestBuilder;
import com.slack.api.methods.response.auth.AuthTestResponse;
import com.slack.api.methods.response.conversations.ConversationsRepliesResponse;
import com.slack.api.model.Message;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SlackChannelAdapter implements SlackChannel {

  static final String WORKING = "hourglass_flowing_sand";
  private static final String READ_THREAD = "conversations.replies";
  private static final int PAGE_SIZE = 200;
  private static final String NO_TEXT = "(a message without text)";
  private static final String ALREADY_THERE = "already_reacted";
  private static final String DELETED = "tombstone";
  private static final String NO_THREAD = "thread_not_found";
  private static final String ALREADY_GONE = "no_reaction";

  private final MethodsClient slack;
  private final SlackCalls calls;
  private final AtomicReference<String> agentId = new AtomicReference<>();

  @Override
  public String agentId() {
    var known = agentId.get();
    if (known != null) {
      return known;
    }
    var asked =
        calls.retried("auth.test", "", () -> slack.authTest(request -> request)).getUserId();
    agentId.set(asked);
    return asked;
  }

  @Override
  public SlackThread threadBefore(MessageRef message) {
    var agent = calls.retried("auth.test", "", () -> slack.authTest(request -> request));
    var earlier = new TreeMap<String, ThreadMessage>();
    var cursor = "";
    do {
      var from = cursor;
      var page =
          calls.retried(
              READ_THREAD,
              "",
              () ->
                  slack.conversationsReplies(
                      request -> page(request, message, from).latest(message.timestamp())));
      page.getMessages().stream()
          .filter(found -> found.getTs().compareTo(message.timestamp()) < 0)
          .forEach(found -> earlier.put(found.getTs(), toDomain(found, agent)));
      cursor = next(page);
    } while (!cursor.isEmpty());
    return new SlackThread(agent.getUserId(), List.copyOf(earlier.values()));
  }

  private boolean isPosted(MessageRef message, String reply) {
    var agent = calls.once("auth.test", "", () -> slack.authTest(request -> request));
    var expected = SlackText.comparable(SlackText.plain(reply, agent.getUserId()));
    var cursor = "";
    do {
      var from = cursor;
      var page =
          calls.once(
              READ_THREAD,
              "",
              () ->
                  slack.conversationsReplies(
                      request -> page(request, message, from).oldest(message.timestamp())));
      if (page.getMessages().stream()
          .filter(found -> found.getTs().compareTo(message.timestamp()) > 0)
          .map(found -> toDomain(found, agent))
          .filter(found -> found.writer().equals(Writer.AGENT))
          .anyMatch(found -> SlackText.comparable(found.text()).equals(expected))) {
        return true;
      }
      cursor = next(page);
    } while (!cursor.isEmpty());
    return false;
  }

  private static ConversationsRepliesRequestBuilder page(
      ConversationsRepliesRequestBuilder request, MessageRef message, String cursor) {
    return request
        .channel(message.channel())
        .ts(message.thread())
        .limit(PAGE_SIZE)
        .cursor(cursor.isEmpty() ? null : cursor);
  }

  private static String next(ConversationsRepliesResponse page) {
    var next = page.getResponseMetadata();
    return next == null ? "" : Objects.requireNonNullElse(next.getNextCursor(), "");
  }

  private static ThreadMessage toDomain(Message message, AuthTestResponse agent) {
    var text =
        SlackText.plain(Objects.requireNonNullElse(message.getText(), ""), agent.getUserId());
    return new ThreadMessage(writer(message, agent), text.isEmpty() ? NO_TEXT : text);
  }

  private static Writer writer(Message message, AuthTestResponse agent) {
    var user = message.getUser();
    var bot = message.getBotId();
    if (agent.getUserId().equals(user) || (bot != null && bot.equals(agent.getBotId()))) {
      return Writer.AGENT;
    }
    return bot != null || user == null ? Writer.APP : Writer.person(user);
  }

  @Override
  public Optional<Question> question(MessageRef message) {
    var page =
        calls.retried(
            READ_THREAD,
            NO_THREAD,
            () ->
                slack.conversationsReplies(request ->
                    page(request, message, "")
                        .oldest(message.timestamp())
                        .latest(message.timestamp())
                        .inclusive(true)));
    return Optional.ofNullable(page.getMessages()).orElse(List.of()).stream()
        .filter(found -> message.timestamp().equals(found.getTs()))
        .filter(found -> !DELETED.equals(found.getSubtype()))
        .findFirst()
        .map(found ->
            Question.of(
                SlackMarkup.plain(Objects.requireNonNullElse(found.getText(), ""), MentionMark::of),
                found.getUser()));
  }

  @Override
  public void showOffer(MessageRef message) {
    react(message, Reaction.OFFER);
  }

  @Override
  public void showWorking(MessageRef message) {
    react(message, WORKING);
  }

  private void react(MessageRef message, String emoji) {
    calls.once(
        "reactions.add",
        ALREADY_THERE,
        () ->
            slack.reactionsAdd(request ->
                request.channel(message.channel()).timestamp(message.timestamp()).name(emoji)));
  }

  @Override
  public void clearWorking(MessageRef message) {
    calls.retried(
        "reactions.remove",
        ALREADY_GONE,
        () ->
            slack.reactionsRemove(request ->
                request.channel(message.channel()).timestamp(message.timestamp()).name(WORKING)));
  }

  @Override
  public void reply(MessageRef message, Reply reply) {
    var text = SlackText.of(reply);
    var attempts = new AtomicInteger();
    try {
      calls.retried(() -> {
        if (attempts.getAndIncrement() > 0 && isPosted(message, text)) {
          return true;
        }
        post(message, text);
        return true;
      });
    } catch (SlackServerException failure) {
      if (!isPosted(message, text)) {
        throw failure;
      }
    }
  }

  @Override
  public void announce(String channel, Reply line) {
    calls.retried(
        "chat.postMessage",
        "",
        () -> slack.chatPostMessage(request -> message(request, channel, SlackText.of(line))));
  }

  private void post(MessageRef message, String text) {
    calls.once(
        "chat.postMessage",
        "",
        () ->
            slack.chatPostMessage(
                request -> message(request, message.channel(), text).threadTs(message.thread())));
  }

  private static ChatPostMessageRequestBuilder message(
      ChatPostMessageRequestBuilder request, String channel, String text) {
    return request.channel(channel).text(text).parse("none").unfurlLinks(false).unfurlMedia(false);
  }
}
