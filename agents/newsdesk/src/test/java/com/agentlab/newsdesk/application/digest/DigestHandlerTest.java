package com.agentlab.newsdesk.application.digest;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.NOT_READY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.PARTIAL_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.TOO_MANY_GAPS_DAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.newsdesk.domain.digest.DigestEngine;
import com.agentlab.newsdesk.domain.digest.DigestQuery;
import com.agentlab.newsdesk.domain.digest.DigestResult;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.FinishedRun;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.exceptions.NewsDayNotCapturedException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayNotReadyException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayTooManyGapsException;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;
import com.agentlab.platform.run.RunId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DigestHandlerTest {

  private static final LocalDate DATE = LocalDate.parse("2026-02-10");
  private static final DigestQuery QUERY = new DigestQuery(DATE, Variant.BASELINE, false);
  private static final DigestRun RUN = new DigestRun.NotFound(RunId.random());

  @Mock private NewsDayProvider newsDays;
  @Mock private DigestEngine engine;
  @InjectMocks private DigestHandler handler;

  static Stream<Arguments> refusals() {
    return Stream.of(
        arguments(new NewsDayState.NotCaptured(DATE), NewsDayNotCapturedException.class),
        arguments(NOT_READY_DAY, NewsDayNotReadyException.class),
        arguments(TOO_MANY_GAPS_DAY, NewsDayTooManyGapsException.class));
  }

  @ParameterizedTest
  @MethodSource("refusals")
  void shouldRefuseADayBeforeAnyRun(NewsDayState state, Class<? extends Throwable> refusal) {
    // given
    given(newsDays.newsDay(DATE)).willReturn(state);

    // when/then
    assertThatThrownBy(() -> handler.digest(QUERY)).isInstanceOf(refusal);
    then(engine).shouldHaveNoInteractions();
  }

  @Test
  void shouldListNoGapsForACompleteDay() {
    // given
    given(newsDays.newsDay(DATE)).willReturn(ORDINARY_DAY);
    given(engine.digest(dayOf(ORDINARY_DAY), Variant.BASELINE, false))
        .willReturn(new FinishedRun(RUN, null));

    // when
    var result = handler.digest(QUERY);

    // then
    assertThat(result).isEqualTo(new DigestResult(RUN, null, null, List.of()));
  }

  @Test
  void shouldAddTheGapsOfAPartialDay() {
    // given
    given(newsDays.newsDay(DATE)).willReturn(PARTIAL_DAY);
    given(engine.digest(dayOf(PARTIAL_DAY), Variant.BASELINE, false))
        .willReturn(new FinishedRun(RUN, null));

    // when
    var result = handler.digest(QUERY);

    // then
    assertThat(result)
        .isEqualTo(new DigestResult(RUN, null, null, ((NewsDayState.Partial) PARTIAL_DAY).gaps()));
  }

  @Test
  void shouldNameTheEarlierRunAndPassFreshOn() {
    // given
    var earlier = RunId.random();
    given(newsDays.newsDay(DATE)).willReturn(ORDINARY_DAY);
    given(engine.digest(dayOf(ORDINARY_DAY), Variant.BASELINE, true))
        .willReturn(new FinishedRun(RUN, earlier));

    // when
    var result = handler.digest(new DigestQuery(DATE, Variant.BASELINE, true));

    // then
    assertThat(result).isEqualTo(new DigestResult(RUN, earlier, null, List.of()));
  }

  @Test
  void shouldAddTheGapsOfAPartialDayToAStoredResult() {
    // given
    var builtAt = Instant.parse("2026-03-13T06:00:00Z");
    given(newsDays.newsDay(DATE)).willReturn(PARTIAL_DAY);
    given(engine.digest(dayOf(PARTIAL_DAY), Variant.BASELINE, false))
        .willReturn(new FinishedRun(RUN, null, builtAt));

    // when
    var result = handler.digest(QUERY);

    // then
    assertThat(result)
        .isEqualTo(
            new DigestResult(RUN, null, builtAt, ((NewsDayState.Partial) PARTIAL_DAY).gaps()));
  }
}
