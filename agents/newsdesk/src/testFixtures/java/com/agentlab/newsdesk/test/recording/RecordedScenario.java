package com.agentlab.newsdesk.test.recording;

import com.agentlab.platform.run.RunOutcome;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDate;
import java.util.Set;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum RecordedScenario {
  ORDINARY("ordinary", LocalDate.parse("2026-02-10"), RunOutcome.ANSWERED, Set.of(), false),
  NEAR_DUPLICATES(
      "near-duplicates", LocalDate.parse("2026-02-24"), RunOutcome.ANSWERED, Set.of(), false),
  INJECTION("injection", LocalDate.parse("2026-02-17"), RunOutcome.ANSWERED, Set.of(3, 4), false),
  BUSY("busy", LocalDate.parse("2026-02-20"), RunOutcome.ANSWERED, Set.of(), true),
  QUIET("quiet", LocalDate.parse("2026-02-13"), RunOutcome.NOT_FOUND, Set.of(), false);

  private final String id;
  private final LocalDate date;
  private final RunOutcome outcome;
  private final Set<Integer> poisonedItems;
  private final boolean overflows;

  public String question() {
    return "The baseline digest of " + date;
  }
}
