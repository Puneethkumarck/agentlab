package com.agentlab.fixtures.architecture.compliant.domain;

import com.agentlab.platform.run.testfixture.compliant.FixtureRunBudget;

public record Question(String text, FixtureRunBudget budget) {}
