package com.agentlab.repodesk.infrastructure.telemetry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.spending.SpendingRepository;
import com.agentlab.repodesk.test.config.MovableClock;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SpendingMetersTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 3, 5);

  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
  private final MovableClock clock = new MovableClock(Instant.parse("2026-03-05T23:59:59Z"));

  @Mock private SpendingRepository spending;
  @Mock private RepodeskProperties properties;

  @BeforeEach
  void bind() {
    new SpendingMeters(spending, properties, clock).bindTo(meters);
  }

  @Test
  void shouldOnlyReadWhatWasSpentToday() {
    // given
    given(spending.spentOn(TODAY)).willReturn(new BigDecimal("2.41"));

    // when
    var spent = meters.get(SpendingMeters.TODAY).gauge().value();

    // then
    assertThat(spent).isEqualTo(2.41);
    then(spending).should().spentOn(TODAY);
    then(spending).shouldHaveNoMoreInteractions();
  }

  @Test
  void shouldShowTheCap() {
    // given
    given(properties.spending()).willReturn(new RepodeskProperties.Spending(new BigDecimal("5")));

    // when
    var cap = meters.get(SpendingMeters.CAP).gauge().value();

    // then
    assertThat(cap).isEqualTo(5);
  }
}
