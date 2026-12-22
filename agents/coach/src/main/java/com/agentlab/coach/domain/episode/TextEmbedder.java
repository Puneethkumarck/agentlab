package com.agentlab.coach.domain.episode;

public interface TextEmbedder {

  Embedding embedText(String text);

  Embedding embedQuery(RecallQuery query);
}
