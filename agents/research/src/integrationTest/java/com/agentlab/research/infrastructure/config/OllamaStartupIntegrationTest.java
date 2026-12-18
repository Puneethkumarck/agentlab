package com.agentlab.research.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agentlab.research.ResearchIntegrationTest;

import java.util.Arrays;
import java.util.Objects;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
@TestPropertySource(
    properties = {"CHAT_MODEL=ollama", "spring.ai.ollama.base-url=http://127.0.0.1:9"})
class OllamaStartupIntegrationTest extends ResearchIntegrationTest {

  @Autowired private ApplicationContext context;
  @Autowired private MockMvc mvc;

  @Test
  void shouldCreateNoOpenAiBeanWhenProviderIsOllama() {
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

  @Test
  void shouldBeReadyWhenOllamaServerIsUnreachable() throws Exception {
    // when/then
    mvc.perform(get("/actuator/health/readiness"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));
  }
}
