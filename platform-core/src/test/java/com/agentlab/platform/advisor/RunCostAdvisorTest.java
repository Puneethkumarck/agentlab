package com.agentlab.platform.advisor;

import static com.agentlab.platform.advisor.ChatClientFixtures.ask;
import static com.agentlab.platform.advisor.ChatClientFixtures.client;
import static com.agentlab.platform.advisor.ChatClientFixtures.tool;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.FALLBACK;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.PRIMARY;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.fallbackAdvisor;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.transientFailures;
import static com.agentlab.platform.advisor.RunBudgetFixtures.withUsage;
import static com.agentlab.platform.run.RunFixtures.run;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCall;
import static java.math.BigDecimal.ONE;
import static java.math.BigDecimal.TWO;
import static java.math.BigDecimal.ZERO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.advisor.ModelFallbackFixtures.RoutingModel;
import com.agentlab.platform.run.ModelPrice;
import com.agentlab.platform.run.ModelPrices;
import com.agentlab.platform.test.model.ScriptedChatModel;
import com.agentlab.platform.test.model.ScriptedChatModel.Turn;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.Test;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

class RunCostAdvisorTest {

  private static final int MILLION = 1_000_000;

  private final List<BigDecimal> spent = new CopyOnWriteArrayList<>();
  private final RunCostAdvisor cost =
      new RunCostAdvisor(
          new ModelPrices(
              Map.of(
                  PRIMARY, new ModelPrice(TWO, ZERO, ZERO, ZERO),
                  FALLBACK, new ModelPrice(ONE, ZERO, ZERO, ZERO))),
          spent::add);
  private final ModelFallbackAdvisor fallback =
      fallbackAdvisor(CircuitBreaker.ofDefaults("test"), new SimpleMeterRegistry());

  @Test
  void shouldReportTheCostOfEachCallOfTheToolLoop() {
    // given
    var model =
        ScriptedChatModel.replying(
            withUsage(toolCall("c1", "search", "{}"), MILLION, 0),
            withUsage(text("done"), 3 * MILLION, 0));

    // when
    ask(
        model,
        ToolCallingChatOptions.builder().model(PRIMARY),
        run(),
        List.of(tool("search")),
        Map.of(),
        fallback,
        cost);

    // then
    assertThat(spent)
        .usingElementComparator(BigDecimal::compareTo)
        .containsExactly(TWO, BigDecimal.valueOf(6));
  }

  @Test
  void shouldReportACallOfTheFallbackModelAtItsPrice() {
    // given
    var model =
        new RoutingModel(
            ScriptedChatModel.scripted(transientFailures(4)),
            ScriptedChatModel.replying(withUsage(text("done"), MILLION, 0)));

    // when
    ask(
        model,
        ToolCallingChatOptions.builder().model(PRIMARY),
        run(),
        List.of(),
        Map.of(),
        fallback,
        cost);

    // then
    assertThat(spent).usingElementComparator(BigDecimal::compareTo).containsExactly(ONE);
  }

  @Test
  void shouldReportWhatWasSpentBeforeACallThatFails() {
    // given
    var model =
        ScriptedChatModel.scripted(
            Turn.of(withUsage(toolCall("c1", "search", "{}"), MILLION, 0)),
            Turn.failure(new IllegalStateException("refused")));

    // when/then
    assertThatThrownBy(() ->
            ask(
                model,
                ToolCallingChatOptions.builder().model(PRIMARY),
                run(),
                List.of(tool("search")),
                Map.of(),
                fallback,
                cost))
        .isInstanceOf(IllegalStateException.class);
    assertThat(spent).usingElementComparator(BigDecimal::compareTo).containsExactly(TWO);
  }

  @Test
  void shouldReportNothingOutsideARun() {
    // given
    var model = ScriptedChatModel.replying(text("done"));

    // when
    client(model).prompt().user("question").advisors(cost).call().content();

    // then
    assertThat(spent).isEmpty();
  }
}
