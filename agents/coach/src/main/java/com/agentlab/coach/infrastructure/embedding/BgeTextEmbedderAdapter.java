package com.agentlab.coach.infrastructure.embedding;

import com.agentlab.coach.domain.episode.Embedding;
import com.agentlab.coach.domain.episode.RecallQuery;
import com.agentlab.coach.domain.episode.TextEmbedder;

import dev.langchain4j.model.embedding.onnx.bgesmallenv15q.BgeSmallEnV15QuantizedEmbeddingModel;

import org.springframework.stereotype.Component;

@Component
class BgeTextEmbedderAdapter implements TextEmbedder {

  private static final String QUERY_PREFIX =
      "Represent this sentence for searching relevant passages: ";

  private final BgeSmallEnV15QuantizedEmbeddingModel model =
      new BgeSmallEnV15QuantizedEmbeddingModel();

  @Override
  public Embedding embedText(String text) {
    return embedded(text);
  }

  @Override
  public Embedding embedQuery(RecallQuery query) {
    return embedded(QUERY_PREFIX + query.words());
  }

  private Embedding embedded(String text) {
    return new Embedding(model.embed(text).content().vectorAsList());
  }
}
