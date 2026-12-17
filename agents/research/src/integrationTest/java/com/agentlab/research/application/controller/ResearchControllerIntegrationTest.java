package com.agentlab.research.application.controller;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR_SOURCE;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.json.JsonCompareMode.STRICT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agentlab.platform.run.RunId;
import com.agentlab.research.domain.question.Question;
import com.agentlab.research.domain.report.Citation;
import com.agentlab.research.domain.report.ResearchReport;
import com.agentlab.research.domain.research.ResearchResult;
import com.agentlab.research.domain.research.ResearchService;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ResearchController.class)
@Import(ResearchResponseMapper.class)
class ResearchControllerIntegrationTest {

  private static final RunId RUN_ID =
      new RunId(UUID.fromString("3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b"));

  @Autowired private MockMvc mvc;
  @MockitoBean private ResearchService service;

  @Test
  void shouldReturnAnsweredReport() throws Exception {
    // given
    given(service.ask(new Question("What is 100 NOK in EUR today?")))
        .willReturn(
            ResearchResult.answered(
                RUN_ID,
                new ResearchReport(
                    "100 NOK is 8.51 EUR.", List.of(new Citation(0)), List.of(NOK_EUR_SOURCE))));

    // when/then
    mvc.perform(
            post("/v1/questions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"What is 100 NOK in EUR today?\"}"))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {"outcome":"ANSWERED","errorCode":null,"runId":"3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b",
                     "report":{"answer":"100 NOK is 8.51 EUR.","citations":[{"source":0}],
                     "sources":[{"kind":"exchange_rate","currencyPair":"NOK/EUR","rate":0.0851,
                     "rateDate":"2026-12-16","fetchedAt":"2026-12-17T09:30:00Z"}]}}\
                    """,
                    STRICT));
  }

  @Test
  void shouldReturnInvalidAnswerWithCodeAndNoReport() throws Exception {
    // given
    given(service.ask(new Question("What is 100 NOK in EUR today?")))
        .willReturn(ResearchResult.invalidAnswer(RUN_ID));

    // when/then
    mvc.perform(
            post("/v1/questions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"What is 100 NOK in EUR today?\"}"))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {"outcome":"INVALID_ANSWER","errorCode":"AGL-RES-0003",
                     "runId":"3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b","report":null}\
                    """,
                    STRICT));
  }
}
