package com.agentlab.teamqa.test.slack;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.awaitility.Awaitility.await;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public final class StandInSlack implements AutoCloseable {

  public static final String APP_TOKEN = "xapp-1-stand-in-app-token";
  public static final String BOT_TOKEN = "xoxb-stand-in-bot-token";
  public static final String OPEN_CONNECTION = "apps.connections.open";
  public static final String ADD_REACTION = "reactions.add";
  public static final String REMOVE_REACTION = "reactions.remove";
  public static final String POST_MESSAGE = "chat.postMessage";

  private static final String API = "/api/";
  private static final String OK = "{\"ok\":true}";
  private static final Duration PATIENCE = Duration.ofSeconds(15);
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final List<SlackAction> actions = new CopyOnWriteArrayList<>();
  private final Map<String, Refusal> refusals = new ConcurrentHashMap<>();
  private final Map<String, CountDownLatch> heldThreads = new ConcurrentHashMap<>();
  private final AtomicInteger envelopes = new AtomicInteger();
  private final AtomicInteger opened = new AtomicInteger();
  private final SlackSocketServer socket = new SlackSocketServer(this::acknowledged);
  private final HttpServer api;

  private record Refusal(int status, String body) {}

  private StandInSlack(HttpServer api) {
    this.api = api;
  }

  public static StandInSlack start() {
    try {
      var slack = new StandInSlack(HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0));
      slack.api.createContext(API, slack::answer);
      slack.api.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
      slack.api.start();
      slack.socket.start();
      return slack;
    } catch (IOException failure) {
      throw new UncheckedIOException(failure);
    }
  }

  public String apiUrl() {
    return "http://127.0.0.1:" + api.getAddress().getPort() + API;
  }

  public String send(String eventJson) {
    await().atMost(PATIENCE).until(() -> !socket.open().isEmpty());
    var envelopeId = "envelope-" + envelopes.incrementAndGet();
    socket
        .open()
        .getLast()
        .send(
            """
            {"type":"events_api","envelope_id":"%s","accepts_response_payload":false,
             "payload":{"type":"event_callback","event":%s}}
            """
                .formatted(envelopeId, eventJson));
    return envelopeId;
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
    refusals.put(method, new Refusal(200, "{\"ok\":false,\"error\":\"" + error + "\"}"));
  }

  public void failOnce(String method, int status) {
    refusals.put(method, new Refusal(status, "{\"ok\":false,\"error\":\"internal_error\"}"));
  }

  public void holdReplyTo(String message) {
    heldThreads.put(message, new CountDownLatch(1));
  }

  public int connectionsOpened() {
    return opened.get();
  }

  public void awaitConnectionsOpened(int count) {
    await()
        .atMost(PATIENCE)
        .until(() -> opened.get() >= count && refusals.isEmpty() && !socket.open().isEmpty());
  }

  public void awaitUsed() {
    await().atMost(PATIENCE).until(refusals::isEmpty);
  }

  public void awaitAction(SlackAction action) {
    await().atMost(PATIENCE).until(() -> actions.contains(action));
  }

  public List<SlackAction> actions() {
    return List.copyOf(actions);
  }

  public void reset() {
    heldThreads.forEach(this::finish);
    heldThreads.clear();
    refusals.clear();
    actions.clear();
  }

  @Override
  public void close() {
    api.stop(0);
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
    actions.add(SlackAction.acknowledged(JSON.readTree(message).get("envelope_id").asString()));
  }

  private void answer(HttpExchange exchange) throws IOException {
    try (exchange) {
      var method = exchange.getRequestURI().getPath().substring(API.length());
      var form = form(new String(exchange.getRequestBody().readAllBytes(), UTF_8));
      var token = OPEN_CONNECTION.equals(method) ? APP_TOKEN : BOT_TOKEN;
      var reply =
          ("Bearer " + token).equals(exchange.getRequestHeaders().getFirst("Authorization"))
              ? reply(method, form)
              : new Refusal(200, "{\"ok\":false,\"error\":\"invalid_auth\"}");
      var body = reply.body().getBytes(UTF_8);
      exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
      exchange.sendResponseHeaders(reply.status(), body.length);
      exchange.getResponseBody().write(body);
    }
  }

  private Refusal reply(String method, Map<String, String> form) {
    var refusal = refusals.remove(method);
    if (refusal != null) {
      return refusal;
    }
    switch (method) {
      case OPEN_CONNECTION -> {
        opened.incrementAndGet();
        return new Refusal(200, "{\"ok\":true,\"url\":\"" + socket.url() + "\"}");
      }
      case ADD_REACTION ->
          actions.add(SlackAction.reacted(form.get("timestamp"), form.get("name")));
      case REMOVE_REACTION ->
          actions.add(SlackAction.unreacted(form.get("timestamp"), form.get("name")));
      case POST_MESSAGE -> {
        hold(form.get("thread_ts"));
        actions.add(SlackAction.replied(form.get("thread_ts"), form.get("text")));
      }
      default -> {
        return new Refusal(200, "{\"ok\":false,\"error\":\"unknown_method\"}");
      }
    }
    return new Refusal(200, OK);
  }

  private void hold(String thread) {
    var latch = heldThreads.get(thread);
    if (latch == null) {
      return;
    }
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
