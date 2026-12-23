package com.agentlab.platform.slack;

import com.slack.api.Slack;
import com.slack.api.socket_mode.SocketModeClient;
import com.slack.api.socket_mode.impl.SocketModeClientJavaWSImpl;
import com.slack.api.socket_mode.queue.impl.ConcurrentLinkedMessageQueue;
import com.slack.api.socket_mode.request.EventsApiEnvelope;
import com.slack.api.socket_mode.request.SlashCommandsEnvelope;
import com.slack.api.socket_mode.response.AckResponse;
import com.slack.api.socket_mode.response.MessagePayload;
import com.slack.api.socket_mode.response.MessageResponse;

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
      Slack slack, String appToken, SlackListener listener, Consumer<SlackConnection> onRefresh)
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
    addSlashCommandsEnvelopeListener(envelope -> receive(envelope, listener));
  }

  void open(Duration timeout) throws InterruptedException, ExecutionException, TimeoutException {
    connect();
    greeted.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
  }

  @Override
  public void connectToNewEndpoint() {
    onRefresh.accept(this);
  }

  private void receive(SlashCommandsEnvelope envelope, SlackListener listener) {
    var payload = envelope.getPayload().getAsJsonObject();
    listener.command(
        new SlackCommand(
            payload.get("command").getAsString(),
            payload.get("text").getAsString(),
            payload.get("channel_id").getAsString(),
            payload.get("response_url").getAsString()),
        note ->
            sendSocketModeResponse(
                MessageResponse.builder()
                    .envelopeId(envelope.getEnvelopeId())
                    .payload(MessagePayload.builder().text(note).build())
                    .build()));
  }

  private void receive(EventsApiEnvelope envelope, SlackListener listener) {
    listener.accept(
        envelope.getPayload(),
        () ->
            sendSocketModeResponse(
                AckResponse.builder().envelopeId(envelope.getEnvelopeId()).build()));
  }
}
