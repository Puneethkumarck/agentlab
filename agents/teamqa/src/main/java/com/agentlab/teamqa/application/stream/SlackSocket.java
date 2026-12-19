package com.agentlab.teamqa.application.stream;

import com.agentlab.teamqa.application.config.SlackProperties;
import com.agentlab.teamqa.domain.exceptions.ErrorCodes;

import com.slack.api.Slack;
import com.slack.api.socket_mode.SocketModeClient;
import com.slack.api.socket_mode.impl.SocketModeClientJavaWSImpl;
import com.slack.api.socket_mode.queue.impl.ConcurrentLinkedMessageQueue;
import com.slack.api.socket_mode.request.EventsApiEnvelope;
import com.slack.api.socket_mode.response.AckResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.URISyntaxException;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.jspecify.annotations.Nullable;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SlackSocket implements SmartLifecycle {

  private final Slack slack;
  private final SlackProperties properties;
  private final AppMentionListener listener;
  private final ScheduledExecutorService connector =
      Executors.newSingleThreadScheduledExecutor(
          Thread.ofPlatform().name("slack-connector").daemon().factory());

  private volatile boolean running;
  private @Nullable SocketModeClient client;

  @Override
  public void start() {
    if (!properties.hasTokens()) {
      log.warn("Not connected to Slack: SLACK_APP_TOKEN and SLACK_BOT_TOKEN are not set");
      return;
    }
    running = true;
    connectIn(Duration.ZERO);
  }

  @Override
  public void stop() {
    running = false;
    connector.shutdownNow();
    closeClient();
  }

  @Override
  public boolean isRunning() {
    return running;
  }

  private void connectIn(Duration delay) {
    if (running) {
      connector.schedule(this::keepConnected, delay.toMillis(), TimeUnit.MILLISECONDS);
    }
  }

  private void keepConnected() {
    try {
      connectIfNeeded();
      connectIn(properties.checkInterval());
    } catch (IOException | URISyntaxException | RuntimeException failure) {
      log.error("{} Not connected to Slack, trying again", ErrorCodes.NOT_CONNECTED, failure);
      connectIn(properties.retryDelay());
    }
  }

  private synchronized void connectIfNeeded() throws IOException, URISyntaxException {
    if (client == null) {
      client = newClient();
      client.connect();
    } else if (!client.verifyConnection() && running) {
      log.info("Slack connection lost, reconnecting");
      client.connectToNewEndpoint();
    }
  }

  private SocketModeClient newClient() throws IOException, URISyntaxException {
    var token = properties.appToken();
    var created =
        new SocketModeClientJavaWSImpl(
            slack,
            token,
            slack.issueSocketModeUrl(token),
            SocketModeClient.DEFAULT_MESSAGE_PROCESSOR_CONCURRENCY,
            new ConcurrentLinkedMessageQueue(),
            true,
            false,
            SocketModeClient.DEFAULT_SESSION_MONITOR_INTERVAL_MILLISECONDS);
    created.addEventsApiEnvelopeListener(envelope -> receive(created, envelope));
    return created;
  }

  private void receive(SocketModeClient source, EventsApiEnvelope envelope) {
    source.sendSocketModeResponse(
        AckResponse.builder().envelopeId(envelope.getEnvelopeId()).build());
    listener.accept(envelope.getPayload());
  }

  private synchronized void closeClient() {
    if (client == null) {
      return;
    }
    try {
      client.close();
    } catch (IOException failure) {
      log.warn("Closing the Slack connection failed", failure);
    }
  }
}
