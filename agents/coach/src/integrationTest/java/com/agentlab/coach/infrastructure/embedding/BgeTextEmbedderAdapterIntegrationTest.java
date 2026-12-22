package com.agentlab.coach.infrastructure.embedding;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.CoachIntegrationTest;
import com.agentlab.coach.domain.episode.RecallQuery;
import com.agentlab.coach.domain.episode.TextEmbedder;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class BgeTextEmbedderAdapterIntegrationTest extends CoachIntegrationTest {

  @Autowired private TextEmbedder embedder;

  @Test
  void shouldGiveATextTheVectorThatTheTableTakes() {
    // when
    var embedding = embedder.embedText("What a gust does to the line.");

    // then
    assertThat(embedding.values()).hasSize(384);
    assertThat(embedding).isNotEqualTo(embedder.embedText("Go and look at a tree."));
  }

  @Test
  void shouldPutTheModelsPrefixInFrontOfAQuery() {
    // given
    var prefixed =
        embedder.embedText("Represent this sentence for searching relevant passages: gusts");

    // when
    var query = embedder.embedQuery(new RecallQuery("gusts"));

    // then
    assertThat(query).isEqualTo(prefixed);
  }
}
