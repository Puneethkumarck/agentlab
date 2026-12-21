package com.agentlab.repodesk.application.stream;

import com.slack.api.Slack;
import com.slack.api.socket_mode.SocketModeClient;
import com.slack.api.socket_mode.impl.SocketModeClientJavaWSImpl;
import com.slack.api.socket_mode.queue.impl.ConcurrentLinkedMessageQueue;
import com.slack.api.socket_mode.request.EventsApiEnvelope;
import com.slack.api.socket_mode.response.AckResponse;

import java.io.IOException;
import java.net.URISyntaxException;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

final class SlackConnection extends SocketModeClientJavaWSImpl {

  private final CompletableFuture<Void> greeted = new CompletableFuture<>();
  private final Consumer<SlackConnection> onRefresh;

  SlackConnection(
      Slack slack,
      String appToken,
      SlackEventListener listener,
      Consumer<SlackConnection> onRefresh)
      throws IOException, URISyntaxException {
    super(
        slack,
        appToken,
        slack.issueSocketModeUrl(appToken),
        SocketModeClient.DEFAULT_MESSAGE_PROCESSOR_CONCURRENCY,
        new ConcurrentLinkedMessageQueue(),
        false,
        false,
        SocketModeClient.DEFAULT_SESSION_MONITOR_INTERVAL_MILLISECONDS);
    this.onRefresh = onRefresh;
    addWebSocketMessageListener(message -> greeted.complete(null));
    addWebSocketErrorListener(greeted::completeExceptionally);
    addEventsApiEnvelopeListener(envelope -> receive(envelope, listener));
  }

  void open(Duration timeout) throws InterruptedException, ExecutionException, TimeoutException {
    connect();
    greeted.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
  }

  @Override
  public void connectToNewEndpoint() {
    onRefresh.accept(this);
  }

  private void receive(EventsApiEnvelope envelope, SlackEventListener listener) {
    listener.accept(
        envelope.getPayload(),
        () ->
            sendSocketModeResponse(
                AckResponse.builder().envelopeId(envelope.getEnvelopeId()).build()));
  }
}
