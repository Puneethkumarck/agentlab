package com.agentlab.newsdesk.domain.message;

import com.agentlab.platform.run.RunId;

import java.time.LocalDate;
import java.util.UUID;

public record MessageRecord(
    UUID id, LocalDate newsDay, String channel, MessageStarter startedBy, RunId runId) {}
