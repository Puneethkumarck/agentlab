package com.agentlab.research.application.controller;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR_SOURCE;
import static com.agentlab.research.test.fixtures.WeatherFixtures.LISBON_NOW_SOURCE;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_SOURCE;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.json.JsonCompareMode.STRICT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.application.config.ApiProperties;
import com.agentlab.research.application.controller.mapper.ResearchMapperImpl;
import com.agentlab.research.domain.exceptions.ModelServerException;
import com.agentlab.research.domain.exceptions.ModelUnavailableException;
import com.agentlab.research.domain.question.Question;
import com.agentlab.research.domain.report.Citation;
import com.agentlab.research.domain.report.ResearchReport;
import com.agentlab.research.domain.research.ResearchEngine;
import com.agentlab.research.domain.research.ResearchRun;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

@WebMvcTest(ResearchController.class)
@Import(ResearchMapperImpl.class)
@EnableConfigurationProperties(ApiProperties.class)
@TestPropertySource(properties = "application.api.error-docs-url=https://docs.test/errors")
class ResearchControllerIntegrationTest {

  private static final RunId RUN_ID =
      new RunId(UUID.fromString("3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b"));
  private static final Question QUESTION = new Question("What is 100 NOK in EUR today?");
  private static final String QUESTION_BODY = "{\"question\":\"What is 100 NOK in EUR today?\"}";

  @Autowired private MockMvc mvc;
  @MockitoBean private ResearchEngine engine;

  static Stream<Arguments> refusedRequests() {
    return Stream.of(
        arguments(
            post("/v1/questions").contentType(MediaType.TEXT_PLAIN).content(QUESTION_BODY),
            HttpStatus.UNSUPPORTED_MEDIA_TYPE),
        arguments(get("/v1/questions").accept(MediaType.TEXT_PLAIN), HttpStatus.METHOD_NOT_ALLOWED),
        arguments(
            post("/v1/questions")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_XML)
                .content(QUESTION_BODY),
            HttpStatus.NOT_ACCEPTABLE),
        arguments(get("/v1/questions"), HttpStatus.METHOD_NOT_ALLOWED),
        arguments(get("/v1/unknown"), HttpStatus.NOT_FOUND));
  }

  static Stream<RuntimeException> internalFailures() {
    var detail = new IllegalStateException("upstream detail");
    return Stream.of(ModelServerException.forRun(RUN_ID, detail), detail);
  }

  @Test
  void shouldReturnAnsweredReport() throws Exception {
    // given
    given(engine.research(QUESTION))
        .willReturn(
            new ResearchRun.Answered(
                RUN_ID,
                new ResearchReport(
                    "100 NOK is 8.51 EUR.", List.of(new Citation(0)), List.of(NOK_EUR_SOURCE))));

    // when
    var response =
        mvc.perform(
            post("/v1/questions").contentType(MediaType.APPLICATION_JSON).content(QUESTION_BODY));

    // then
    response
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {"outcome":"ANSWERED","errorCode":null,"runId":"3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b","missingPart":null,
                     "report":{"answer":"100 NOK is 8.51 EUR.","citations":[{"source":0}],
                     "sources":[{"kind":"exchange_rate","provider":"frankfurter.dev (European Central Bank)",
                     "currencyPair":"NOK/EUR","rate":0.0851,"rateDate":"2026-12-16",
                     "fetchedAt":"2026-12-17T09:30:00Z"}]}}\
                    """,
                    STRICT));
  }

  @Test
  void shouldReturnWikipediaSourceWithUrlAndRevision() throws Exception {
    // given
    given(engine.research(QUESTION))
        .willReturn(
            new ResearchRun.Answered(
                RUN_ID,
                new ResearchReport(
                    "It opened on 22 May 1998.",
                    List.of(new Citation(0)),
                    List.of(OCEANARIUM_SOURCE))));

    // when
    var response =
        mvc.perform(
            post("/v1/questions").contentType(MediaType.APPLICATION_JSON).content(QUESTION_BODY));

    // then
    response
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {"outcome":"ANSWERED","errorCode":null,"runId":"3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b","missingPart":null,
                     "report":{"answer":"It opened on 22 May 1998.","citations":[{"source":0}],
                     "sources":[{"kind":"wikipedia","provider":"en.wikipedia.org","title":"Lisbon Oceanarium",
                     "url":"https://en.wikipedia.org/wiki/Lisbon_Oceanarium","revisionId":1268234567,
                     "fetchedAt":"2026-12-17T09:30:00Z"}]}}\
                    """,
                    STRICT));
  }

  @Test
  void shouldReturnWeatherSourceWithResolvedPlace() throws Exception {
    // given
    given(engine.research(QUESTION))
        .willReturn(
            new ResearchRun.Answered(
                RUN_ID,
                new ResearchReport(
                    "It is 14.2 °C.", List.of(new Citation(0)), List.of(LISBON_NOW_SOURCE))));

    // when
    var response =
        mvc.perform(
            post("/v1/questions").contentType(MediaType.APPLICATION_JSON).content(QUESTION_BODY));

    // then
    response
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {"outcome":"ANSWERED","errorCode":null,"runId":"3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b","missingPart":null,
                     "report":{"answer":"It is 14.2 °C.","citations":[{"source":0}],
                     "sources":[{"kind":"weather","provider":"open-meteo.com","place":"Lisbon, Lisbon, PT",
                     "country":"Portugal","latitude":38.71667,"longitude":-9.13333,"date":null,
                     "fetchedAt":"2026-12-17T09:30:00Z"}]}}\
                    """,
                    STRICT));
  }

  @Test
  void shouldReturnInvalidAnswerWithCodeAndNoReport() throws Exception {
    // given
    given(engine.research(QUESTION)).willReturn(new ResearchRun.InvalidAnswer(RUN_ID));

    // when
    var response =
        mvc.perform(
            post("/v1/questions").contentType(MediaType.APPLICATION_JSON).content(QUESTION_BODY));

    // then
    response
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {"outcome":"INVALID_ANSWER","errorCode":"AGL-RES-0001",
                     "runId":"3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b","missingPart":null,"report":null}\
                    """,
                    STRICT));
  }

  @Test
  void shouldReturnNotFoundWithMissingPartAndNoReport() throws Exception {
    // given
    given(engine.research(QUESTION))
        .willReturn(new ResearchRun.NotFound(RUN_ID, "the BTC/EUR exchange rate"));

    // when
    var response =
        mvc.perform(
            post("/v1/questions").contentType(MediaType.APPLICATION_JSON).content(QUESTION_BODY));

    // then
    response
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {"outcome":"NOT_FOUND","errorCode":"AGL-RES-0005",
                     "runId":"3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b","report":null,
                     "missingPart":"the BTC/EUR exchange rate"}\
                    """,
                    STRICT));
  }

  @Test
  void shouldReturnStoppedRunWithItsCodeAndNoReport() throws Exception {
    // given
    given(engine.research(QUESTION))
        .willReturn(new ResearchRun.Stopped(RUN_ID, RunOutcome.STAGNATED));

    // when
    var response =
        mvc.perform(
            post("/v1/questions").contentType(MediaType.APPLICATION_JSON).content(QUESTION_BODY));

    // then
    response
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {"outcome":"STAGNATED","errorCode":"AGL-RES-0009",
                     "runId":"3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b","report":null,
                     "missingPart":null}\
                    """,
                    STRICT));
  }

  @Test
  void shouldRejectOversizedQuestionWithoutModelCall() throws Exception {
    // given
    var body = "{\"question\":\"" + "a".repeat(2001) + "\"}";

    // when
    var response =
        mvc.perform(post("/v1/questions").contentType(MediaType.APPLICATION_JSON).content(body));

    // then
    response
        .andExpect(status().isBadRequest())
        .andExpect(
            content()
                .json(
                    """
                    {"code":"AGL-RES-0003","status":"Bad Request","message":"Request validation failed",
                     "details":{"documentLink":"https://docs.test/errors#agl-res-0003",
                     "errors":{"question":["size must be between 0 and 2000"]}}}\
                    """,
                    STRICT));
    then(engine).shouldHaveNoInteractions();
  }

  @Test
  void shouldAcceptQuestionAtSizeLimit() throws Exception {
    // given
    var question = new Question("a".repeat(2000));
    given(engine.research(question)).willReturn(new ResearchRun.InvalidAnswer(RUN_ID));

    // when
    var response =
        mvc.perform(
            post("/v1/questions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"" + question.text() + "\"}"));

    // then
    response.andExpect(status().isOk());
  }

  @Test
  void shouldRejectBlankQuestionWithoutModelCall() throws Exception {
    // when
    var response =
        mvc.perform(
            post("/v1/questions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\" \"}"));

    // then
    response
        .andExpect(status().isBadRequest())
        .andExpect(
            content()
                .json(
                    """
                    {"code":"AGL-RES-0003","status":"Bad Request","message":"Request validation failed",
                     "details":{"documentLink":"https://docs.test/errors#agl-res-0003",
                     "errors":{"question":["must not be blank"]}}}\
                    """,
                    STRICT));
    then(engine).shouldHaveNoInteractions();
  }

  @Test
  void shouldRejectMalformedBody() throws Exception {
    // when
    var response =
        mvc.perform(post("/v1/questions").contentType(MediaType.APPLICATION_JSON).content("{"));

    // then
    response
        .andExpect(status().isBadRequest())
        .andExpect(
            content()
                .json(
                    """
                    {"code":"AGL-RES-0003","status":"Bad Request","message":"Malformed request body",
                     "details":{"documentLink":"https://docs.test/errors#agl-res-0003","errors":null}}\
                    """,
                    STRICT));
  }

  @ParameterizedTest
  @MethodSource("refusedRequests")
  void shouldAnswerARequestSpringRefusesWithTheSharedErrorBody(
      RequestBuilder request, HttpStatus refusal) throws Exception {
    // when
    var response = mvc.perform(request);

    // then
    response
        .andExpect(status().is(refusal.value()))
        .andExpect(
            content()
                .json(
                    """
                    {"code":"AGL-RES-0003","status":"%1$s","message":"%1$s",
                     "details":{"documentLink":"https://docs.test/errors#agl-res-0003","errors":null}}\
                    """
                        .formatted(refusal.getReasonPhrase()),
                    STRICT));
    then(engine).shouldHaveNoInteractions();
  }

  @Test
  void shouldKeepTheHeadersOfARefusedMethod() throws Exception {
    // when
    var response = mvc.perform(get("/v1/questions"));

    // then
    response.andExpect(header().string("Allow", "POST"));
  }

  @ParameterizedTest
  @MethodSource("internalFailures")
  void shouldHideAnInternalFailureBehindSanitisedServerError(RuntimeException failure)
      throws Exception {
    // given
    given(engine.research(QUESTION)).willThrow(failure);

    // when
    var response =
        mvc.perform(
            post("/v1/questions").contentType(MediaType.APPLICATION_JSON).content(QUESTION_BODY));

    // then
    response
        .andExpect(status().isInternalServerError())
        .andExpect(
            content()
                .json(
                    """
                    {"code":"AGL-RES-0004","status":"Internal Server Error","message":"Internal Server Error",
                     "details":{"documentLink":"https://docs.test/errors#agl-res-0004","errors":null}}\
                    """,
                    STRICT));
  }

  @Test
  void shouldAnswerServiceUnavailableWithRunIdWhenModelIsUnavailable() throws Exception {
    // given
    given(engine.research(QUESTION))
        .willThrow(
            ModelUnavailableException.forRun(RUN_ID, new IllegalStateException("upstream detail")));

    // when
    var response =
        mvc.perform(
            post("/v1/questions").contentType(MediaType.APPLICATION_JSON).content(QUESTION_BODY));

    // then
    response
        .andExpect(status().isServiceUnavailable())
        .andExpect(
            content()
                .json(
                    """
                    {"code":"AGL-RES-0002","status":"Service Unavailable","message":"The model is unavailable; retry later",
                     "details":{"documentLink":"https://docs.test/errors#agl-res-0002","errors":{"runId":["%s"]}}}\
                    """
                        .formatted(RUN_ID.value()),
                    STRICT));
  }
}
