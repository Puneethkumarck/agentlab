package com.agentlab.platform.eval;

import static com.agentlab.platform.test.architecture.AgentArchitectureRules.EVAL_PACKAGE;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.JUDGE_PACKAGE;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.evalHarnessIsAgentAndSpringFree;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.evalJudgeIsAgentFree;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.agentlab.platform.test.architecture.AgentArchitectureTest;

import com.tngtech.archunit.core.importer.ClassFileImporter;

import org.junit.jupiter.api.Test;

class EvalHarnessArchitectureTest {

  @Test
  void shouldKeepEvalHarnessFreeOfAgentsAndSpring() {
    // given
    var classes =
        new ClassFileImporter()
            .withImportOption(AgentArchitectureTest.PRODUCTION_CLASSES)
            .importPackages(EVAL_PACKAGE);

    // when/then
    assertThatCode(() -> evalHarnessIsAgentAndSpringFree().check(classes))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldKeepJudgeFreeOfAgents() {
    // given
    var classes =
        new ClassFileImporter()
            .withImportOption(AgentArchitectureTest.PRODUCTION_CLASSES)
            .importPackages(JUDGE_PACKAGE);

    // when/then
    assertThatCode(() -> evalJudgeIsAgentFree().check(classes)).doesNotThrowAnyException();
  }
}
