package com.agentlab.regulation.domain.corpus;

public record Reference(ProvisionAddress from, int position, String text, ReferenceTarget target) {}
