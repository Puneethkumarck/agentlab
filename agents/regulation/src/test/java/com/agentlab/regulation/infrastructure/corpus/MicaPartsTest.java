package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.withAllBelow;
import static java.util.stream.Collectors.joining;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.corpus.ProvisionPart;
import com.agentlab.regulation.domain.corpus.ProvisionText;
import com.agentlab.regulation.test.fixtures.ProvisionTextFixtures;

import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MicaPartsTest {

  private static List<ProvisionText> texts;

  @BeforeAll
  static void parse() throws IOException {
    var held =
        new EuActParser()
            .parse("mica", Files.readString(Path.of("corpus/mica-2024-01-09.xhtml"))).stream()
                .map(ProvisionTextFixtures::held)
                .toList();
    texts = held.stream().map(root -> ProvisionText.of(withAllBelow(root, held))).toList();
  }

  @ParameterizedTest
  @ValueSource(ints = {4_000, 500})
  void shouldGiveEveryProvisionsWholeTextInItsParts(int maxChars) {
    // when
    var joined =
        texts.stream()
            .map(text ->
                text.parts(maxChars).stream().map(ProvisionPart::text).collect(joining("\n")));

    // then
    assertThat(joined).containsExactlyElementsOf(texts.stream().map(ProvisionText::text).toList());
  }

  @Test
  void shouldKeepEveryPartWithinTheAgentsLimit() {
    // given
    var limit =
        new YAMLMapper()
            .readTree(Path.of("src/main/resources/application.yml").toFile())
            .at("/regulation/tools/result-max-chars")
            .asInt();

    // when
    var parts = texts.stream().flatMap(text -> text.parts(limit).stream());

    // then
    assertThat(parts).allSatisfy(part -> assertThat(part.text()).hasSizeLessThanOrEqualTo(limit));
  }
}
