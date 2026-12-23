package com.agentlab.platform.slack;

import com.slack.api.Slack;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.URISyntaxException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;
import org.springframework.context.SmartLifecycle;

@Slf4j
@RequiredArgsConstructor
public class SlackSocket implements SmartLifecycle {

  private final Slack slack;
  private final SlackProperties properties;
  private final SlackListener listener;
  private final ScheduledExecutorService connector =
      Executors.newSingleThreadScheduledExecutor(
          Thread.ofPlatform().name("slack-connector").daemon().factory());

  private volatile boolean running;
  private volatile boolean connected;
  private volatile @Nullable SlackConnection current;

  @Override
  public void start() {
    var missing = missing();
    if (!missing.isEmpty()) {
      log.warn(
          "Not connected to Slack: {} {} not set",
          String.join(" and ", missing),
          missing.size() == 1 ? "is" : "are");
      return;
    }
    listener.starting();
    running = true;
    checkIn(Duration.ZERO);
  }

  @Override
  public void stop() {
    running = false;
    connected = false;
    listener.stopping();
    connector.shutdownNow();
    close(current);
    listener.stopped();
  }

  @Override
  public boolean isRunning() {
    return running;
  }

  public boolean isWanted() {
    return missing().isEmpty();
  }

  private List<String> missing() {
    return Stream.concat(properties.missingTokens().stream(), listener.missingSettings().stream())
        .toList();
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
      listener.connected();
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
      log.error("{} Not connected to Slack, trying again", listener.notConnectedCode(), failure);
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
