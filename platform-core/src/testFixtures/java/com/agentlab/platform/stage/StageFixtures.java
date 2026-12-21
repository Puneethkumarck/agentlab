package com.agentlab.platform.stage;

import static com.agentlab.platform.run.RunFixtures.workflow;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.advisor.ModelFallbackFixtures;
import com.agentlab.platform.guard.Guard;
import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.guard.InjectionMarkerGuard;
import com.agentlab.platform.guard.PiiGuard;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.stage.Berths.Cargo;
import com.agentlab.platform.stage.Berths.Ship;
import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.recording.StageRequest;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import lombok.NoArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;

import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;

@NoArgsConstructor(access = PRIVATE)
public final class StageFixtures {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static final String VALID =
      "{\"ships\":[{\"name\":\"Alba\",\"cargo\":\"GRAIN\"}],\"free\":2}";
  public static final Berths BERTHS = new Berths(List.of(new Ship("Alba", Cargo.GRAIN)), 2, null);
  public static final String WITHOUT_FREE = "{\"ships\":[]}";
  public static final String MISSING_FREE = "required property 'free' not found";
  public static final String TOO_MANY_FREE = "{\"ships\":[],\"free\":9}";
  public static final String FREE_RULE = "free is 9, but the harbour has 5 berths";
  public static final List<Message> MESSAGES =
      List.of(new SystemMessage("You list berths."), new UserMessage("Who is in the harbour?"));

  public static final StageInput INPUT = StageInput.items(List.of(1, 2));

  public static ModelRecording recordingOfBerths(StageInput... inputs) {
    return ModelRecording.of(
        "berths",
        "Who is in the harbour?",
        LocalDate.parse("2026-12-19"),
        Arrays.stream(inputs).map(input -> new StageRequest("berths", input.toString())).toList(),
        IntStream.rangeClosed(1, inputs.length)
            .mapToObj(free -> JSON.readTree(endTurn("{\"ships\":[],\"free\":%d}".formatted(free))))
            .toList());
  }

  public static StageReply<Berths> free(int berths) {
    return new StageReply.Valid<>(new Berths(List.of(), berths, null));
  }

  public static List<StageReply<Berths>> callAtOnce(StageCaller stages, int times) {
    var run = runOfSteps(times);
    var calls =
        IntStream.range(0, times)
            .mapToObj(call ->
                CompletableFuture.supplyAsync(() -> stages.call(run, MESSAGES, INPUT, berths())))
            .toList();
    return calls.stream().map(CompletableFuture::join).toList();
  }

  public static void screenAndAnswer(RunContext run, StageCaller screening, StageCaller answering) {
    screening.call(run, MESSAGES, INPUT, berths());
    answering.call(run, MESSAGES, INPUT, berths());
  }

  public static StageOutput<Berths> berths() {
    return StageOutput.of("berths", Berths.class, StageFixtures::problems);
  }

  public static StageCaller caller(ChatModel model, Guardrails guardrails) {
    return caller(model, guardrails, options());
  }

  public static StageCaller caller(ChatModel model, Guardrails guardrails, ChatOptions options) {
    return new StageCaller(
        ChatClient.builder(model),
        ModelFallbackFixtures.fallbackAdvisor(
            CircuitBreaker.ofDefaults("stage"), new SimpleMeterRegistry()),
        new GuardAdvisor(guardrails),
        options);
  }

  public static ChatModel slow(ChatModel model, AtomicLong clock, Duration time) {
    return new ChatModel() {
      @Override
      public ChatResponse call(Prompt prompt) {
        clock.addAndGet(time.toNanos());
        return model.call(prompt);
      }

      @Override
      public ChatOptions getOptions() {
        return model.getOptions();
      }
    };
  }

  public static Guardrails guardrails() {
    return new Guardrails(
        List.of(new InjectionMarkerGuard()),
        List.of(new PiiGuard(), new InjectionMarkerGuard()),
        Duration.ofSeconds(1),
        event -> {});
  }

  public static Guardrails callingBetweenReplyAndSave(Runnable otherCall) {
    var called = new AtomicBoolean();
    return new Guardrails(
        List.of(),
        List.of(new CallingGuard(called, otherCall)),
        Duration.ofSeconds(10),
        event -> {});
  }

  private record CallingGuard(AtomicBoolean called, Runnable otherCall) implements Guard {

    @Override
    public String name() {
      return "calling";
    }

    @Override
    public Optional<String> check(String text) {
      if (called.compareAndSet(false, true)) {
        otherCall.run();
      }
      return Optional.empty();
    }
  }

  public static ChatOptions options() {
    return AnthropicChatOptions.builder().model(ModelFallbackFixtures.PRIMARY).build();
  }

  public static RunContext runOfSteps(int maxSteps) {
    var defaults = RunBudget.defaults();
    return workflow(new RunBudget(maxSteps, defaults.tokenBudget(), defaults.timeout()));
  }

  private static List<String> problems(Berths berths) {
    return berths.free() > 5
        ? List.of("free is %d, but the harbour has 5 berths".formatted(berths.free()))
        : List.of();
  }
}
