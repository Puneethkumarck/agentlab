package com.agentlab.regulation.domain.corpus;

import lombok.Builder;

@Builder(toBuilder = true)
public record HeldProvision(
    ProvisionAddress address, String articleTitle, String text, String opening) {}
