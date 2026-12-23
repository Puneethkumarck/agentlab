package com.agentlab.platform.slack.test;

import com.agentlab.platform.slack.SlackCommand;
import com.agentlab.platform.slack.SlackListener;

import com.google.gson.JsonElement;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class RecordingListener implements SlackListener {

  public static final String CODE = "AGL-TST-0001";

  private final List<String> told = new CopyOnWriteArrayList<>();
  private final List<JsonElement> events = new CopyOnWriteArrayList<>();
  private final List<Runnable> acknowledgements = new CopyOnWriteArrayList<>();
  private final List<SlackCommand> commands = new CopyOnWriteArrayList<>();
  private final Consumer<RecordingListener> onStopping;
  private final List<String> missing;

  public RecordingListener() {
    this(_ -> {});
  }

  public RecordingListener(String missing) {
    this.onStopping = _ -> {};
    this.missing = List.of(missing);
  }

  public RecordingListener(Consumer<RecordingListener> onStopping) {
    this.onStopping = onStopping;
    this.missing = List.of();
  }

  @Override
  public void accept(JsonElement payload, Runnable acknowledge) {
    acknowledgements.add(acknowledge);
    events.add(payload.getAsJsonObject().get("event"));
  }

  @Override
  public void command(SlackCommand command, Consumer<String> acknowledge) {
    acknowledge.accept("On it");
    commands.add(command);
  }

  @Override
  public List<String> missingSettings() {
    return missing;
  }

  @Override
  public String notConnectedCode() {
    return CODE;
  }

  @Override
  public void starting() {
    told.add("starting");
  }

  @Override
  public void connected() {
    told.add("connected");
  }

  @Override
  public void stopping() {
    told.add("stopping");
    onStopping.accept(this);
  }

  @Override
  public void stopped() {
    told.add("stopped");
  }

  public void acknowledgeAll() {
    acknowledgements.forEach(Runnable::run);
  }

  public List<SlackCommand> commands() {
    return List.copyOf(commands);
  }

  public List<String> told() {
    return List.copyOf(told);
  }

  public List<String> events() {
    return events.stream().map(JsonElement::toString).toList();
  }
}
