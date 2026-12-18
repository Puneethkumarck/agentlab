package com.agentlab.fixtures.testshape.compliant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.fixtures.testshape.Port;

import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class CompliantShapeTest extends AbstractCompliantBase {

  private Port port = Mockito.mock(Port.class);

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    registry.add("fixture.name", () -> "compliant");
  }

  @BeforeEach
  void setUp() {
    port = Mockito.mock(Port.class);
  }

  @Test
  void shouldFindValue() {
    given(port.find(argThat(key -> key.startsWith("k")))).willReturn("value");

    var value = port.find("key");

    assertThat(value).isEqualTo(saved("value"));
    then(port).should().find(assertArg(key -> assertThat(key).isEqualTo("key")));
  }

  @ParameterizedTest
  @MethodSource("names")
  void shouldAcceptName(String name) {
    assertThat(name).isNotBlank();
  }

  @ParameterizedTest
  @MethodSource
  void shouldAcceptKey(String key) {
    assertThat(key).isNotBlank();
  }

  static Stream<String> names() {
    return Stream.of("a", "b");
  }

  static Stream<String> outerNames() {
    return Stream.of("c");
  }

  static Stream<String> shouldAcceptKey() {
    return Stream.of("k");
  }

  @Nested
  class WhenEmpty {

    @ParameterizedTest
    @MethodSource("com.agentlab.fixtures.testshape.compliant.CompliantShapeTest#outerNames")
    void shouldAcceptOuterName(String name) {
      assertThat(name).isNotBlank();
    }

    @Test
    void shouldFindNothing() {
      assertThat(port.find("key")).isNull();
    }
  }

  @Nested
  class CachingTests {

    @Test
    void shouldCache() {
      assertThat(port).isNotNull();
    }
  }

  @TestConfiguration
  static class Config {

    @Bean
    String name() {
      return "compliant";
    }
  }
}
