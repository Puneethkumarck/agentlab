package com.agentlab.newsdesk.application.controller;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.item;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.NOT_READY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.PARTIAL_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.TOO_MANY_GAPS_DAY;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.json.JsonCompareMode.STRICT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agentlab.newsdesk.application.config.ApiProperties;
import com.agentlab.newsdesk.application.controller.mapper.DigestMapperImpl;
import com.agentlab.newsdesk.application.digest.DigestHandler;
import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.newsdesk.domain.digest.Digest;
import com.agentlab.newsdesk.domain.digest.DigestEngine;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.FinishedRun;
import com.agentlab.newsdesk.domain.digest.Story;
import com.agentlab.newsdesk.domain.digest.Topic;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.exceptions.DigestStillRunningException;
import com.agentlab.newsdesk.domain.exceptions.ModelServerException;
import com.agentlab.newsdesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

import java.time.Instant;
import java.time.LocalDate;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(DigestController.class)
@Import({DigestMapperImpl.class, DigestHandler.class})
@EnableConfigurationProperties(ApiProperties.class)
@TestPropertySource(properties = "application.api.error-docs-url=https://docs.test/errors")
class DigestControllerIntegrationTest {

  private static final RunId RUN_ID =
      new RunId(UUID.fromString("3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b"));
  private static final RunId EARLIER =
      new RunId(UUID.fromString("11111111-2222-3333-4444-555555555555"));
  private static final LocalDate DATE = LocalDate.parse("2026-02-10");
  private static final String BODY = "{\"date\":\"2026-02-10\"}";

  @Autowired private MockMvc mvc;
  @MockitoBean private NewsDayProvider newsDays;
  @MockitoBean private DigestEngine engine;

  static Stream<Arguments> runsWithoutDigest() {
    return Stream.of(
        arguments(
            new DigestRun.NotFound(RUN_ID),
            """
            {"outcome":"NOT_FOUND","errorCode":"AGL-NWS-0005","stage":null,"digest":null,
             "runId":"3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b","resumedFrom":null,"stored":false,"builtAt":null,"feedsWithGap":["authority","tollgate"]}\
            """),
        arguments(
            new DigestRun.InvalidAnswer(RUN_ID, "digest"),
            """
            {"outcome":"INVALID_ANSWER","errorCode":"AGL-NWS-0001","stage":"digest","digest":null,
             "runId":"3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b","resumedFrom":null,"stored":false,"builtAt":null,"feedsWithGap":null}\
            """),
        arguments(
            new DigestRun.Stopped(RUN_ID, RunOutcome.TIMEOUT),
            """
            {"outcome":"TIMEOUT","errorCode":"AGL-NWS-0008","stage":null,"digest":null,
             "runId":"3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b","resumedFrom":null,"stored":false,"builtAt":null,"feedsWithGap":null}\
            """));
  }

  static Stream<Arguments> refusedDays() {
    return Stream.of(
        arguments(
            new NewsDayState.NotCaptured(DATE),
            400,
            """
            {"code":"AGL-NWS-0200","status":"Bad Request",
             "message":"The news day 2026-02-10 was not captured",
             "details":{"documentLink":"https://docs.test/errors#agl-nws-0200","errors":null}}\
            """),
        arguments(
            NOT_READY_DAY,
            409,
            """
            {"code":"AGL-NWS-0201","status":"Conflict",
             "message":"The news day 2026-04-07 is not ready yet; ask again later",
             "details":{"documentLink":"https://docs.test/errors#agl-nws-0201","errors":null}}\
            """),
        arguments(
            TOO_MANY_GAPS_DAY,
            400,
            """
            {"code":"AGL-NWS-0202","status":"Bad Request",
             "message":"The news day 2026-03-31 has a gap in more than the allowed share of its feeds",
             "details":{"documentLink":"https://docs.test/errors#agl-nws-0202",
             "errors":{"feeds":["settlements","tollgate"]}}}\
            """));
  }

  static Stream<Arguments> invalidRequests() {
    return Stream.of(
        arguments(
            "{}",
            """
            {"code":"AGL-NWS-0003","status":"Bad Request","message":"Request validation failed",
             "details":{"documentLink":"https://docs.test/errors#agl-nws-0003",
             "errors":{"date":["must not be null"]}}}\
            """),
        arguments(
            "{\"date\":\"yesterday\"}",
            """
            {"code":"AGL-NWS-0003","status":"Bad Request","message":"Malformed request body",
             "details":{"documentLink":"https://docs.test/errors#agl-nws-0003","errors":null}}\
            """),
        arguments(
            "{\"date\":\"2026-02-10\",\"variant\":\"unknown\"}",
            """
            {"code":"AGL-NWS-0203","status":"Bad Request",
             "message":"Unknown variant; the variants are: baseline, chain, route, parallel, orchestrator-workers, evaluator-optimizer",
             "details":{"documentLink":"https://docs.test/errors#agl-nws-0203","errors":null}}\
            """));
  }

  static Stream<Arguments> refusedRequests() {
    return Stream.of(
        arguments(
            post("/v1/digests").contentType(MediaType.TEXT_PLAIN).content(BODY),
            HttpStatus.UNSUPPORTED_MEDIA_TYPE),
        arguments(
            post("/v1/digests")
                .contentType(MediaType.TEXT_PLAIN)
                .accept(MediaType.APPLICATION_XML)
                .content(BODY),
            HttpStatus.NOT_ACCEPTABLE),
        arguments(
            post("/v1/digests")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_XML)
                .content(BODY),
            HttpStatus.NOT_ACCEPTABLE),
        arguments(
            post("/v1/digests")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_XML)
                .content("{}"),
            HttpStatus.NOT_ACCEPTABLE),
        arguments(get("/v1/digests").accept(MediaType.TEXT_PLAIN), HttpStatus.METHOD_NOT_ALLOWED),
        arguments(get("/v1/unknown").accept(MediaType.TEXT_PLAIN), HttpStatus.NOT_FOUND));
  }

  static Stream<Arguments> modelFailures() {
    return Stream.of(
        arguments(
            ModelUnavailableException.forRun(RUN_ID, new IllegalStateException("upstream detail")),
            503,
            """
            {"code":"AGL-NWS-0002","status":"Service Unavailable",
             "message":"The model is unavailable; retry later",
             "details":{"documentLink":"https://docs.test/errors#agl-nws-0002",
             "errors":{"runId":["3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b"]}}}\
            """),
        arguments(
            ModelServerException.forRun(RUN_ID, new IllegalStateException("upstream detail")),
            500,
            """
            {"code":"AGL-NWS-0004","status":"Internal Server Error",
             "message":"Internal Server Error",
             "details":{"documentLink":"https://docs.test/errors#agl-nws-0004","errors":null}}\
            """),
        arguments(
            new IllegalStateException("upstream detail"),
            500,
            """
            {"code":"AGL-NWS-0004","status":"Internal Server Error",
             "message":"Internal Server Error",
             "details":{"documentLink":"https://docs.test/errors#agl-nws-0004","errors":null}}\
            """));
  }

  @Test
  void shouldReturnAnsweredDigest() throws Exception {
    // given
    given(newsDays.newsDay(DATE)).willReturn(ORDINARY_DAY);
    given(engine.digest(dayOf(ORDINARY_DAY), Variant.CHAIN, false))
        .willReturn(
            new FinishedRun(
                new DigestRun.Answered(
                    RUN_ID,
                    new Digest(
                        List.of(
                            new Story(
                                Category.REGULATION,
                                List.of(Topic.STABLECOIN, Topic.ONCHAIN_PAYMENTS),
                                "Wallets must be recoverable.",
                                List.of(item(ORDINARY_DAY, 1)))),
                        0,
                        true)),
                EARLIER));

    // when
    var response =
        mvc.perform(post("/v1/digests").contentType(MediaType.APPLICATION_JSON).content(BODY));

    // then
    response
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {"outcome":"ANSWERED","errorCode":null,"stage":null,"feedsWithGap":[],
                     "runId":"3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b",
                     "resumedFrom":"11111111-2222-3333-4444-555555555555","stored":false,"builtAt":null,
                     "digest":{"storiesNotShown":0,"storiesNotShownApproximate":true,
                     "stories":[{"category":"REGULATION","topics":["STABLECOIN","ONCHAIN_PAYMENTS"],
                     "summary":"Wallets must be recoverable.",
                     "citations":[{"item":1,"feed":"settlements","title":"Principles for wallet recovery",
                     "link":"https://settlements.example/wallet-recovery"}]}]}}\
                    """,
                    STRICT));
  }

  @Test
  void shouldSayWhenAStoredResultWasBuilt() throws Exception {
    // given
    given(newsDays.newsDay(DATE)).willReturn(PARTIAL_DAY);
    given(engine.digest(dayOf(PARTIAL_DAY), Variant.CHAIN, false))
        .willReturn(
            new FinishedRun(
                new DigestRun.NotFound(RUN_ID), null, Instant.parse("2026-02-11T06:00:00Z")));

    // when
    var response =
        mvc.perform(post("/v1/digests").contentType(MediaType.APPLICATION_JSON).content(BODY));

    // then
    response
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {"outcome":"NOT_FOUND","errorCode":"AGL-NWS-0005","stage":null,"digest":null,
                     "runId":"3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b","resumedFrom":null,
                     "stored":true,"builtAt":"2026-02-11T06:00:00Z",
                     "feedsWithGap":["authority","tollgate"]}\
                    """,
                    STRICT));
  }

  @ParameterizedTest
  @MethodSource("runsWithoutDigest")
  void shouldReturnARunWithoutDigest(DigestRun run, String expected) throws Exception {
    // given
    given(newsDays.newsDay(DATE)).willReturn(PARTIAL_DAY);
    given(engine.digest(dayOf(PARTIAL_DAY), Variant.CHAIN, false))
        .willReturn(new FinishedRun(run, null));

    // when
    var response =
        mvc.perform(post("/v1/digests").contentType(MediaType.APPLICATION_JSON).content(BODY));

    // then
    response.andExpect(status().isOk()).andExpect(content().json(expected, STRICT));
  }

  @ParameterizedTest
  @MethodSource("refusedDays")
  void shouldRefuseADayWithoutARun(NewsDayState state, int status, String expected)
      throws Exception {
    // given
    given(newsDays.newsDay(DATE)).willReturn(state);

    // when
    var response =
        mvc.perform(post("/v1/digests").contentType(MediaType.APPLICATION_JSON).content(BODY));

    // then
    response
        .andExpect(status().is(status))
        .andExpect(content().contentType(MediaType.APPLICATION_JSON))
        .andExpect(content().json(expected, STRICT));
    then(engine).shouldHaveNoInteractions();
  }

  @ParameterizedTest
  @MethodSource("invalidRequests")
  void shouldRejectAnInvalidRequestWithoutARun(String body, String expected) throws Exception {
    // when
    var response =
        mvc.perform(post("/v1/digests").contentType(MediaType.APPLICATION_JSON).content(body));

    // then
    response
        .andExpect(status().isBadRequest())
        .andExpect(content().contentType(MediaType.APPLICATION_JSON))
        .andExpect(content().json(expected, STRICT));
    then(engine).shouldHaveNoInteractions();
  }

  @ParameterizedTest
  @MethodSource("modelFailures")
  void shouldAnswerAModelFailureWithoutItsDetail(
      RuntimeException failure, int status, String expected) throws Exception {
    // given
    given(newsDays.newsDay(DATE)).willReturn(ORDINARY_DAY);
    given(engine.digest(dayOf(ORDINARY_DAY), Variant.CHAIN, false)).willThrow(failure);

    // when
    var response =
        mvc.perform(post("/v1/digests").contentType(MediaType.APPLICATION_JSON).content(BODY));

    // then
    response
        .andExpect(status().is(status))
        .andExpect(content().contentType(MediaType.APPLICATION_JSON))
        .andExpect(content().json(expected, STRICT));
  }

  @ParameterizedTest
  @MethodSource("refusedRequests")
  void shouldAnswerARequestSpringRefusesWithTheSharedErrorBodyAsJson(
      MockHttpServletRequestBuilder request, HttpStatus status) throws Exception {
    // when
    var response = mvc.perform(request);

    // then
    response
        .andExpect(status().is(status.value()))
        .andExpect(content().contentType(MediaType.APPLICATION_JSON))
        .andExpect(
            content()
                .json(
                    """
                    {"code":"AGL-NWS-0003","status":"%1$s","message":"%1$s",
                     "details":{"documentLink":"https://docs.test/errors#agl-nws-0003","errors":null}}\
                    """
                        .formatted(status.getReasonPhrase()),
                    STRICT));
    then(newsDays).shouldHaveNoInteractions();
    then(engine).shouldHaveNoInteractions();
  }

  @Test
  void shouldRefuseAFreshRequestWhileTheSameOneRuns() throws Exception {
    // given
    given(newsDays.newsDay(DATE)).willReturn(ORDINARY_DAY);
    given(engine.digest(dayOf(ORDINARY_DAY), Variant.CHAIN, true))
        .willThrow(DigestStillRunningException.on(DATE, new IllegalStateException("held")));

    // when
    var response =
        mvc.perform(
            post("/v1/digests")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"date\":\"2026-02-10\",\"fresh\":true}"));

    // then
    response
        .andExpect(status().isConflict())
        .andExpect(
            content()
                .json(
                    """
                    {"code":"AGL-NWS-0204","status":"Conflict",
                     "message":"The same digest of 2026-02-10 is still running; ask again later",
                     "details":{"documentLink":"https://docs.test/errors#agl-nws-0204","errors":null}}\
                    """,
                    STRICT));
  }
}
