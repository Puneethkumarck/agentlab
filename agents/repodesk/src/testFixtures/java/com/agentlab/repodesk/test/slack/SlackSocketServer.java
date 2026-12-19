package com.agentlab.repodesk.test.slack;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

final class SlackSocketServer extends WebSocketServer {

  private static final String HELLO = "{\"type\":\"hello\",\"num_connections\":1}";

  private final List<WebSocket> connections = new CopyOnWriteArrayList<>();
  private final AtomicInteger opened = new AtomicInteger();
  private final CountDownLatch started = new CountDownLatch(1);
  private final Consumer<String> received;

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

  List<WebSocket> open() {
    return connections.stream().filter(WebSocket::isOpen).toList();
  }

  @Override
  public void onStart() {
    started.countDown();
  }

  @Override
  public void onOpen(WebSocket connection, ClientHandshake handshake) {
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
  }

  @Override
  public void onError(WebSocket connection, Exception failure) {
    connections.remove(connection);
  }
}
