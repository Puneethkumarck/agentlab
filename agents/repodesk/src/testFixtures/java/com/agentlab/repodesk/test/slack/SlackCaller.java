package com.agentlab.repodesk.test.slack;

import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.WORKING;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;

import org.java_websocket.WebSocket;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.framing.Framedata;
import org.java_websocket.handshake.ServerHandshake;

public final class SlackCaller implements AutoCloseable {

  private final HttpClient http = HttpClient.newHttpClient();
  private final String apiUrl;
  private final Socket socket;

  private static final class Socket extends WebSocketClient {

    private final boolean closesOnPing;

    private Socket(URI address, boolean closesOnPing) {
      super(address);
      this.closesOnPing = closesOnPing;
    }

    @Override
    public void onWebsocketPing(WebSocket connection, Framedata ping) {
      if (closesOnPing) {
        connection.closeConnection(1006, "gone");
      } else {
        super.onWebsocketPing(connection, ping);
      }
    }

    @Override
    public void onOpen(ServerHandshake handshake) {}

    @Override
    public void onMessage(String message) {}

    @Override
    public void onClose(int code, String reason, boolean remote) {}

    @Override
    public void onError(Exception failure) {}
  }

  private SlackCaller(StandInSlack slack, boolean closesOnPing) {
    this.apiUrl = slack.apiUrl();
    this.socket = new Socket(URI.create(slack.socketUrl()), closesOnPing);
  }

  public static SlackCaller connectedTo(StandInSlack slack) {
    return connected(new SlackCaller(slack, false), slack);
  }

  public static SlackCaller closingWhenPinged(StandInSlack slack) {
    return connected(new SlackCaller(slack, true), slack);
  }

  private static SlackCaller connected(SlackCaller caller, StandInSlack slack) {
    try {
      if (!caller.socket.connectBlocking()) {
        throw new IllegalStateException("The stand-in did not accept the connection");
      }
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while connecting", interrupted);
    }
    slack.awaitConnectionsOpened(1);
    return caller;
  }

  public void acknowledge(String envelope) {
    socket.send("{\"envelope_id\":\"" + envelope + "\"}");
  }

  public void react(String message) {
    var request =
        HttpRequest.newBuilder(URI.create(apiUrl + StandInSlack.ADD_REACTION))
            .header("Authorization", "Bearer " + StandInSlack.BOT_TOKEN)
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(
                BodyPublishers.ofString(
                    "channel=" + CHANNEL + "&timestamp=" + message + "&name=" + WORKING))
            .build();
    http.sendAsync(request, BodyHandlers.discarding()).join();
  }

  @Override
  public void close() {
    socket.close();
    http.close();
  }
}
