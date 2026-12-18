package com.agentlab.research;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agentlab.research.test.context.OpenAiBeans;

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
    var openAiBeans = OpenAiBeans.in(context);

    // then
    assertThat(openAiBeans).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"/actuator/health", "/actuator/health/readiness"})
  void shouldReportUpWhenServiceHasStarted(String path) throws Exception {
    // when
    var response = mvc.perform(get(path));

    // then
    response.andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
  }
}
