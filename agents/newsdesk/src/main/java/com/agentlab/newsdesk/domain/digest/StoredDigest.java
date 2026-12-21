package com.agentlab.newsdesk.domain.digest;

import java.time.Instant;

public record StoredDigest(DigestRun.Storable run, Instant builtAt) {}
