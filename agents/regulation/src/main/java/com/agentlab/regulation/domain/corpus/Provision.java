package com.agentlab.regulation.domain.corpus;

import lombok.Builder;

@Builder(toBuilder = true)
public record Provision(
    ProvisionAddress address,
    ProvisionKind kind,
    String articleTitle,
    String text,
    String ownText,
    String opening) {}
