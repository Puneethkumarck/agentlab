package com.agentlab.repodesk.domain.spending;

import static java.math.BigDecimal.ONE;
import static java.math.BigDecimal.TWO;
import static java.math.BigDecimal.ZERO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.repodesk.domain.exceptions.DatabaseUnavailableException;
import com.agentlab.repodesk.test.config.MovableClock;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
class DailyCapTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 3, 5);
  private static final LocalDate TOMORROW = LocalDate.of(2026, 3, 6);
  private static final BigDecimal FIVE = new BigDecimal("5");
  private static final DatabaseUnavailableException AWAY =
      DatabaseUnavailableException.of(new IllegalStateException("away"));

  private final MovableClock clock = new MovableClock(Instant.parse("2026-03-05T23:59:59Z"));

  @Mock private SpendingRepository spending;

  private DailyCap cap;

  @BeforeEach
  void setUp() {
    cap = new DailyCap(spending, clock, FIVE);
  }

  @ParameterizedTest
  @CsvSource({"4.999999, false", "5, true", "5.000001, true"})
  void shouldBeReachedFromTheCapOn(BigDecimal spent, boolean expected) {
    // given
    given(spending.spentOn(TODAY)).willReturn(spent);

    // when
    var reached = cap.reachedOn();

    // then
    assertThat(reached.isPresent()).isEqualTo(expected);
  }

  @Test
  void shouldNameTheDayOnWhichItIsReached() {
    // given
    given(spending.spentOn(TODAY)).willReturn(FIVE);

    // when
    var reached = cap.reachedOn();

    // then
    assertThat(reached).contains(TODAY);
  }

  @Test
  void shouldStartAgainOnTheNextUtcDay() {
    // given
    given(spending.add(TODAY, FIVE)).willReturn(FIVE);
    given(spending.spentOn(TOMORROW)).willReturn(ZERO);
    cap.spend(FIVE);
    clock.advance(Duration.ofSeconds(1));

    // when
    var reached = cap.reachedOn();

    // then
    assertThat(reached).isEmpty();
  }

  @Test
  void shouldNotSaveACallThatCostsNothing() {
    // when
    cap.spend(ZERO);

    // then
    then(spending).shouldHaveNoInteractions();
  }

  @Test
  void shouldCountWhatItCouldNotSave() {
    // given
    given(spending.add(TODAY, FIVE)).willThrow(AWAY);
    given(spending.spentOn(TODAY)).willThrow(AWAY);
    cap.spend(FIVE);

    // when
    var reached = cap.reachedOn();

    // then
    assertThat(reached).contains(TODAY);
  }

  @Test
  void shouldGoOnWithTheLastKnownTotalWhileTheDatabaseIsAway() {
    // given
    given(spending.add(TODAY, FIVE)).willReturn(FIVE);
    given(spending.spentOn(TODAY)).willThrow(AWAY);
    cap.spend(FIVE);

    // when
    var reached = cap.reachedOn();

    // then
    assertThat(reached).contains(TODAY);
  }

  @Test
  void shouldSaveLaterWhatItCouldNotSave() {
    // given
    given(spending.add(TODAY, ONE)).willThrow(AWAY);
    given(spending.add(TODAY, TWO)).willReturn(TWO);
    cap.spend(ONE);

    // when
    cap.spend(ONE);

    // then
    then(spending).should().add(TODAY, TWO);
  }

  @Test
  void shouldSaveWhatWasSpentYesterdayForYesterday() {
    // given
    given(spending.add(TODAY, ONE)).willThrow(AWAY).willReturn(ONE);
    given(spending.add(TOMORROW, TWO)).willReturn(TWO);
    cap.spend(ONE);
    clock.advance(Duration.ofSeconds(1));

    // when
    cap.spend(TWO);

    // then
    then(spending).should().add(TOMORROW, TWO);
  }

  @Test
  void shouldLogOnceThatItIsReached(CapturedOutput output) {
    // given
    given(spending.add(TODAY, FIVE)).willReturn(FIVE);
    given(spending.add(TODAY, ONE)).willReturn(new BigDecimal("6"));
    cap.spend(FIVE);

    // when
    cap.spend(ONE);

    // then
    assertThat(output.getAll())
        .containsOnlyOnce("Daily cap reached day=2026-03-05 spentUsd=5 capUsd=5");
  }

  @Test
  void shouldKeepTodaysTotalWhenYesterdaysSpendingIsSavedLate() {
    // given
    given(spending.add(TODAY, ONE)).willThrow(AWAY).willThrow(AWAY).willReturn(ONE);
    given(spending.spentOn(TOMORROW)).willReturn(FIVE).willThrow(AWAY);
    cap.spend(ONE);
    clock.advance(Duration.ofSeconds(1));
    cap.reachedOn();

    // when
    var reached = cap.reachedOn();

    // then
    assertThat(reached).contains(TOMORROW);
  }

  @Test
  void shouldLogACapThatWasReachedBeforeItStarted(CapturedOutput output) {
    // given
    given(spending.spentOn(TODAY)).willReturn(FIVE);
    cap.reachedOn();

    // when
    cap.reachedOn();

    // then
    assertThat(output.getAll())
        .containsOnlyOnce("Daily cap reached day=2026-03-05 spentUsd=5 capUsd=5");
  }
}
