package com.agentlab.newsdesk.domain.digest;

import com.agentlab.platform.run.RunId;

import org.jspecify.annotations.Nullable;

public record FinishedRun(DigestRun run, @Nullable RunId resumedFrom) {}
