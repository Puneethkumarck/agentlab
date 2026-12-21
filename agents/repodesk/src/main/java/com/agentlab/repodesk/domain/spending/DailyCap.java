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
  private LocalDate logged = LocalDate.EPOCH;

  public synchronized void spend(BigDecimal amount) {
    if (amount.signum() == 0) {
      return;
    }
    var today = today();
    unsaved.merge(today, amount, BigDecimal::add);
    save();
    isReachedOn(today);
  }

  public synchronized Optional<LocalDate> reachedOn() {
    var today = today();
    save();
    try {
      saved = new Total(today, spending.spentOn(today));
    } catch (DatabaseUnavailableException failure) {
      log.error("Spending not read day={}", today, failure);
    }
    return isReachedOn(today) ? Optional.of(today) : Optional.empty();
  }

  private boolean isReachedOn(LocalDate day) {
    var total = total(day);
    var reached = total.compareTo(usd) >= 0;
    if (reached && !day.equals(logged)) {
      log.warn("Daily cap reached day={} spentUsd={} capUsd={}", day, total, usd);
      logged = day;
    }
    return reached;
  }

  private void save() {
    for (var day : List.copyOf(unsaved.keySet())) {
      try {
        var total = spending.add(day, unsaved.get(day));
        unsaved.remove(day);
        if (!day.isBefore(saved.day())) {
          saved = new Total(day, total);
        }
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
