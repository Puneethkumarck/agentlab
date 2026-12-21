package com.agentlab.repodesk.application.stream;

import com.agentlab.repodesk.application.config.SlackProperties;
import com.agentlab.repodesk.application.controller.ErrorCodes;
import com.agentlab.repodesk.domain.channel.Delivery;
import com.agentlab.repodesk.domain.channel.WorkGate;

import com.slack.api.Slack;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.URISyntaxException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.jspecify.annotations.Nullable;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SlackSocket implements SmartLifecycle {

  private final Slack slack;
  private final SlackProperties properties;
  private final SlackEventListener listener;
  private final WorkGate gate;
  private final ExecutorService slackWork;
  private final ScheduledExecutorService connector =
      Executors.newSingleThreadScheduledExecutor(
          Thread.ofPlatform().name("slack-connector").daemon().factory());

  private List<Delivery> unfinished = List.of();
  private volatile boolean running;
  private volatile boolean connected;
  private volatile @Nullable SlackConnection current;

  @Override
  public void start() {
    if (!properties.hasTokens()) {
      log.warn("Not connected to Slack: SLACK_APP_TOKEN and SLACK_BOT_TOKEN are not set");
      return;
    }
    unfinished = listener.unfinished();
    running = true;
    checkIn(Duration.ZERO);
  }

  @Override
  public void stop() {
    running = false;
    connected = false;
    gate.close();
    connector.shutdownNow();
    close(current);
    slackWork.shutdownNow();
  }

  @Override
  public boolean isRunning() {
    return running;
  }

  public boolean isConnected() {
    return running && connected;
  }

  private void checkIn(Duration delay) {
    if (running) {
      var _ = connector.schedule(this::keepConnected, delay.toMillis(), TimeUnit.MILLISECONDS);
    }
  }

  private void keepConnected() {
    var connection = current;
    connected = connection != null && connection.verifyConnection();
    if (!connected) {
      connected = connect();
    }
    checkIn(connected ? properties.checkInterval() : properties.retryDelay());
  }

  private void refresh(SlackConnection asking) {
    if (running) {
      connector.execute(() -> {
        if (asking == current) {
          connect();
        }
      });
    }
  }

  private boolean connect() {
    SlackConnection opened = null;
    try {
      opened = new SlackConnection(slack, properties.appToken(), listener, this::refresh);
      opened.open(properties.openTimeout());
      var previous = current;
      current = opened;
      close(previous);
      log.info("Connected to Slack");
      listener.pickUp(unfinished);
      unfinished = List.of();
      return true;
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      close(opened);
      return false;
    } catch (IOException
        | URISyntaxException
        | ExecutionException
        | TimeoutException
        | RuntimeException failure) {
      log.error("{} Not connected to Slack, trying again", ErrorCodes.NOT_CONNECTED, failure);
      close(opened);
      return false;
    }
  }

  private static void close(@Nullable SlackConnection connection) {
    if (connection == null) {
      return;
    }
    try {
      connection.close();
    } catch (IOException failure) {
      log.warn("Closing the Slack connection failed", failure);
    }
  }
}
