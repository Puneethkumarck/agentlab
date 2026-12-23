package com.agentlab.newsdesk.domain.message;

import com.agentlab.newsdesk.domain.digest.Digest;

import java.time.LocalDate;

public record DigestMessage(LocalDate newsDay, Digest digest) {}
