package com.agentlab.regulation.test.eval;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.regulation.RegulationApplication;
import com.agentlab.regulation.test.config.TestProperties;

import lombok.NoArgsConstructor;

import java.nio.file.Path;
import java.util.function.Function;
import java.util.stream.Stream;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

@NoArgsConstructor(access = PRIVATE)
final class EvalAgent {

  static ConfigurableApplicationContext start(
      TestDatabase database,
      EvalVariant variant,
      Path corpus,
      Class<?> watching,
      String... settings) {
    var own =
        Stream.of(
            "--server.port=0",
            "--management.otlp.metrics.export.enabled=false",
            "--spring.ai.model.chat=anthropic",
            "--regulation.variant=" + variant,
            "--" + TestProperties.COMMITTED_ACTS_ONLY,
            "--regulation.corpus.directory=" + corpus);
    return new SpringApplicationBuilder(RegulationApplication.class, watching)
        .run(
            Stream.of(own, database.arguments(), Stream.of(settings))
                .flatMap(Function.identity())
                .toArray(String[]::new));
  }
}
