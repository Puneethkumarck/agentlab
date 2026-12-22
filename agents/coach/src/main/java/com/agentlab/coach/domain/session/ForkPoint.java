package com.agentlab.coach.domain.session;

import java.util.UUID;

public record ForkPoint(UUID session, int turn) {}
