package com.agentlab.platform.slack.test;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import org.java_websocket.WebSocket;
import org.java_websocket.exceptions.WebsocketNotConnectedException;
import org.java_websocket.framing.Framedata;
import org.java_websocket.framing.PingFrame;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

final class SlackSocketServer extends WebSocketServer {

  private static final String HELLO = "{\"type\":\"hello\",\"num_connections\":1}";

  private final List<WebSocket> connections = new CopyOnWriteArrayList<>();
  private final AtomicInteger opened = new AtomicInteger();
  private final AtomicInteger openedBesideAnother = new AtomicInteger();
  private final CountDownLatch started = new CountDownLatch(1);
  private final Consumer<String> received;
  private final AtomicInteger pings = new AtomicInteger();
  private final Map<String, Ping> unanswered = new ConcurrentHashMap<>();

  private record Ping(WebSocket connection, CountDownLatch over) {}

  SlackSocketServer(Consumer<String> received) {
    super(new InetSocketAddress("127.0.0.1", 0));
    this.received = received;
    setReuseAddr(true);
    setDaemon(true);
  }

  String url() {
    try {
      started.await();
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while the socket server started", interrupted);
    }
    return "ws://127.0.0.1:" + getPort() + "/link/?ticket=stand-in";
  }

  int opened() {
    return opened.get();
  }

  int openedBesideAnother() {
    return openedBesideAnother.get();
  }

  List<WebSocket> open() {
    return connections.stream().filter(WebSocket::isOpen).toList();
  }

  void readAllSentBefore(Duration patience, Runnable onPing) {
    open().forEach(connection -> readAllSentBefore(connection, patience, onPing));
  }

  private void readAllSentBefore(WebSocket connection, Duration patience, Runnable onPing) {
    var id = Integer.toString(pings.incrementAndGet());
    var ping = new Ping(connection, new CountDownLatch(1));
    unanswered.put(id, ping);
    try {
      var frame = new PingFrame();
      frame.setPayload(ByteBuffer.wrap(id.getBytes(UTF_8)));
      connection.sendFrame(frame);
      onPing.run();
      if (!ping.over().await(patience.toMillis(), TimeUnit.MILLISECONDS)) {
        throw new IllegalStateException("An open connection did not answer a ping in " + patience);
      }
    } catch (WebsocketNotConnectedException closed) {
      connections.remove(connection);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    } finally {
      unanswered.remove(id);
    }
  }

  @Override
  public void onWebsocketPong(WebSocket connection, Framedata pong) {
    var answered = unanswered.get(UTF_8.decode(pong.getPayloadData().duplicate()).toString());
    if (answered != null) {
      answered.over().countDown();
    }
  }

  @Override
  public void onStart() {
    started.countDown();
  }

  @Override
  public void onOpen(WebSocket connection, ClientHandshake handshake) {
    if (!open().isEmpty()) {
      openedBesideAnother.incrementAndGet();
    }
    connection.send(HELLO);
    connections.add(connection);
    opened.incrementAndGet();
  }

  @Override
  public void onMessage(WebSocket connection, String message) {
    received.accept(message);
  }

  @Override
  public void onClose(WebSocket connection, int code, String reason, boolean remote) {
    connections.remove(connection);
    unanswered.values().stream()
        .filter(ping -> ping.connection().equals(connection))
        .forEach(ping -> ping.over().countDown());
  }

  @Override
  public void onError(WebSocket connection, Exception failure) {
    connections.remove(connection);
  }
}
