package com.agentlab.coach.domain.review;

import java.time.Instant;

public sealed interface NextQuestion {

  record Asked(Asking asking) implements NextQuestion {}

  record NothingDue(Instant nextDueAt) implements NextQuestion {}
}
