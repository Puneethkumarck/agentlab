package com.agentlab.platform.slack.test;

import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.awaitility.Awaitility.await;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.extension.ResponseDefinitionTransformerV2;
import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.http.Request;
import com.github.tomakehurst.wiremock.http.ResponseDefinition;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import tools.jackson.databind.json.JsonMapper;

import java.net.URLDecoder;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

public final class StandInSlack implements AutoCloseable {

  public static final String APP_TOKEN = "xapp-1-stand-in-app-token";
  public static final String BOT_TOKEN = "xoxb-stand-in-bot-token";
  public static final String OPEN_CONNECTION = "apps.connections.open";
  public static final String ADD_REACTION = "reactions.add";
  public static final String REMOVE_REACTION = "reactions.remove";
  public static final String POST_MESSAGE = "chat.postMessage";

  public static final String GET_UPLOAD_PLACE = "files.getUploadURLExternal";
  public static final String COMPLETE_UPLOAD = "files.completeUploadExternal";
  public static final String UPLOAD = "upload";
  public static final String PRIVATE_REPLY = "private-reply";
  public static final String ASKING_USER = "U0ASKING1";

  public static final String READ_THREAD = "conversations.replies";
  public static final String WHO_AM_I = "auth.test";
  public static final String AGENT_USER = "U0LAN0Z89";
  public static final String AGENT_BOT = "B0AGENT01";

  private static final String API = "/api/";
  private static final String FILE = "F0PICTURE";
  private static final String OK = "{\"ok\":true}";
  private static final String FAILED = "{\"ok\":false,\"error\":\"internal_error\"}";
  private static final Map<String, String> NO_LINKS_OF_ITS_OWN =
      Map.of("parse", "none", "unfurl_links", "0", "unfurl_media", "0");
  private static final Duration PATIENCE = Duration.ofSeconds(15);
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final List<SlackAction> actions = new CopyOnWriteArrayList<>();
  private final List<byte[]> pictures = new CopyOnWriteArrayList<>();
  private final AtomicReference<String> description = new AtomicReference<>("");
  private final List<String> blocks = new CopyOnWriteArrayList<>();
  private final Map<String, Refusal> refusals = new ConcurrentHashMap<>();
  private final Set<String> dropped = ConcurrentHashMap.newKeySet();
  private final Set<String> lost = ConcurrentHashMap.newKeySet();
  private final Set<String> lostAfterFailures = ConcurrentHashMap.newKeySet();
  private final Map<String, List<String>> posted = new ConcurrentHashMap<>();
  private final Map<String, CountDownLatch> heldThreads = new ConcurrentHashMap<>();
  private final Map<String, List<String>> threads = new ConcurrentHashMap<>();
  private final Set<String> waiting = ConcurrentHashMap.newKeySet();
  private final AtomicInteger threadPages = new AtomicInteger();
  private final AtomicInteger envelopes = new AtomicInteger();
  private final AtomicInteger sent = new AtomicInteger();
  private final AtomicInteger replies = new AtomicInteger();
  private final AtomicReference<CountDownLatch> nextCall =
      new AtomicReference<>(new CountDownLatch(0));
  private final SlackSocketServer socket = new SlackSocketServer(this::acknowledged);
  private final WireMockServer api =
      new WireMockServer(options().dynamicPort().bindAddress("127.0.0.1").extensions(new WebApi()));

  private record Refusal(int status, String body, int times, String retryAfter) {

    private Refusal(int status, String body) {
      this(status, body, 1, "");
    }

    private @Nullable Refusal afterOneMore() {
      return times == 1 ? null : new Refusal(status, body, times - 1, retryAfter);
    }
  }

  private final class WebApi implements ResponseDefinitionTransformerV2 {

    @Override
    public String getName() {
      return "slack-web-api";
    }

    @Override
    public ResponseDefinition transform(ServeEvent event) {
      if (dropped.contains(event.getRequest().getUrl().substring(API.length()))) {
        return new ResponseDefinitionBuilder().withFault(Fault.EMPTY_RESPONSE).build();
      }
      var reply = answer(event.getRequest());
      var method = event.getRequest().getUrl().substring(API.length());
      if ((reply.status() == 200 || !lostAfterFailures.contains(method)) && lost.remove(method)) {
        return new ResponseDefinitionBuilder().withFault(Fault.EMPTY_RESPONSE).build();
      }
      return new ResponseDefinitionBuilder()
          .withStatus(reply.status())
          .withHeader("Retry-After", reply.retryAfter())
          .withHeader("Content-Type", "application/json; charset=utf-8")
          .withBody(reply.body())
          .build();
    }
  }

  private StandInSlack() {}

  public static StandInSlack start() {
    var slack = new StandInSlack();
    slack.api.stubFor(post(urlPathMatching(API + ".*")).willReturn(ok()));
    slack.api.start();
    slack.socket.start();
    return slack;
  }

  public String apiUrl() {
    return "http://127.0.0.1:" + api.port() + API;
  }

  public String socketUrl() {
    return socket.url();
  }

  public String send(String eventJson) {
    return sendEnvelope(
        """
        {"type":"events_api","envelope_id":"%s","accepts_response_payload":false,
         "payload":{"type":"event_callback","event":%s}}
        """,
        eventJson);
  }

  public String command(String channel, String text) {
    return sendEnvelope(
        """
        {"type":"slash_commands","envelope_id":"%s","accepts_response_payload":true,"payload":%s}
        """,
        JSON.writeValueAsString(
            Map.of(
                "command",
                "/digest",
                "text",
                text,
                "channel_id",
                channel,
                "user_id",
                ASKING_USER,
                "response_url",
                apiUrl() + PRIVATE_REPLY)));
  }

  private String sendEnvelope(String envelope, String content) {
    await().atMost(PATIENCE).until(() -> !socket.open().isEmpty());
    var envelopeId = "envelope-" + envelopes.incrementAndGet();
    socket.open().getLast().send(envelope.formatted(envelopeId, content));
    sent.incrementAndGet();
    return envelopeId;
  }

  public void sendUntilAcknowledged(String eventJson) {
    var tries = new CopyOnWriteArrayList<SlackAction>();
    await()
        .atMost(PATIENCE)
        .pollInterval(Duration.ofMillis(500))
        .until(() -> {
          tries.add(SlackAction.acknowledged(send(eventJson)));
          return tries.stream().anyMatch(actions::contains);
        });
  }

  public String lastReply() {
    return "1766142999.%06d".formatted(replies.get());
  }

  public int eventsSent() {
    return sent.get();
  }

  public void askToReconnect() {
    await().atMost(PATIENCE).until(() -> !socket.open().isEmpty());
    socket
        .open()
        .getLast()
        .send("{\"type\":\"disconnect\",\"reason\":\"refresh_requested\",\"debug_info\":{}}");
  }

  public void closeSocket() {
    await().atMost(PATIENCE).until(() -> !socket.open().isEmpty());
    socket.open().forEach(connection -> connection.closeConnection(1006, "gone"));
  }

  public void refuseOnce(String method, String error) {
    refuseTimes(method, error, 1);
  }

  public void refuseTimes(String method, String error, int times) {
    refusals.put(method, new Refusal(200, "{\"ok\":false,\"error\":\"" + error + "\"}", times, ""));
  }

  public void giveDeadSocketOnce() {
    refusals.put(OPEN_CONNECTION, new Refusal(200, "{\"ok\":true,\"url\":\"ws://127.0.0.1:1/\"}"));
  }

  public void failOnce(String method, int status) {
    failTimes(method, status, 1);
  }

  public void failTimes(String method, int status, int times) {
    refusals.put(method, new Refusal(status, FAILED, times, ""));
  }

  public void limitOnce(String method, int seconds) {
    refusals.put(method, new Refusal(429, FAILED, 1, Integer.toString(seconds)));
  }

  public void loseAnswerAfterFailures(String method) {
    lostAfterFailures.add(method);
    lost.add(method);
  }

  public void loseAnswerOnce(String method) {
    lost.add(method);
  }

  public void drop(String method) {
    dropped.add(method);
  }

  public void putThread(String parent, List<String> messages) {
    threads.put(parent, List.copyOf(messages));
  }

  public int threadPagesRead() {
    return threadPages.get();
  }

  public void holdReplyTo(String message) {
    heldThreads.put(message, new CountDownLatch(1));
  }

  public void finishReplyTo(String message) {
    finish(message, heldThreads.get(message));
  }

  public void holdSocketUntilNextCall() {
    nextCall.set(new CountDownLatch(1));
  }

  public int connectionsOpened() {
    return socket.opened();
  }

  public int connectionsOpenedBesideAnother() {
    return socket.openedBesideAnother();
  }

  public void awaitAllRead() {
    socket.readAllSentBefore(PATIENCE, () -> {});
  }

  public void awaitConnectionsOpened(int count) {
    await()
        .atMost(PATIENCE)
        .until(() -> socket.opened() >= count && refusals.isEmpty() && socket.open().size() == 1);
  }

  public void awaitUsed() {
    await().atMost(PATIENCE).until(refusals::isEmpty);
  }

  public void awaitAction(SlackAction action) {
    await().atMost(PATIENCE).until(() -> actions.contains(action));
  }

  public void awaitActions(SlackAction action, int count) {
    await().atMost(PATIENCE).until(() -> actions.stream().filter(action::equals).count() >= count);
  }

  public void awaitHeld(String message) {
    await().atMost(PATIENCE).until(() -> waiting.contains(message));
  }

  public List<SlackAction> actions() {
    return List.copyOf(actions);
  }

  public List<byte[]> pictures() {
    return List.copyOf(pictures);
  }

  public List<String> blocks() {
    return List.copyOf(blocks);
  }

  public void reset() {
    blocks.clear();
    pictures.clear();
    heldThreads.forEach(this::finish);
    heldThreads.clear();
    waiting.clear();
    refusals.clear();
    dropped.clear();
    lost.clear();
    lostAfterFailures.clear();
    posted.clear();
    threads.clear();
    threadPages.set(0);
    sent.set(0);
    nextCall.get().countDown();
    actions.clear();
  }

  @Override
  public void close() {
    api.stop();
    try {
      socket.stop(0);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    }
  }

  private void finish(String message, CountDownLatch held) {
    held.countDown();
    await()
        .atMost(PATIENCE)
        .until(() ->
            actions.stream()
                .anyMatch(action ->
                    action.kind() == SlackAction.Kind.UNREACTED
                        && action.target().equals(message)));
  }

  private void acknowledged(String message) {
    holdSocket();
    var response = JSON.readTree(message);
    var envelopeId = response.get("envelope_id").asString();
    actions.add(
        response.has("payload")
            ? SlackAction.noted(envelopeId, response.at("/payload/text").asString())
            : SlackAction.acknowledged(envelopeId));
  }

  private Refusal answer(Request request) {
    var method = request.getUrl().substring(API.length());
    if (method.equals(UPLOAD)) {
      return uploaded(request);
    }
    if (method.equals(PRIVATE_REPLY)) {
      return told(request);
    }
    var token = OPEN_CONNECTION.equals(method) ? APP_TOKEN : BOT_TOKEN;
    return ("Bearer " + token).equals(request.getHeader("Authorization"))
        ? reply(method, form(request.getBodyAsString()))
        : new Refusal(200, "{\"ok\":false,\"error\":\"invalid_auth\"}");
  }

  private Refusal told(Request request) {
    var refusal = refusals.remove(PRIVATE_REPLY);
    if (refusal != null) {
      return refusal;
    }
    var body = JSON.readTree(request.getBodyAsString());
    if (!"ephemeral".equals(body.path("response_type").asString())) {
      return new Refusal(400, "not private");
    }
    actions.add(SlackAction.told(body.get("text").asString()));
    return new Refusal(200, "ok");
  }

  private Refusal uploaded(Request request) {
    var refusal = refusals.remove(UPLOAD);
    if (refusal != null) {
      return refusal;
    }
    pictures.add(request.getBody());
    return new Refusal(200, "OK");
  }

  private Refusal complete(Map<String, String> form) {
    var file = JSON.readTree(form.get("files")).get(0).get("id").asString();
    if (pictures.isEmpty() || !FILE.equals(file)) {
      return new Refusal(200, "{\"ok\":false,\"error\":\"file_not_found\"}");
    }
    var thread = form.getOrDefault("thread_ts", "");
    var timestamp = "1766142999.%06d".formatted(replies.incrementAndGet());
    posted.computeIfAbsent(thread, _ -> new CopyOnWriteArrayList<>()).add(ownPicture(timestamp));
    called(SlackAction.pictured(form.get("channel_id"), thread, description.get()));
    return new Refusal(200, OK);
  }

  private Refusal reply(String method, Map<String, String> form) {
    var refusal = refusals.get(method);
    refusals.computeIfPresent(method, (_, left) -> left.afterOneMore());
    if (refusal != null) {
      return refusal;
    }
    switch (method) {
      case OPEN_CONNECTION -> {
        return new Refusal(200, "{\"ok\":true,\"url\":\"" + socket.url() + "\"}");
      }
      case WHO_AM_I -> {
        return new Refusal(
            200,
            "{\"ok\":true,\"user_id\":\""
                + AGENT_USER
                + "\",\"bot_id\":\""
                + AGENT_BOT
                + "\",\"url\":\"https://acme.slack.com/\"}");
      }
      case READ_THREAD -> {
        return threadPage(form);
      }
      case GET_UPLOAD_PLACE -> {
        description.set(form.getOrDefault("alt_txt", ""));
        return new Refusal(
            200,
            "{\"ok\":true,\"upload_url\":\"%s\",\"file_id\":\"%s\"}"
                .formatted(apiUrl() + UPLOAD, FILE));
      }
      case COMPLETE_UPLOAD -> {
        return complete(form);
      }
      case ADD_REACTION ->
          called(SlackAction.reacted(form.get("channel"), form.get("timestamp"), form.get("name")));
      case REMOVE_REACTION ->
          called(
              SlackAction.unreacted(form.get("channel"), form.get("timestamp"), form.get("name")));
      case POST_MESSAGE -> {
        if (!form.entrySet().containsAll(NO_LINKS_OF_ITS_OWN.entrySet())) {
          return new Refusal(200, "{\"ok\":false,\"error\":\"links_of_its_own\"}");
        }
        var thread = form.getOrDefault("thread_ts", "");
        hold(thread);
        var timestamp = "1766142999.%06d".formatted(replies.incrementAndGet());
        posted
            .computeIfAbsent(thread, _ -> new CopyOnWriteArrayList<>())
            .add(ownMessage(timestamp, form.get("text")));
        blocks.add(form.containsKey("blocks") ? JSON.readTree(form.get("blocks")).toString() : "");
        called(SlackAction.replied(form.get("channel"), thread, form.get("text")));
        return new Refusal(200, "{\"ok\":true,\"ts\":\"" + timestamp + "\"}");
      }
      default -> {
        return new Refusal(200, "{\"ok\":false,\"error\":\"unknown_method\"}");
      }
    }
    return new Refusal(200, OK);
  }

  private Refusal threadPage(Map<String, String> form) {
    threadPages.incrementAndGet();
    var thread = new ArrayList<>(threads.getOrDefault(form.get("ts"), List.of()));
    thread.addAll(posted.getOrDefault(form.get("ts"), List.of()));
    if (thread.isEmpty() && (!form.containsKey("oldest") || form.containsKey("latest"))) {
      return new Refusal(200, "{\"ok\":false,\"error\":\"thread_not_found\"}");
    }
    var found =
        thread.stream()
            .filter(message ->
                isBetween(
                    JSON.readTree(message).get("ts").asString(),
                    form.getOrDefault("oldest", ""),
                    form.getOrDefault("latest", "9"),
                    "1".equals(form.get("inclusive"))))
            .toList();
    var from = Integer.parseInt(form.getOrDefault("cursor", "0"));
    var to = Math.min(found.size(), from + Integer.parseInt(form.get("limit")));
    var messages = new ArrayList<>(found.subList(from, to));
    if (from > 0) {
      messages.addFirst(found.getFirst());
    }
    return new Refusal(
        200,
        "{\"ok\":true,\"messages\":[%s],\"has_more\":%s,\"response_metadata\":{\"next_cursor\":\"%s\"}}"
            .formatted(String.join(",", messages), to < found.size(), to < found.size() ? to : ""));
  }

  private static boolean isBetween(String time, String oldest, String latest, boolean inclusive) {
    return (time.compareTo(oldest) > 0 && time.compareTo(latest) < 0)
        || (inclusive && (time.equals(oldest) || time.equals(latest)));
  }

  private String ownMessage(String timestamp, String text) {
    return JSON.writeValueAsString(
        Map.of(
            "type",
            "message",
            "user",
            AGENT_USER,
            "text",
            text.replace("\u23f3", ":hourglass_flowing_sand:"),
            "ts",
            timestamp));
  }

  private static String ownPicture(String timestamp) {
    return JSON.writeValueAsString(
        Map.of(
            "type",
            "message",
            "user",
            AGENT_USER,
            "text",
            "",
            "ts",
            timestamp,
            "files",
            List.of(Map.of("id", FILE, "name", "diagram.png"))));
  }

  private void holdSocket() {
    try {
      nextCall.get().await(PATIENCE.toMillis(), TimeUnit.MILLISECONDS);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    }
  }

  private void called(SlackAction action) {
    socket.readAllSentBefore(PATIENCE, nextCall.get()::countDown);
    actions.add(action);
    nextCall.get().countDown();
  }

  private void hold(String thread) {
    var latch = heldThreads.get(thread);
    if (latch == null) {
      return;
    }
    waiting.add(thread);
    try {
      latch.await();
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    }
  }

  private static Map<String, String> form(String body) {
    return Arrays.stream(body.split("&"))
        .map(field -> field.split("=", 2))
        .filter(field -> field.length == 2)
        .collect(
            Collectors.toMap(
                field -> URLDecoder.decode(field[0], UTF_8),
                field -> URLDecoder.decode(field[1], UTF_8)));
  }
}
