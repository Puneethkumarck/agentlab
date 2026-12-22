package com.agentlab.coach.domain.memory;

@FunctionalInterface
public interface MemoryGuard {

  boolean passes(String text);
}
