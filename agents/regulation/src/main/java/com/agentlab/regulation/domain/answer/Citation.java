package com.agentlab.regulation.domain.answer;

import com.agentlab.regulation.domain.corpus.ProvisionAddress;

public record Citation(ProvisionAddress address, String pinpoint, String text) {}
