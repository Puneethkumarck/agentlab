package com.agentlab.regulation.domain.search;

import com.agentlab.regulation.domain.corpus.ProvisionAddress;

public record SearchText(ProvisionAddress address, String text) {}
