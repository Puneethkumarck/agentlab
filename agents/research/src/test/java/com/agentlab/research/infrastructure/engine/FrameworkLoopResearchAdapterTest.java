package com.agentlab.research.infrastructure.engine;

import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCall;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FIXED_CLOCK;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR_RATE_ON_RATE_DATE;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR_SOURCE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.model.ScriptedChatModel;
import com.agentlab.research.application.config.ResearchProperties;
import com.agentlab.research.domain.exchange.ExchangeRateLookup;
import com.agentlab.research.domain.exchange.ExchangeRateProvider;
import com.agentlab.research.domain.question.Question;
import com.agentlab.research.domain.report.Citation;
import com.agentlab.research.domain.report.ReportValidator;
import com.agentlab.research.domain.report.ResearchReport;
import com.agentlab.research.domain.research.ResearchResult;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;

@ExtendWith(MockitoExtension.class)
class FrameworkLoopResearchAdapterTest {

  private static final Question QUESTION = new Question("What is 100 NOK in EUR today?");
  private static final String RATE_CALL = "{\"from\":\"NOK\",\"to\":\"EUR\",\"amount\":100}";
  private static final ResearchProperties PROPERTIES =
      new ResearchProperties(
          new ResearchProperties.Model("scripted", "scripted-model", 1024, "medium"),
          new ResearchProperties.Prompt("v1", "v1"),
          new ResearchProperties.Frankfurter("http://unused", Duration.ofSeconds(1)));

  @Mock private ExchangeRateProvider provider;

  @Test
  void shouldAnswerFromFinalAnswerCitingFetchedSource() {
    // given
    given(provider.rate(NOK_EUR, null)).willReturn(NOK_EUR_RATE_ON_RATE_DATE);
    var model =
        ScriptedChatModel.replying(
            toolCall("call-1", "exchange_rate", RATE_CALL),
            finalAnswer("{\"answer\":\"100 NOK is 8.51 EUR.\",\"citations\":[0]}"));

    // when
    var result = adapter(model).research(QUESTION);

    // then
    assertThat(result)
        .usingRecursiveComparison()
        .ignoringFields("runId")
        .isEqualTo(
            ResearchResult.answered(
                result.runId(),
                new ResearchReport(
                    "100 NOK is 8.51 EUR.", List.of(new Citation(0)), List.of(NOK_EUR_SOURCE))));
    assertThat(model.prompts()).hasSize(2);
  }

  @Test
  void shouldBeInvalidAnswerWhenModelEndsWithoutFinalAnswer() {
    // given
    var model = ScriptedChatModel.replying(text("100 NOK is about 8.5 EUR."));

    // when
    var result = adapter(model).research(QUESTION);

    // then
    assertThat(result.outcome()).isEqualTo(RunOutcome.INVALID_ANSWER);
    assertThat(result.report()).isNull();
  }

  @Test
  void shouldBeInvalidAnswerWhenCitationPointsToUnfetchedSource() {
    // given
    var model =
        ScriptedChatModel.replying(finalAnswer("{\"answer\":\"8.51 EUR.\",\"citations\":[3]}"));

    // when
    var result = adapter(model).research(QUESTION);

    // then
    assertThat(result.outcome()).isEqualTo(RunOutcome.INVALID_ANSWER);
    assertThat(result.report()).isNull();
  }

  private static ChatResponse finalAnswer(String reportJson) {
    return toolCall("call-final", "final_answer", "{\"report\":" + reportJson + "}");
  }

  private FrameworkLoopResearchAdapter adapter(ScriptedChatModel model) {
    return new FrameworkLoopResearchAdapter(
        ChatClient.create(model),
        new PromptRegistry(),
        new ModelOptionsFactory(PROPERTIES),
        new ExchangeRateTool(new ExchangeRateLookup(provider, FIXED_CLOCK)),
        new FinalAnswerTool(),
        new ReportValidator(),
        PROPERTIES);
  }
}
