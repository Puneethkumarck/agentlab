package com.agentlab.repodesk.domain.spending;

import com.agentlab.repodesk.domain.exceptions.DatabaseUnavailableException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;

@Slf4j
@RequiredArgsConstructor
public class DailyCap {

  private record Total(LocalDate day, BigDecimal usd) {

    private BigDecimal on(LocalDate asked) {
      return day.equals(asked) ? usd : BigDecimal.ZERO;
    }
  }

  private final SpendingRepository spending;
  private final Clock clock;
  private final BigDecimal usd;
  private final TreeMap<LocalDate, BigDecimal> unsaved = new TreeMap<>();
  private Total saved = new Total(LocalDate.EPOCH, BigDecimal.ZERO);

  public synchronized void spend(BigDecimal amount) {
    if (amount.signum() == 0) {
      return;
    }
    var today = today();
    unsaved.merge(today, amount, BigDecimal::add);
    save();
    var total = total(today);
    if (total.compareTo(usd) >= 0 && total.subtract(amount).compareTo(usd) < 0) {
      log.warn("Daily cap reached day={} spentUsd={} capUsd={}", today, total, usd);
    }
  }

  public synchronized Optional<LocalDate> reachedOn() {
    var today = today();
    save();
    try {
      saved = new Total(today, spending.spentOn(today));
    } catch (DatabaseUnavailableException failure) {
      log.error("Spending not read day={}", today, failure);
    }
    return total(today).compareTo(usd) >= 0 ? Optional.of(today) : Optional.empty();
  }

  private void save() {
    for (var day : List.copyOf(unsaved.keySet())) {
      try {
        saved = new Total(day, spending.add(day, unsaved.get(day)));
        unsaved.remove(day);
      } catch (DatabaseUnavailableException failure) {
        log.error("Spending not saved day={} usd={}", day, unsaved.get(day), failure);
        return;
      }
    }
  }

  private BigDecimal total(LocalDate day) {
    return saved.on(day).add(unsaved.getOrDefault(day, BigDecimal.ZERO));
  }

  private LocalDate today() {
    return LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
  }
}
