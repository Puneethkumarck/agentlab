package com.agentlab.platform.slack;

import static com.agentlab.platform.test.architecture.AgentArchitectureRules.SLACK_PACKAGE;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.slackLibraryIsAgentFree;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.agentlab.platform.test.architecture.AgentArchitectureTest;

import com.tngtech.archunit.core.importer.ClassFileImporter;

import org.junit.jupiter.api.Test;

class SlackLibraryArchitectureTest {

  @Test
  void shouldKeepLibraryFreeOfAgents() {
    // given
    var classes =
        new ClassFileImporter()
            .withImportOption(AgentArchitectureTest.PRODUCTION_CLASSES)
            .importPackages(SLACK_PACKAGE);

    // when/then
    assertThatCode(() -> slackLibraryIsAgentFree().check(classes)).doesNotThrowAnyException();
  }
}
