package com.agentlab.research.test.context;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.springframework.context.ApplicationContext;

@NoArgsConstructor(access = PRIVATE)
public final class OpenAiBeans {

  private static final List<String> PACKAGES =
      List.of("org.springframework.ai.openai", "org.springframework.ai.model.openai", "com.openai");

  public static List<String> in(ApplicationContext context) {
    return Arrays.stream(context.getBeanDefinitionNames())
        .map(context::getType)
        .filter(Objects::nonNull)
        .map(Class::getName)
        .filter(name -> PACKAGES.stream().anyMatch(name::startsWith))
        .toList();
  }
}
