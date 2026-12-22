package com.agentlab.regulation.domain.answer;

public record Asking(Question question, GivenProvisions given, int step, LookupSizes sizes) {}
