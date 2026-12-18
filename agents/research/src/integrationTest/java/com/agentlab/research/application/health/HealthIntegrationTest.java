package com.agentlab.research.application.health;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agentlab.research.ResearchIntegrationTest;

import java.util.Arrays;
import java.util.Objects;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class HealthIntegrationTest extends ResearchIntegrationTest {

  @Autowired private MockMvc mvc;
  @Autowired private ApplicationContext context;

  @Test
  void shouldCreateNoOpenAiBeanWhenProviderIsAnthropic() {
    // when
    var openAiBeans =
        Arrays.stream(context.getBeanDefinitionNames())
            .map(context::getType)
            .filter(Objects::nonNull)
            .filter(type -> type.getPackageName().startsWith("org.springframework.ai.openai"))
            .toList();

    // then
    assertThat(openAiBeans).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"/actuator/health", "/actuator/health/readiness"})
  void shouldReportUpWhenServiceHasStarted(String path) throws Exception {
    // when/then
    mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
  }
}
