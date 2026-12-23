package com.agentlab.repodesk.infrastructure.client.slack;

import static com.agentlab.repodesk.infrastructure.client.slack.SlackFailures.translate;
import static com.agentlab.repodesk.infrastructure.client.slack.SlackFailures.translated;

import com.agentlab.platform.slack.SlackCalls;
import com.agentlab.platform.slack.SlackRefusedException;
import com.agentlab.platform.slack.SlackUnavailableException;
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

import com.slack.api.methods.MethodsClient;
import com.slack.api.methods.request.chat.ChatPostMessageRequest.ChatPostMessageRequestBuilder;
import com.slack.api.methods.request.conversations.ConversationsRepliesRequest.ConversationsRepliesRequestBuilder;
import com.slack.api.methods.request.files.FilesCompleteUploadExternalRequest.FileDetails;
import com.slack.api.methods.response.auth.AuthTestResponse;
import com.slack.api.methods.response.conversations.ConversationsRepliesResponse;
import com.slack.api.model.Message;
import com.slack.api.model.block.LayoutBlock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SlackChannelAdapter implements SlackChannel {

  static final String WORKING = "hourglass_flowing_sand";
  private static final String READ_THREAD = "conversations.replies";
  private static final String GET_UPLOAD_PLACE = "files.getUploadURLExternal";
  private static final String PICTURE = "diagram.png";
  private static final String TITLE = "Diagram";
  private static final int PAGE_SIZE = 200;
  private static final String NO_TEXT = "(a message without text)";
  private static final String ALREADY_THERE = "already_reacted";
  private static final String DELETED = "tombstone";
  private static final String NO_THREAD = "thread_not_found";
  private static final String ALREADY_GONE = "no_reaction";

  private final MethodsClient slack;
  private final SlackCalls calls;
  private final AtomicReference<String> agentId = new AtomicReference<>();
  private final AtomicReference<String> workspace = new AtomicReference<>();

  @Override
  public String agentId() {
    return translated(() -> askedAgentId());
  }

  private String askedAgentId() {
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
    return translated(() -> readThreadBefore(message));
  }

  private SlackThread readThreadBefore(MessageRef message) {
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
          .filter(found -> !isPicture(found, agent))
          .forEach(found -> earlier.put(found.getTs(), toDomain(found, agent)));
      cursor = next(page);
    } while (!cursor.isEmpty());
    return new SlackThread(agent.getUserId(), List.copyOf(earlier.values()));
  }

  @Override
  public List<String> ownRepliesAfter(MessageRef message) {
    return translated(() -> findOwnRepliesAfter(message));
  }

  private List<String> findOwnRepliesAfter(MessageRef message) {
    return calls.retried(() -> ownMessagesAfter(message, NO_THREAD)).stream()
        .map(Message::getTs)
        .sorted()
        .toList();
  }

  private Optional<String> posted(MessageRef message, String reply) {
    var agentId = askedAgentId();
    var expected = SlackText.comparable(SlackText.plain(reply, agentId));
    return ownMessagesAfter(message, "").stream()
        .filter(found ->
            SlackText.comparable(
                    SlackText.plain(Objects.requireNonNullElse(found.getText(), ""), agentId))
                .equals(expected))
        .map(Message::getTs)
        .findFirst();
  }

  private List<Message> ownMessagesAfter(MessageRef message, String harmless) {
    var agent = calls.once("auth.test", "", () -> slack.authTest(request -> request));
    var own = new ArrayList<Message>();
    var cursor = "";
    do {
      var from = cursor;
      var page =
          calls.once(
              READ_THREAD,
              harmless,
              () ->
                  slack.conversationsReplies(
                      request -> page(request, message, from).oldest(message.timestamp())));
      Optional.ofNullable(page.getMessages()).orElse(List.of()).stream()
          .filter(found -> found.getTs().compareTo(message.timestamp()) > 0)
          .filter(found -> writer(found, agent).equals(Writer.AGENT))
          .filter(found -> !isPicture(found, agent))
          .forEach(own::add);
      cursor = next(page);
    } while (!cursor.isEmpty());
    return own;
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

  private static boolean isPicture(Message message, AuthTestResponse agent) {
    var files = message.getFiles();
    return files != null && !files.isEmpty() && writer(message, agent).equals(Writer.AGENT);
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
    return translated(() -> readQuestion(message));
  }

  private Optional<Question> readQuestion(MessageRef message) {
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
    translate(() -> react(message, Reaction.OFFER));
  }

  @Override
  public void showWorking(MessageRef message) {
    translate(() -> react(message, WORKING));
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
    translate(() -> removeWorking(message));
  }

  private void removeWorking(MessageRef message) {
    calls.retried(
        "reactions.remove",
        ALREADY_GONE,
        () ->
            slack.reactionsRemove(request ->
                request.channel(message.channel()).timestamp(message.timestamp()).name(WORKING)));
  }

  @Override
  public String reply(MessageRef message, Reply reply) {
    return translated(() -> postReply(message, reply));
  }

  private String postReply(MessageRef message, Reply reply) {
    var text = SlackText.of(reply);
    var blocks = SlackBlocks.of(reply);
    var attempts = new AtomicInteger();
    try {
      return calls.retried(() -> {
        var earlier =
            attempts.getAndIncrement() > 0 ? posted(message, text) : Optional.<String>empty();
        return earlier.orElseGet(() -> post(message, text, blocks));
      });
    } catch (SlackUnavailableException failure) {
      return posted(message, text).orElseThrow(() -> failure);
    }
  }

  @Override
  public void addPicture(MessageRef message, byte[] png, String description) {
    translate(() -> upload(message, png, description));
  }

  private void upload(MessageRef message, byte[] png, String description) {
    var place =
        calls.once(
            GET_UPLOAD_PLACE,
            "",
            () ->
                slack.filesGetUploadURLExternal(
                    request -> request.filename(PICTURE).length(png.length).altTxt(description)));
    calls.upload(place.getUploadUrl(), png);
    calls.once(
        "files.completeUploadExternal",
        "",
        () ->
            slack.filesCompleteUploadExternal(request ->
                request
                    .files(
                        List.of(FileDetails.builder().id(place.getFileId()).title(TITLE).build()))
                    .channelId(message.channel())
                    .threadTs(message.thread())));
  }

  @Override
  public String link(String channel, String thread, String reply) {
    return translated(() -> linkTo(channel, thread, reply));
  }

  private String linkTo(String channel, String thread, String reply) {
    return "%sarchives/%s/p%s?thread_ts=%s&cid=%s"
        .formatted(workspace(), channel, reply.replace(".", ""), thread, channel);
  }

  private String workspace() {
    var known = workspace.get();
    if (known != null) {
      return known;
    }
    var asked = calls.retried("auth.test", "", () -> slack.authTest(request -> request)).getUrl();
    workspace.set(asked);
    return asked;
  }

  @Override
  public void announce(String channel, Reply line) {
    translate(() -> postLine(channel, line));
  }

  private void postLine(String channel, Reply line) {
    calls.retried(
        "chat.postMessage",
        "",
        () -> slack.chatPostMessage(request -> message(request, channel, SlackText.of(line))));
  }

  private String post(MessageRef message, String text, List<LayoutBlock> blocks) {
    if (blocks.isEmpty()) {
      return send(message, text, null);
    }
    try {
      return send(message, text, blocks);
    } catch (SlackRefusedException refused) {
      if (!refused.isSaidBySlack()) {
        throw refused;
      }
      var reply = send(message, text, null);
      log.warn("The answer was posted without its table: {}", refused.getMessage());
      return reply;
    }
  }

  private String send(MessageRef message, String text, @Nullable List<LayoutBlock> blocks) {
    return calls
        .once(
            "chat.postMessage",
            "",
            () ->
                slack.chatPostMessage(request ->
                    message(request, message.channel(), text)
                        .blocks(blocks)
                        .threadTs(message.thread())))
        .getTs();
  }

  private static ChatPostMessageRequestBuilder message(
      ChatPostMessageRequestBuilder request, String channel, String text) {
    return request.channel(channel).text(text).parse("none").unfurlLinks(false).unfurlMedia(false);
  }
}
