package com.agentlab.repodesk.infrastructure.db.spending;

import static java.math.BigDecimal.ONE;
import static java.math.BigDecimal.TWO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.repodesk.AgentIntegrationTest;
import com.agentlab.repodesk.domain.exceptions.DatabaseUnavailableException;
import com.agentlab.repodesk.domain.spending.SpendingRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.stream.IntStream;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SpendingRepositoryAdapterIntegrationTest extends AgentIntegrationTest {

  private static final LocalDate DAY = LocalDate.of(2026, 3, 5);

  @Autowired private SpendingRepository spending;
  @Autowired private DSLContext sql;

  @BeforeEach
  void startEmpty() {
    sql.execute("DELETE FROM repodesk.spending");
  }

  @Test
  void shouldAddToTheDayAndGiveItsTotal() {
    // given
    spending.add(DAY, new BigDecimal("0.000021"));

    // when
    var total = spending.add(DAY, ONE);

    // then
    assertThat(total).isEqualByComparingTo("1.000021");
    assertThat(spending.spentOn(DAY)).isEqualByComparingTo("1.000021");
  }

  @Test
  void shouldKeepTheDaysApart() {
    // given
    spending.add(DAY, TWO);

    // when
    var next = spending.spentOn(DAY.plusDays(1));

    // then
    assertThat(next).isZero();
  }

  @Test
  void shouldLoseNothingThatIsAddedAtOnce() {
    // when
    IntStream.range(0, 50).parallel().forEach(_ -> spending.add(DAY, ONE));

    // then
    assertThat(spending.spentOn(DAY)).isEqualByComparingTo("50");
  }

  @Test
  void shouldNameAFailureOfTheDatabase() {
    // when/then
    assertThatThrownBy(() -> spending.add(DAY, ONE.negate()))
        .isInstanceOf(DatabaseUnavailableException.class);
  }
}
